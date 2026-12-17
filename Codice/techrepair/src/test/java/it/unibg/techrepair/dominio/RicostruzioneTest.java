package it.unibg.techrepair.dominio;

import static it.unibg.techrepair.dominio.FixtureDominio.cliente;
import static it.unibg.techrepair.dominio.FixtureDominio.disponibile;
import static it.unibg.techrepair.dominio.FixtureDominio.dispositivo;
import static it.unibg.techrepair.dominio.FixtureDominio.euro;
import static it.unibg.techrepair.dominio.FixtureDominio.nuovaScheda;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Accesso per il layer persistenza (Documento 4, sez. 2.2 punto 3, AD-03): i sei setId... e le tre factory ricostruisci non passano dai costruttori di creazione, non alterano le giacenze e non notificano gli osservatori.
 */
public class RicostruzioneTest {

    private static final LocalDate INGRESSO = LocalDate.now().minusDays(14);

    @Test
    public void iSeiSetIdAssegnanoLIdentificativoGeneratoDalDatabase() {
        Cliente cliente = cliente();
        Dispositivo dispositivo = new Dispositivo("SN-1", "Samsung", "S23", cliente);
        SchedaRiparazione scheda = new SchedaRiparazione(dispositivo, "Batteria", INGRESSO);
        Preventivo preventivo = new Preventivo();
        Pagamento pagamento = new Pagamento(euro("10.00"), TipoPagamento.DIAGNOSI_INIZIALE, INGRESSO);
        OrdineAcquisto ordine = new OrdineAcquisto(scheda, Set.of(disponibile("R-1", "1.00", 1)), INGRESSO);

        cliente.setIdCliente(1);
        dispositivo.setIdDispositivo(2);
        scheda.setIdScheda(3);
        preventivo.setIdPreventivo(4);
        pagamento.setIdPagamento(5);
        ordine.setIdOrdine(6);

        assertEquals(1, cliente.getIdCliente());
        assertEquals(2, dispositivo.getIdDispositivo());
        assertEquals(3, scheda.getIdScheda());
        assertEquals(4, preventivo.getIdPreventivo());
        assertEquals(5, pagamento.getIdPagamento());
        assertEquals(6, ordine.getIdOrdine());
    }

    @Test
    public void ricostruisciSchedaNonRegistraPagamentiStatiNotificheNeToccaLeGiacenze() {
        Dispositivo dispositivo = dispositivo();
        CambioStato accettata = new CambioStato(StatoScheda.ACCETTATA, INGRESSO.atTime(9, 0));
        CambioStato inDiagnosi = new CambioStato(StatoScheda.IN_DIAGNOSI, INGRESSO.atTime(9, 30));
        Pagamento diagnosi = new Pagamento(euro("10.00"), TipoPagamento.DIAGNOSI_INIZIALE, INGRESSO);
        Ricambio impegnato = new Ricambio("R-1", "Batteria", QualitaRicambio.ORIGINALE, euro("20.00"), 0, Reperibilita.DA_VERIFICARE);
        Preventivo preventivo = Preventivo.ricostruisci(7, StatoPreventivo.BOZZA, null, null, euro("15.00"),
                List.of(new VoceRicambio(impegnato, StatoVoce.IMPEGNATO)));

        SchedaRiparazione scheda = SchedaRiparazione.ricostruisci(5, dispositivo, INGRESSO, null, "Non carica", "Batteria esausta",
                StatoScheda.IN_DIAGNOSI, List.of(accettata, inDiagnosi), List.of(diagnosi), preventivo, null);

        assertEquals(5, scheda.getIdScheda());
        assertSame(dispositivo, scheda.getDispositivo());
        assertEquals(INGRESSO, scheda.getDataIngresso());
        assertNull(scheda.getDataChiusura());
        assertEquals("Non carica", scheda.getGuastoDichiarato());
        assertEquals("Batteria esausta", scheda.getDiagnosiTecnica());
        assertEquals(StatoScheda.IN_DIAGNOSI, scheda.getStatoCorrente());
        assertEquals(List.of(accettata, inDiagnosi), scheda.getStoricoStati());
        assertEquals(List.of(diagnosi), scheda.getPagamenti());
        assertSame(preventivo, scheda.getPreventivo());
        assertNull(scheda.getOrdineAcquisto());
        assertEquals(0, impegnato.getGiacenza());
        assertEquals(List.of(scheda), dispositivo.getStoricoSchede());
        assertSame(scheda, dispositivo.getSchedaAttiva());
    }

    @Test
    public void loStatoRicostruitoDaStatoCorrenteGovernaLeOperazioni() {
        Ricambio impegnato = new Ricambio("R-1", "Batteria", QualitaRicambio.ORIGINALE, euro("20.00"), 0, Reperibilita.DA_VERIFICARE);
        Preventivo preventivo = Preventivo.ricostruisci(7, StatoPreventivo.BOZZA, null, null, euro("15.00"),
                new ArrayList<>(List.of(new VoceRicambio(impegnato, StatoVoce.IMPEGNATO))));
        SchedaRiparazione scheda = SchedaRiparazione.ricostruisci(5, dispositivo(), INGRESSO, null, "Non carica", "Batteria esausta",
                StatoScheda.IN_DIAGNOSI, List.of(), List.of(), preventivo, null);
        OsservatoreRegistratore osservatore = new OsservatoreRegistratore();
        scheda.aggiungiOsservatore(osservatore);

        OperazioneNonConsentitaException e = assertThrows(OperazioneNonConsentitaException.class, scheda::avviaDiagnosi);
        assertTrue(e.getMessage().contains("IN_DIAGNOSI"));

        scheda.inviaPreventivo();

        assertEquals(StatoScheda.IN_ATTESA_APPROVAZIONE, scheda.getStatoCorrente());
        assertEquals(StatoPreventivo.INVIATO, preventivo.getStatoPreventivo());
        assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO), osservatore.eventi());
        assertEquals(1, scheda.getStoricoStati().size());
    }

    @Test
    public void ricostruisciNonApplicaIlControlloSullaSchedaAttiva() {
        Dispositivo dispositivo = dispositivo();
        SchedaRiparazione attiva = new SchedaRiparazione(dispositivo, "Batteria", INGRESSO);
        attiva.setIdScheda(1);

        SchedaRiparazione chiusa = SchedaRiparazione.ricostruisci(2, dispositivo, INGRESSO.minusMonths(2), INGRESSO.minusMonths(1),
                "Schermo", "Display", StatoScheda.CHIUSA, List.of(), List.of(), null, null);
        SchedaRiparazione altraAttiva = SchedaRiparazione.ricostruisci(3, dispositivo, INGRESSO, null,
                "Tasto", null, StatoScheda.IN_DIAGNOSI, List.of(), List.of(), null, null);

        assertEquals(List.of(attiva, chiusa, altraAttiva), dispositivo.getStoricoSchede());
        assertSame(attiva, dispositivo.getSchedaAttiva());
        assertThrows(OperazioneNonConsentitaException.class, () -> new SchedaRiparazione(dispositivo, "Altro", INGRESSO));
    }

    @Test
    public void ricostruireDueVolteLaStessaSchedaNonLaDuplicaNelloStorico() {
        Dispositivo dispositivo = dispositivo();
        SchedaRiparazione prima = SchedaRiparazione.ricostruisci(9, dispositivo, INGRESSO, null, "Batteria", null,
                StatoScheda.ACCETTATA, List.of(), List.of(), null, null);

        SchedaRiparazione seconda = SchedaRiparazione.ricostruisci(9, dispositivo, INGRESSO, null, "Batteria", null,
                StatoScheda.ACCETTATA, List.of(), List.of(), null, null);

        assertEquals(List.of(seconda), dispositivo.getStoricoSchede());
        assertTrue(prima != seconda);
    }

    @Test
    public void ricostruisciCopiaLeListeRicevute() {
        List<CambioStato> storico = new ArrayList<>(List.of(new CambioStato(StatoScheda.ACCETTATA, LocalDateTime.now())));
        List<Pagamento> pagamenti = new ArrayList<>();
        SchedaRiparazione scheda = SchedaRiparazione.ricostruisci(1, dispositivo(), INGRESSO, null, "Batteria", null,
                StatoScheda.ACCETTATA, storico, pagamenti, null, null);

        storico.clear();
        pagamenti.add(new Pagamento(euro("10.00"), TipoPagamento.DIAGNOSI_INIZIALE, INGRESSO));

        assertEquals(1, scheda.getStoricoStati().size());
        assertTrue(scheda.getPagamenti().isEmpty());
    }

    @Test
    public void ricostruisciAccettaListeNulle() {
        SchedaRiparazione scheda = SchedaRiparazione.ricostruisci(1, dispositivo(), INGRESSO, null, "Batteria", null,
                StatoScheda.ACCETTATA, null, null, null, null);

        assertTrue(scheda.getStoricoStati().isEmpty());
        assertTrue(scheda.getPagamenti().isEmpty());
    }

    @Test
    public void ricostruisciRichiedeDispositivoEStatoCorrente() {
        assertThrows(NullPointerException.class, () -> SchedaRiparazione.ricostruisci(1, null, INGRESSO, null, "Batteria", null,
                StatoScheda.ACCETTATA, List.of(), List.of(), null, null));
        assertThrows(NullPointerException.class, () -> SchedaRiparazione.ricostruisci(1, dispositivo(), INGRESSO, null, "Batteria", null,
                null, List.of(), List.of(), null, null));
    }

    @Test
    public void ordinePrimaDellaSchedaIlCollegamentoSiCompletaInSchedaRicostruisci() {
        Ricambio ordinato = new Ricambio("R-2", "Connettore", QualitaRicambio.COMPATIBILE, euro("8.00"), 0, Reperibilita.ORDINABILE);
        Preventivo approvato = Preventivo.ricostruisci(3, StatoPreventivo.APPROVATO, INGRESSO, INGRESSO, euro("20.00"),
                List.of(new VoceRicambio(ordinato, StatoVoce.DA_ORDINARE)));
        OrdineAcquisto ordine = OrdineAcquisto.ricostruisci(4, null, Set.of(ordinato), INGRESSO, null, StatoOrdine.IN_CORSO);

        SchedaRiparazione scheda = SchedaRiparazione.ricostruisci(5, dispositivo(), INGRESSO, null, "Non carica", "Connettore",
                StatoScheda.IN_ATTESA_RICAMBI, List.of(), List.of(), approvato, ordine);

        assertSame(ordine, scheda.getOrdineAcquisto());
        assertSame(scheda, ordine.getSchedaAssociata());

        scheda.registraRicezioneOrdine();

        assertEquals(StatoScheda.IN_RIPARAZIONE, scheda.getStatoCorrente());
        assertTrue(ordine.isRicevuto());
        assertEquals(0, ordinato.getGiacenza());
        assertTrue(approvato.getVociRicambio().get(0).isImpegnato());
    }

    @Test
    public void schedaPrimaDellOrdineIlCollegamentoSiCompletaInOrdineRicostruisci() {
        SchedaRiparazione scheda = SchedaRiparazione.ricostruisci(5, dispositivo(), INGRESSO, null, "Non carica", "Connettore",
                StatoScheda.IN_RIPARAZIONE, List.of(), List.of(), null, null);
        Ricambio ordinato = disponibile("R-2", "8.00", 3);

        OrdineAcquisto ordine = OrdineAcquisto.ricostruisci(4, scheda, Set.of(ordinato), INGRESSO, INGRESSO.plusDays(3), StatoOrdine.RICEVUTO);

        assertSame(ordine, scheda.getOrdineAcquisto());
        assertSame(scheda, ordine.getSchedaAssociata());
        assertEquals(4, ordine.getIdOrdine());
        assertEquals(INGRESSO, ordine.getDataOrdine());
        assertEquals(INGRESSO.plusDays(3), ordine.getDataRicezione());
        assertEquals(StatoOrdine.RICEVUTO, ordine.getStatoOrdine());
        assertTrue(ordine.isRicevuto());
        assertEquals(Set.of(ordinato), ordine.getRicambiOrdinati());
        assertEquals(3, ordinato.getGiacenza());
    }

    @Test
    public void unaSchedaRiparataRicostruitaSiConsegnaConLaStrategiaDelSaldo() {
        Preventivo approvato = Preventivo.ricostruisci(3, StatoPreventivo.APPROVATO, INGRESSO, INGRESSO, euro("25.00"),
                List.of(new VoceRicambio(disponibile("R-1", "20.00", 1), StatoVoce.IMPEGNATO)));
        SchedaRiparazione scheda = SchedaRiparazione.ricostruisci(5, dispositivo(), INGRESSO, null, "Schermo", "Display",
                StatoScheda.RIPARATA, List.of(), List.of(new Pagamento(euro("10.00"), TipoPagamento.DIAGNOSI_INIZIALE, INGRESSO)), approvato, null);

        Pagamento saldo = scheda.consegna();

        assertEquals(new BigDecimal("35.00"), saldo.getImporto());
        assertEquals(TipoPagamento.SALDO_FINALE, saldo.getTipo());
        assertEquals(StatoScheda.CHIUSA, scheda.getStatoCorrente());
        assertEquals(2, scheda.getPagamenti().size());
    }

    @Test
    public void preventivoRicostruisciConservaIDatiSenzaToccareLeGiacenze() {
        Ricambio impegnato = disponibile("R-1", "20.00", 2);
        Ricambio daOrdinare = new Ricambio("R-2", "Connettore", QualitaRicambio.COMPATIBILE, euro("8.50"), 0, Reperibilita.ORDINABILE);
        VoceRicambio voceImpegnata = new VoceRicambio(impegnato, StatoVoce.IMPEGNATO);
        VoceRicambio voceDaOrdinare = new VoceRicambio(daOrdinare, StatoVoce.DA_ORDINARE);
        LocalDate invio = INGRESSO.plusDays(1);
        LocalDate decisione = INGRESSO.plusDays(2);

        Preventivo preventivo = Preventivo.ricostruisci(8, StatoPreventivo.APPROVATO, invio, decisione, euro("12.00"),
                List.of(voceImpegnata, voceDaOrdinare));

        assertEquals(8, preventivo.getIdPreventivo());
        assertEquals(StatoPreventivo.APPROVATO, preventivo.getStatoPreventivo());
        assertEquals(invio, preventivo.getDataInvio());
        assertEquals(decisione, preventivo.getDataDecisione());
        assertEquals(euro("12.00"), preventivo.getCostoManodopera());
        assertEquals(List.of(voceImpegnata, voceDaOrdinare), preventivo.getVociRicambio());
        assertEquals(euro("40.50"), preventivo.calcolaTotale());
        assertEquals(2, impegnato.getGiacenza());
        assertEquals(0, daOrdinare.getGiacenza());
        assertThrows(OperazioneNonConsentitaException.class, () -> preventivo.impostaCostoManodopera(euro("1.00")));
    }

    @Test
    public void preventivoRicostruisciAccettaVociNulleERichiedeStatoECosto() {
        assertTrue(Preventivo.ricostruisci(1, StatoPreventivo.BOZZA, null, null, euro("0.00"), null).getVociRicambio().isEmpty());
        assertThrows(NullPointerException.class, () -> Preventivo.ricostruisci(1, null, null, null, euro("0.00"), List.of()));
        assertThrows(NullPointerException.class, () -> Preventivo.ricostruisci(1, StatoPreventivo.BOZZA, null, null, null, List.of()));
    }

    @Test
    public void ordineRicostruisciNonPassaDalCostruttoreDiCreazione() {
        OrdineAcquisto ordine = OrdineAcquisto.ricostruisci(1, null, null, INGRESSO, null, StatoOrdine.IN_CORSO);

        assertNull(ordine.getSchedaAssociata());
        assertTrue(ordine.getRicambiOrdinati().isEmpty());
        assertEquals(StatoOrdine.IN_CORSO, ordine.getStatoOrdine());
        assertThrows(NullPointerException.class, () -> OrdineAcquisto.ricostruisci(1, null, Set.of(), INGRESSO, null, null));
    }

    @Test
    public void unaSchedaCaricataNonEreditaGliOsservatori() {
        SchedaRiparazione originale = nuovaScheda();
        OsservatoreRegistratore osservatore = new OsservatoreRegistratore();
        originale.aggiungiOsservatore(osservatore);

        SchedaRiparazione caricata = SchedaRiparazione.ricostruisci(1, dispositivo(), INGRESSO, null, "Batteria", null,
                StatoScheda.IN_RIPARAZIONE, List.of(), List.of(), null, null);
        caricata.chiudiRiparazione();

        assertTrue(osservatore.eventi().isEmpty());
        assertEquals(StatoScheda.RIPARATA, caricata.getStatoCorrente());
    }
}
