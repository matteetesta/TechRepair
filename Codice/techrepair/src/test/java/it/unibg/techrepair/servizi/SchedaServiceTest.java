package it.unibg.techrepair.servizi;

import static it.unibg.techrepair.servizi.AmbienteServizi.assertDataOdierna;
import static it.unibg.techrepair.servizi.AmbienteServizi.euro;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.EventoScheda;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.TipoPagamento;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test di integrazione di {@link SchedaService} su SQLite {@code :memory:}
 * (sequenceAccettazione, sequenceConsegna, osservatore riagganciato dopo ogni caricamento).
 */
public class SchedaServiceTest {

    private AmbienteServizi amb;
    private SchedaService servizio;

    @BeforeEach
    void setUp() {
        amb = new AmbienteServizi();
        servizio = amb.schedaService;
    }

    @AfterEach
    void tearDown() {
        amb.close();
    }

    @Test
    void costruttoreRifiutaDipendenzeNulle() {
        assertThrows(NullPointerException.class, () -> new SchedaService(null, amb.dispositivoRepo, amb.notifiche));
        assertThrows(NullPointerException.class, () -> new SchedaService(amb.schedaRepo, null, amb.notifiche));
        assertThrows(NullPointerException.class, () -> new SchedaService(amb.schedaRepo, amb.dispositivoRepo, null));
    }

    @Test
    void apriSchedaCreaSchedaAccettataConAnticipoEPersiste() {
        LocalDate prima = LocalDate.now();
        Dispositivo dispositivo = amb.dispositivo("SN-001");

        SchedaRiparazione scheda = servizio.apriScheda(dispositivo, "Non si accende");

        assertNotNull(scheda.getIdScheda());
        assertEquals(StatoScheda.ACCETTATA, scheda.getStatoCorrente());
        SchedaRiparazione salvata = amb.ricarica(scheda.getIdScheda());
        assertEquals(StatoScheda.ACCETTATA, salvata.getStatoCorrente());
        assertEquals("Non si accende", salvata.getGuastoDichiarato());
        assertDataOdierna(prima, salvata.getDataIngresso());
        assertEquals(1, salvata.getPagamenti().size());
        Pagamento anticipo = salvata.getPagamenti().get(0);
        assertEquals(TipoPagamento.DIAGNOSI_INIZIALE, anticipo.getTipo());
        assertEquals(euro("10.00"), anticipo.getImporto());
    }

    @Test
    void generaRicevutaIngressoRiportaSchedaClienteDispositivoEAnticipo() {
        Integer id = amb.apriScheda("SN-001");

        String ricevuta = servizio.generaRicevutaIngresso(id);

        assertTrue(ricevuta.contains("Scheda n.: " + id), ricevuta);
        assertTrue(ricevuta.contains("Mario Rossi"), ricevuta);
        assertTrue(ricevuta.contains(AmbienteServizi.CF_MARIO), ricevuta);
        assertTrue(ricevuta.contains("Apple iPhone 13"), ricevuta);
        assertTrue(ricevuta.contains("SN-001"), ricevuta);
        assertTrue(ricevuta.contains("Schermo rotto"), ricevuta);
        assertTrue(ricevuta.contains("10,00 EUR"), ricevuta);
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.generaRicevutaIngresso(999));
    }

    @Test
    void apriSchedaRifiutaSecondaSchedaAttivaAncheConIstanzeDiverseDelDispositivo() {
        Dispositivo originale = amb.dispositivo("SN-001");
        Dispositivo caricatoPrima = amb.dispositivoRepo.trovaPerSeriale("SN-001");
        servizio.apriScheda(originale, "Schermo rotto");

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.apriScheda(originale, "Altro guasto"));
        Dispositivo caricatoDopo = amb.dispositivoRepo.trovaPerSeriale("SN-001");
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.apriScheda(caricatoDopo, "Altro guasto"));
        // Istanza caricata prima dell'apertura: in memoria non vede la scheda attiva, il controllo sul database si'.
        assertFalse(caricatoPrima.haSchedaAttiva());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.apriScheda(caricatoPrima, "Altro guasto"));

        assertEquals(1, servizio.cercaPerSeriale("SN-001").size());
    }

    @Test
    void apriSchedaConsenteUnaNuovaSchedaDopoLaChiusura() {
        Integer prima = amb.apriScheda("SN-001");
        servizio.registraRinuncia(prima);
        servizio.consegnaDispositivo(prima);

        SchedaRiparazione seconda = servizio.apriScheda(amb.dispositivoRepo.trovaPerSeriale("SN-001"), "Batteria gonfia");

        assertEquals(StatoScheda.ACCETTATA, seconda.getStatoCorrente());
        List<SchedaRiparazione> storico = servizio.cercaPerSeriale("SN-001");
        assertEquals(2, storico.size());
        assertEquals(StatoScheda.CHIUSA, storico.get(0).getStatoCorrente());
        assertEquals(StatoScheda.ACCETTATA, storico.get(1).getStatoCorrente());
    }

    @Test
    void apriSchedaRifiutaDatiMancanti() {
        Dispositivo dispositivo = amb.dispositivo("SN-001");

        assertThrows(DatiNonValidiException.class, () -> servizio.apriScheda(null, "Guasto"));
        assertThrows(DatiNonValidiException.class, () -> servizio.apriScheda(dispositivo, " "));
        assertThrows(DatiNonValidiException.class, () -> servizio.apriScheda(dispositivo, null));

        assertTrue(servizio.cercaPerSeriale("SN-001").isEmpty());
    }

    @Test
    void cercaPerIdSegnalaIdMancanteOInesistente() {
        assertThrows(DatiNonValidiException.class, () -> servizio.cercaPerId(null));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.cercaPerId(42));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.avviaDiagnosi(42));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.consegnaDispositivo(42));
    }

    @Test
    void avviaERegistraDiagnosiVengonoPersistite() {
        Integer id = amb.apriScheda("SN-001");

        servizio.avviaDiagnosi(id);
        servizio.registraDiagnosi(id, "Display da sostituire");

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.IN_DIAGNOSI, salvata.getStatoCorrente());
        assertEquals("Display da sostituire", salvata.getDiagnosiTecnica());
        assertEquals(2, salvata.getStoricoStati().size());
    }

    @Test
    void diagnosiNonConsentitaONonValidaNonModificaLaScheda() {
        Integer id = amb.apriScheda("SN-001");

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.registraDiagnosi(id, "Diagnosi"));
        servizio.avviaDiagnosi(id);
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.avviaDiagnosi(id));
        assertThrows(DatiNonValidiException.class, () -> servizio.registraDiagnosi(id, "  "));

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.IN_DIAGNOSI, salvata.getStatoCorrente());
        assertNull(salvata.getDiagnosiTecnica());
    }

    @Test
    void rinunciaEConsegnaChiudonoLaSchedaSenzaSaldo() {
        LocalDate prima = LocalDate.now();
        Integer id = amb.apriScheda("SN-001");

        servizio.registraRinuncia(id);
        assertEquals(StatoScheda.ANNULLATA, amb.ricarica(id).getStatoCorrente());
        Pagamento saldo = servizio.consegnaDispositivo(id);

        assertEquals(TipoPagamento.SALDO_FINALE, saldo.getTipo());
        assertEquals(euro("0.00"), saldo.getImporto());
        SchedaRiparazione chiusa = amb.ricarica(id);
        assertEquals(StatoScheda.CHIUSA, chiusa.getStatoCorrente());
        assertDataOdierna(prima, chiusa.getDataChiusura());
        assertEquals(2, chiusa.getPagamenti().size());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.consegnaDispositivo(id));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.registraRinuncia(id));
        assertEquals(2, amb.ricarica(id).getPagamenti().size());
    }

    @Test
    void consegnaNonConsentitaPrimaDellaRiparazione() {
        Integer id = amb.apriScheda("SN-001");

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.consegnaDispositivo(id));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.chiudiRiparazione(id));

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.ACCETTATA, salvata.getStatoCorrente());
        assertEquals(1, salvata.getPagamenti().size());
    }

    @Test
    void flussoCompletoRiparazioneNotificheESaldo() {
        amb.disponibile("BAT-01", "40.00", 3);
        Integer id = amb.schedaInDiagnosi("SN-001");
        servizio.registraDiagnosi(id, "Batteria esausta");
        amb.preventivoService.impostaCostoManodopera(id, euro("50.00"));
        amb.preventivoService.aggiungiRicambio(id, "BAT-01");
        amb.preventivoService.inviaPreventivo(id);
        amb.preventivoService.approvaPreventivo(id);
        assertEquals(StatoScheda.IN_RIPARAZIONE, amb.ricarica(id).getStatoCorrente());

        servizio.chiudiRiparazione(id);
        assertEquals(StatoScheda.RIPARATA, amb.ricarica(id).getStatoCorrente());
        Pagamento saldo = servizio.consegnaDispositivo(id);

        assertEquals(TipoPagamento.SALDO_FINALE, saldo.getTipo());
        assertEquals(euro("80.00"), saldo.getImporto(), "Saldo = 50,00 + 40,00 - 10,00 di anticipo");
        assertEquals(StatoScheda.CHIUSA, amb.ricarica(id).getStatoCorrente());
        assertEquals(2, amb.giacenza("BAT-01"), "Il ricambio e' impegnato una sola volta");
        assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO, EventoScheda.RIPARAZIONE_COMPLETATA), amb.notifiche.eventi());
        assertEquals(List.of(id, id), amb.notifiche.schede());
    }

    @Test
    void osservatoreRiagganciatoDopoIlRiavvioDelServizio() {
        Integer id = amb.schedaInDiagnosi("SN-001");
        amb.preventivoService.impostaCostoManodopera(id, euro("30.00"));
        amb.preventivoService.inviaPreventivo(id);
        amb.preventivoService.approvaPreventivo(id);

        AmbienteServizi.RegistroNotifiche nuovoOsservatore = new AmbienteServizi.RegistroNotifiche();
        SchedaService riavviato = new SchedaService(amb.schedaRepo, amb.dispositivoRepo, nuovoOsservatore);
        riavviato.chiudiRiparazione(id);

        assertEquals(List.of(EventoScheda.RIPARAZIONE_COMPLETATA), nuovoOsservatore.eventi());
        assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO), amb.notifiche.eventi());
    }

    @Test
    void aggiornaSerialeInRiparazioneAggiornaIlDispositivo() {
        Integer id = amb.schedaInDiagnosi("SN-001");
        amb.preventivoService.impostaCostoManodopera(id, euro("90.00"));
        amb.preventivoService.inviaPreventivo(id);
        amb.preventivoService.approvaPreventivo(id);

        servizio.aggiornaSeriale(id, "SN-NUOVO");

        assertNull(amb.dispositivoRepo.trovaPerSeriale("SN-001"));
        assertNotNull(amb.dispositivoRepo.trovaPerSeriale("SN-NUOVO"));
        assertEquals("SN-NUOVO", amb.ricarica(id).getDispositivo().getSeriale());
        assertEquals(1, servizio.cercaPerSeriale("SN-NUOVO").size());
        assertEquals(StatoScheda.IN_RIPARAZIONE, amb.ricarica(id).getStatoCorrente());
    }

    @Test
    void aggiornaSerialeRifiutaSerialeEsistenteVuotoOStatoNonAmmesso() {
        Integer id = amb.schedaInDiagnosi("SN-001");
        amb.dispositivo("SN-002");

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.aggiornaSeriale(id, "SN-NUOVO"));
        amb.preventivoService.impostaCostoManodopera(id, euro("90.00"));
        amb.preventivoService.inviaPreventivo(id);
        amb.preventivoService.approvaPreventivo(id);
        assertThrows(DatiNonValidiException.class, () -> servizio.aggiornaSeriale(id, "SN-002"));
        assertThrows(DatiNonValidiException.class, () -> servizio.aggiornaSeriale(id, " "));

        assertEquals("SN-001", amb.ricarica(id).getDispositivo().getSeriale());
        assertFalse(amb.dispositivoRepo.esisteSeriale("SN-NUOVO"));
    }

    @Test
    void ricercheRestituisconoSchedeConOsservatoreAgganciato() {
        Integer id = amb.schedaInDiagnosi("SN-001");
        amb.preventivoService.impostaCostoManodopera(id, euro("25.00"));
        amb.preventivoService.inviaPreventivo(id);
        amb.preventivoService.approvaPreventivo(id);
        amb.notifiche.eventi().clear();

        assertEquals(1, servizio.cercaPerCodiceFiscale(AmbienteServizi.CF_MARIO.toLowerCase()).size());
        assertEquals(1, servizio.cercaPerSeriale("SN-001").size());
        assertTrue(servizio.cercaPerCodiceFiscale(AmbienteServizi.CF_LUCA).isEmpty());
        assertTrue(servizio.cercaPerStato(StatoScheda.ACCETTATA).isEmpty());
        List<SchedaRiparazione> inRiparazione = servizio.cercaPerStato(StatoScheda.IN_RIPARAZIONE);
        assertEquals(1, inRiparazione.size());

        // La transizione eseguita direttamente sull'istanza restituita notifica l'osservatore del servizio.
        inRiparazione.get(0).chiudiRiparazione();
        assertEquals(List.of(EventoScheda.RIPARAZIONE_COMPLETATA), amb.notifiche.eventi());
    }

    @Test
    void ricercheRifiutanoCriteriMancanti() {
        assertThrows(DatiNonValidiException.class, () -> servizio.cercaPerStato(null));
        assertThrows(DatiNonValidiException.class, () -> servizio.cercaPerCodiceFiscale(" "));
        assertThrows(DatiNonValidiException.class, () -> servizio.cercaPerSeriale(null));
    }
}
