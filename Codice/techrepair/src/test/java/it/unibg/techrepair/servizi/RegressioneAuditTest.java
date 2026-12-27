package it.unibg.techrepair.servizi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.EventoScheda;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.dominio.OrdineAcquisto;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.Preventivo;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaObserver;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoPreventivo;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.TipoPagamento;
import it.unibg.techrepair.persistenza.DatabaseManager;
import it.unibg.techrepair.persistenza.PersistenzaException;
import it.unibg.techrepair.persistenza.SqliteDispositivoRepository;
import it.unibg.techrepair.persistenza.SqliteSchedaRepository;
import it.unibg.techrepair.repository.SchedaRepository;
import it.unibg.techrepair.saldo.SaldoRiparazioneCompletataStrategy;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Test di regressione per i bug individuati nell'audit completo su dominio, persistenza e servizi.
 */
public class RegressioneAuditTest {

    @Test
    public void modificaPreventivoRifiutaStessoRicambioInAggiunteERimozioniEPreservaGiacenze() {
        try (AmbienteServizi env = new AmbienteServizi()) {
            env.magazzinoService.inserisciRicambio(
                    "R-1", "Display", QualitaRicambio.ORIGINALE,
                    new BigDecimal("60.00"), 1, Reperibilita.DISPONIBILE);
            Integer id = env.apriScheda("SN-BASE-1");
            env.schedaService.avviaDiagnosi(id);
            env.preventivoService.aggiungiRicambio(id, "R-1");
            env.preventivoService.inviaPreventivo(id);

            assertThrows(DatiNonValidiException.class,
                    () -> env.preventivoService.modificaPreventivo(id, Set.of("R-1"), Set.of("R-1"), null));

            SchedaRiparazione scheda = env.schedaService.cercaPerId(id);
            assertEquals(StatoScheda.IN_ATTESA_APPROVAZIONE, scheda.getStatoCorrente());
            assertEquals(0, env.magazzinoService.consultaInventario().get(0).getGiacenza());

            env.preventivoService.rifiutaPreventivo(id);
            assertEquals(1, env.magazzinoService.consultaInventario().get(0).getGiacenza());
        }
    }

    @Test
    public void ricambioDaOrdinareRifornitoNonBloccaInvioOModificaPreventivo() {
        try (AmbienteServizi env = new AmbienteServizi()) {
            env.magazzinoService.inserisciRicambio(
                    "R-ESA", "Batteria", QualitaRicambio.COMPATIBILE,
                    new BigDecimal("35.00"), 0, Reperibilita.DA_VERIFICARE);
            Integer id = env.apriScheda("SN-BASE-2");
            env.schedaService.avviaDiagnosi(id);
            env.preventivoService.impostaCostoManodopera(id, new BigDecimal("25.00"));
            env.preventivoService.aggiungiRicambio(id, "R-ESA");
            env.preventivoService.richiediVerificaMagazzino(id);

            // Rifornimento prima della conferma -> ricambio torna DISPONIBILE
            env.magazzinoService.rifornisciRicambio("R-ESA", 3);
            env.magazzinoService.confermaRicambiOrdinabili(id);

            // Nessun deadlock: all'invio il ricambio tornato disponibile viene impegnato (-1)
            env.preventivoService.inviaPreventivo(id);
            SchedaRiparazione inviata = env.schedaService.cercaPerId(id);
            assertEquals(StatoScheda.IN_ATTESA_APPROVAZIONE, inviata.getStatoCorrente());
            assertTrue(inviata.getPreventivo().getVociRicambio().get(0).isImpegnato());
            assertEquals(2, env.giacenza("R-ESA"));

            env.preventivoService.modificaPreventivo(id, null, null, new BigDecimal("30.00"));
            assertEquals(StatoScheda.IN_ATTESA_APPROVAZIONE, env.schedaService.cercaPerId(id).getStatoCorrente());

            // Approvazione va direttamente IN_RIPARAZIONE senza emettere ordini superflui
            env.preventivoService.approvaPreventivo(id);
            assertEquals(StatoScheda.IN_RIPARAZIONE, env.schedaService.cercaPerId(id).getStatoCorrente());
            assertEquals(2, env.giacenza("R-ESA"));
        }
    }

    @Test
    public void confermaOrdinabiliNonResuscitaFuoriProduzioneEBloccaApprovazioneEOrdine() {
        try (AmbienteServizi env = new AmbienteServizi()) {
            env.magazzinoService.inserisciRicambio(
                    "R-FP", "Scheda Madre", QualitaRicambio.ORIGINALE,
                    new BigDecimal("90.00"), 0, Reperibilita.DA_VERIFICARE);
            Cliente mario = env.clienteService.registraCliente(
                    "Mario", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "mario@example.it");
            Dispositivo d1 = env.clienteService.registraDispositivo(mario, "SN-1", "Apple", "iPhone 13");
            Dispositivo d2 = env.clienteService.registraDispositivo(mario, "SN-2", "Apple", "iPhone 14");

            Integer id1 = env.schedaService.apriScheda(d1, "Guasto 1").getIdScheda();
            Integer id2 = env.schedaService.apriScheda(d2, "Guasto 2").getIdScheda();
            env.schedaService.avviaDiagnosi(id1);
            env.preventivoService.aggiungiRicambio(id1, "R-FP");
            env.preventivoService.richiediVerificaMagazzino(id1);

            env.schedaService.avviaDiagnosi(id2);
            env.preventivoService.aggiungiRicambio(id2, "R-FP");
            env.preventivoService.richiediVerificaMagazzino(id2);

            // S1 segnala FUORI_PRODUZIONE -> S2 non puo' confermarlo ORDINABILE
            env.magazzinoService.segnalaFuoriProduzione(id1, "R-FP");
            assertThrows(OperazioneNonConsentitaException.class,
                    () -> env.magazzinoService.confermaRicambiOrdinabili(id2));
            assertEquals(Reperibilita.FUORI_PRODUZIONE,
                    env.magazzinoService.consultaInventario().get(0).getReperibilita());
        }
    }

    @Test
    public void rinunciaInVerificaMagazzinoNonSovrascriveReperibilitaSuDb() {
        try (AmbienteServizi env = new AmbienteServizi()) {
            env.magazzinoService.inserisciRicambio(
                    "R-ORD", "Schermo", QualitaRicambio.ORIGINALE,
                    new BigDecimal("80.00"), 0, Reperibilita.ORDINABILE);
            env.magazzinoService.inserisciRicambio(
                    "R-VER", "Sensore", QualitaRicambio.COMPATIBILE,
                    new BigDecimal("15.00"), 0, Reperibilita.DA_VERIFICARE);
            Cliente mario = env.clienteService.registraCliente(
                    "Mario", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "mario@example.it");
            Dispositivo d1 = env.clienteService.registraDispositivo(mario, "SN-10", "Apple", "iPhone");
            Dispositivo d2 = env.clienteService.registraDispositivo(mario, "SN-20", "Samsung", "S23");

            Integer id1 = env.schedaService.apriScheda(d1, "Guasto 1").getIdScheda();
            env.schedaService.avviaDiagnosi(id1);
            env.preventivoService.aggiungiRicambio(id1, "R-ORD");
            env.preventivoService.aggiungiRicambio(id1, "R-VER");
            env.preventivoService.richiediVerificaMagazzino(id1);

            Integer id2 = env.schedaService.apriScheda(d2, "Guasto 2").getIdScheda();
            env.schedaService.avviaDiagnosi(id2);
            env.preventivoService.aggiungiRicambio(id2, "R-ORD");
            env.preventivoService.richiediVerificaMagazzino(id2);

            // S2 segnala R-ORD come FUORI_PRODUZIONE
            env.magazzinoService.segnalaFuoriProduzione(id2, "R-ORD");
            // Cliente rinuncia su S1 (che aveva R-ORD)
            env.schedaService.registraRinuncia(id1);

            Ricambio ricambio = env.magazzinoService.consultaInventario().stream()
                    .filter(r -> "R-ORD".equals(r.getCodiceRicambio()))
                    .findFirst().orElseThrow();
            assertEquals(Reperibilita.FUORI_PRODUZIONE, ricambio.getReperibilita());
        }
    }

    @Test
    public void notificheNonVengonoInviateSeIlSalvataggioSuDbFallisce() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteSchedaRepository reale = new SqliteSchedaRepository(db);
            SqliteDispositivoRepository dispRepo = new SqliteDispositivoRepository(db);
            List<EventoScheda> eventiRicevuti = new ArrayList<>();
            SchedaObserver registratore = (s, e) -> eventiRicevuti.add(e);

            boolean[] fallisciSalvataggio = {false};
            SchedaRepository wrapper = new SchedaRepository() {
                @Override
                public void salva(SchedaRiparazione scheda) {
                    if (fallisciSalvataggio[0]) {
                        throw new PersistenzaException("Errore DB simulato");
                    }
                    reale.salva(scheda);
                }

                @Override
                public SchedaRiparazione trovaPerId(Integer idScheda) {
                    return reale.trovaPerId(idScheda);
                }

                @Override
                public List<SchedaRiparazione> trovaPerStato(StatoScheda stato) {
                    return reale.trovaPerStato(stato);
                }

                @Override
                public List<SchedaRiparazione> trovaPerCodiceFiscale(String codiceFiscale) {
                    return reale.trovaPerCodiceFiscale(codiceFiscale);
                }

                @Override
                public List<SchedaRiparazione> trovaPerSeriale(String seriale) {
                    return reale.trovaPerSeriale(seriale);
                }
            };

            SchedaService schedaService = new SchedaService(wrapper, dispRepo, registratore);
            Cliente mario = new Cliente("Mario", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "mario@example.it");
            Dispositivo disp = new Dispositivo("SN-NOTIF", "Apple", "iPhone", mario);
            Integer id = schedaService.apriScheda(disp, "Guasto").getIdScheda();
            schedaService.avviaDiagnosi(id);
            SchedaRiparazione caricata = schedaService.cercaPerId(id);
            caricata.impostaCostoManodopera(new BigDecimal("40.00"));
            caricata.inviaPreventivo();
            caricata.approvaPreventivo();
            wrapper.salva(caricata);
            eventiRicevuti.clear();

            // Ora simuliamo un fallimento del salvataggio durante chiudiRiparazione
            fallisciSalvataggio[0] = true;
            assertThrows(PersistenzaException.class, () -> schedaService.chiudiRiparazione(id));
            assertTrue(eventiRicevuti.isEmpty(), "Nessuna notifica deve partire se il commit su DB fallisce");

            // Con salvataggio riuscito, la notifica viene inviata
            fallisciSalvataggio[0] = false;
            schedaService.chiudiRiparazione(id);
            assertEquals(List.of(EventoScheda.RIPARAZIONE_COMPLETATA), eventiRicevuti);
        }
    }

    @Test
    public void apriSchedaBloccaSecondaSchedaAttivaAncheConNuovaIstanzaDispositivoEDaTrovaPerStato() {
        try (AmbienteServizi env = new AmbienteServizi()) {
            Cliente mario = env.clienteService.registraCliente(
                    "Mario", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "mario@example.it");
            Dispositivo d = env.clienteService.registraDispositivo(mario, "SN-DUP-1", "Dell", "XPS");
            Integer id1 = env.schedaService.apriScheda(d, "Guasto 1").getIdScheda();

            // Nuova istanza Dispositivo con stesso seriale e idDispositivo == null
            Dispositivo duplicatoInMemoria = new Dispositivo("SN-DUP-1", "Dell", "XPS", mario);
            assertThrows(OperazioneNonConsentitaException.class,
                    () -> env.schedaService.apriScheda(duplicatoInMemoria, "Guasto 2"));

            // Chiude scheda 1, apre scheda 2 e verifica che trovaPerStato(CHIUSA) idrati haSchedaAttiva == true
            env.schedaService.registraRinuncia(id1);
            env.schedaService.consegnaDispositivo(id1);
            Dispositivo ricaricato = env.clienteService.cercaPerCodiceFiscale(AmbienteServizi.CF_MARIO)
                    .getDispositivi().iterator().next();
            env.schedaService.apriScheda(ricaricato, "Guasto 2");

            List<SchedaRiparazione> chiuse = env.schedaService.cercaPerStato(StatoScheda.CHIUSA);
            assertEquals(1, chiuse.size());
            assertTrue(chiuse.get(0).getDispositivo().haSchedaAttiva());
        }
    }

    @Test
    public void validazioniDominioOverflowSegniDateEOrdineIncoerente() {
        // Overflow giacenza
        Ricambio r = new Ricambio("R-1", "Display", QualitaRicambio.ORIGINALE,
                new BigDecimal("20.00"), 1, Reperibilita.DISPONIBILE);
        assertThrows(DatiNonValidiException.class, () -> r.rifornisci(Integer.MAX_VALUE));
        assertEquals(1, r.getGiacenza());

        // Limite importo (previene overflow in centesimi)
        assertThrows(DatiNonValidiException.class, () -> new Ricambio(
                "R-BIG", "Costoso", QualitaRicambio.ORIGINALE,
                new BigDecimal("1000000000.00"), 1, Reperibilita.DISPONIBILE));

        // Coerenza segno Pagamento
        assertThrows(DatiNonValidiException.class,
                () -> new Pagamento(new BigDecimal("-10.00"), TipoPagamento.DIAGNOSI_INIZIALE, LocalDate.now()));
        assertThrows(DatiNonValidiException.class,
                () -> new Pagamento(new BigDecimal("-5.00"), TipoPagamento.SALDO_FINALE, LocalDate.now()));
        assertThrows(DatiNonValidiException.class,
                () -> new Pagamento(new BigDecimal("10.00"), TipoPagamento.RIMBORSO, LocalDate.now()));

        // SaldoRiparazioneCompletataStrategy rifiuta negativi
        assertThrows(IllegalArgumentException.class,
                () -> new SaldoRiparazioneCompletataStrategy().calcolaSaldo(new BigDecimal("-1.00")));

        // Preventivo: dataDecisione < dataInvio rifiutata, rilascia idempotente, blocco INVIATO
        Preventivo p = new Preventivo();
        Ricambio disp = new Ricambio("R-2", "Tasto", QualitaRicambio.COMPATIBILE,
                new BigDecimal("15.00"), 1, Reperibilita.DISPONIBILE);
        p.aggiungiVoce(disp);
        p.invia(LocalDate.of(2026, 6, 15));
        assertThrows(OperazioneNonConsentitaException.class, () -> p.rimuoviVoce(disp));
        assertThrows(DatiNonValidiException.class, () -> p.approva(LocalDate.of(2026, 6, 1)));

        p.rilasciaRicambiImpegnati();
        p.rilasciaRicambiImpegnati();
        assertEquals(1, disp.getGiacenza());
        assertThrows(OperazioneNonConsentitaException.class, p::riportaInBozza);

        // OrdineAcquisto rifiuta null nel set
        Cliente c = new Cliente("Mario", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "m@e.it");
        Dispositivo d = new Dispositivo("SN-ORD", "HP", "Envy", c);
        SchedaRiparazione scheda = new SchedaRiparazione(d, "Guasto", LocalDate.now());
        assertThrows(DatiNonValidiException.class,
                () -> new OrdineAcquisto(scheda, Collections.singleton(null), LocalDate.now()));

        // Modifica preventivo con FUORI_PRODUZIONE preserva lo storico delle voci e stato INVIATO
        Ricambio imp = new Ricambio("R-IMP", "Cavo", QualitaRicambio.ORIGINALE,
                new BigDecimal("12.00"), 1, Reperibilita.DISPONIBILE);
        Ricambio fp = new Ricambio("R-OLD", "Chip", QualitaRicambio.ORIGINALE,
                new BigDecimal("30.00"), 0, Reperibilita.FUORI_PRODUZIONE);
        scheda.avviaDiagnosi();
        scheda.aggiungiRicambio(imp);
        scheda.inviaPreventivo();
        scheda.modificaPreventivo(Set.of(fp), Set.of(imp), new BigDecimal("0.00"));
        assertEquals(StatoScheda.NON_RIPARABILE, scheda.getStatoCorrente());
        assertEquals(1, imp.getGiacenza());
        assertEquals(1, scheda.getPreventivo().getVociRicambio().size());
        assertEquals(StatoPreventivo.INVIATO, scheda.getPreventivo().getStatoPreventivo());
    }

    @Test
    public void databaseManagerRifiutaUriFileENormalizzaPercorsoENormalizzazioneServizi() {
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager("file:esterno.db"));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager("data/test.db?mode=rwc"));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager(":resource:db"));

        Path fittizia = Path.of("cartella_fittizia_audit_test");
        Path dbNorm = Path.of("data_audit_norm_test", "test.db");
        try (DatabaseManager db = new DatabaseManager("cartella_fittizia_audit_test/../data_audit_norm_test/test.db")) {
            assertNotNull(db);
            assertFalse(Files.exists(fittizia), "La cartella fittizia prima di '..' non deve essere creata");
            assertTrue(Files.exists(dbNorm));
        } finally {
            try {
                Files.deleteIfExists(dbNorm);
                Files.deleteIfExists(dbNorm.getParent());
                Files.deleteIfExists(fittizia);
            } catch (Exception ignored) {
            }
        }

        // Normalizzazione trim e CF in servizi
        try (AmbienteServizi env = new AmbienteServizi()) {
            Cliente c = env.clienteService.registraCliente(
                    " Mario ", " Rossi ", " rssmra80a01h501u ", " 3331234567 ", " mario@example.it ");
            assertEquals("RSSMRA80A01H501U", c.getCodiceFiscale());
            env.clienteService.registraDispositivo(c, " SN-TRIM ", " Apple ", " iPhone ");
            assertThrows(DatiNonValidiException.class,
                    () -> env.clienteService.registraDispositivo(c, "SN-TRIM", "Apple", "iPhone"));
            assertThrows(DatiNonValidiException.class,
                    () -> env.schedaService.cercaPerCodiceFiscale("CF_NON_VALIDO"));
        }
    }
}
