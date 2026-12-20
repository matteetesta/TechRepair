package it.unibg.techrepair.servizi;

import static it.unibg.techrepair.servizi.AmbienteServizi.assertDataOdierna;
import static it.unibg.techrepair.servizi.AmbienteServizi.euro;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.EventoScheda;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.Preventivo;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoPreventivo;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.StatoVoce;
import it.unibg.techrepair.dominio.TipoPagamento;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test di integrazione di {@link PreventivoService} su SQLite {@code :memory:} (sequencePreventivo).
 * Verificano in particolare il contratto AD-03: ogni impegno/rilascio di giacenza e' applicato una sola volta,
 * dal salvataggio transazionale della scheda.
 */
public class PreventivoServiceTest {

    private AmbienteServizi amb;
    private PreventivoService servizio;

    @BeforeEach
    void setUp() {
        amb = new AmbienteServizi();
        servizio = amb.preventivoService;
    }

    @AfterEach
    void tearDown() {
        amb.close();
    }

    private Preventivo preventivo(Integer idScheda) {
        return amb.ricarica(idScheda).getPreventivo();
    }

    /** Scheda IN_ATTESA_APPROVAZIONE con manodopera 20,00 e il ricambio A-01 (giacenza 3 -> 2) impegnato. */
    private Integer schedaConPreventivoInviato() {
        amb.disponibile("A-01", "15.00", 3);
        Integer id = amb.schedaInDiagnosi("SN-001");
        servizio.impostaCostoManodopera(id, euro("20.00"));
        servizio.aggiungiRicambio(id, "A-01");
        servizio.inviaPreventivo(id);
        return id;
    }

    @Test
    void costruttoreRifiutaDipendenzeNulle() {
        assertThrows(NullPointerException.class, () -> new PreventivoService(null, amb.ricambioRepo));
        assertThrows(NullPointerException.class, () -> new PreventivoService(amb.schedaService, null));
    }

    @Test
    void impostaCostoManodoperaDaAccettataCreaLaBozzaEPortaInDiagnosi() {
        Integer id = amb.apriScheda("SN-001");

        servizio.impostaCostoManodopera(id, euro("35.50"));

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.IN_DIAGNOSI, salvata.getStatoCorrente());
        assertEquals(StatoPreventivo.BOZZA, salvata.getPreventivo().getStatoPreventivo());
        assertEquals(euro("35.50"), salvata.getPreventivo().getCostoManodopera());
    }

    @Test
    void impostaCostoManodoperaRifiutaImportiNonValidi() {
        Integer id = amb.apriScheda("SN-001");

        assertThrows(DatiNonValidiException.class, () -> servizio.impostaCostoManodopera(id, euro("-1.00")));
        assertThrows(DatiNonValidiException.class, () -> servizio.impostaCostoManodopera(id, euro("10.555")));
        assertThrows(DatiNonValidiException.class, () -> servizio.impostaCostoManodopera(id, null));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.impostaCostoManodopera(99, euro("10.00")));

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.ACCETTATA, salvata.getStatoCorrente());
        assertNull(salvata.getPreventivo());
    }

    @Test
    void aggiungiRicambioDisponibileImpegnaUnaSolaUnita() {
        amb.disponibile("A-01", "15.00", 3);
        Integer id = amb.schedaInDiagnosi("SN-001");

        servizio.aggiungiRicambio(id, "A-01");

        assertEquals(2, amb.giacenza("A-01"));
        assertEquals(Reperibilita.DISPONIBILE, amb.reperibilita("A-01"));
        Preventivo preventivo = preventivo(id);
        assertEquals(1, preventivo.getVociRicambio().size());
        assertEquals(StatoVoce.IMPEGNATO, preventivo.getVociRicambio().get(0).getStato());
        // Un salvataggio successivo della scheda non deve impegnare di nuovo il ricambio.
        amb.schedaService.registraDiagnosi(id, "Diagnosi");
        assertEquals(2, amb.giacenza("A-01"));
    }

    @Test
    void aggiungiUltimaUnitaPortaIlRicambioInDaVerificare() {
        amb.disponibile("A-01", "15.00", 1);
        Integer id = amb.apriScheda("SN-001");

        servizio.aggiungiRicambio(id, "A-01");

        assertEquals(StatoScheda.IN_DIAGNOSI, amb.ricarica(id).getStatoCorrente());
        assertEquals(0, amb.giacenza("A-01"));
        assertEquals(Reperibilita.DA_VERIFICARE, amb.reperibilita("A-01"));
    }

    @Test
    void aggiungiRicambioEsauritoCreaVoceDaOrdinareSenzaToccareLaGiacenza() {
        amb.esaurito("E-01", "80.00");
        Integer id = amb.schedaInDiagnosi("SN-001");

        servizio.aggiungiRicambio(id, "E-01");

        assertEquals(0, amb.giacenza("E-01"));
        assertEquals(StatoVoce.DA_ORDINARE, preventivo(id).getVociRicambio().get(0).getStato());
    }

    @Test
    void aggiungiRicambioRifiutaDuplicatiCodiciInesistentiOVuoti() {
        amb.disponibile("A-01", "15.00", 3);
        Integer id = amb.schedaInDiagnosi("SN-001");
        servizio.aggiungiRicambio(id, "A-01");

        assertThrows(DatiNonValidiException.class, () -> servizio.aggiungiRicambio(id, "A-01"));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.aggiungiRicambio(id, "NON-ESISTE"));
        assertThrows(DatiNonValidiException.class, () -> servizio.aggiungiRicambio(id, " "));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.aggiungiRicambio(99, "A-01"));

        assertEquals(2, amb.giacenza("A-01"));
        assertEquals(1, preventivo(id).getVociRicambio().size());
    }

    @Test
    void rimuoviRicambioImpegnatoLoRilasciaUnaSolaVolta() {
        amb.disponibile("A-01", "15.00", 3);
        Integer id = amb.schedaInDiagnosi("SN-001");
        servizio.aggiungiRicambio(id, "A-01");

        servizio.rimuoviRicambio(id, "A-01");

        assertEquals(3, amb.giacenza("A-01"), "Rilascio +1 e non +2 (nessun salvataggio separato del ricambio)");
        assertTrue(preventivo(id).getVociRicambio().isEmpty());
        assertThrows(DatiNonValidiException.class, () -> servizio.rimuoviRicambio(id, "A-01"));
        assertEquals(3, amb.giacenza("A-01"));
    }

    @Test
    void rimuoviRicambioDaOrdinareNonToccaLaGiacenza() {
        amb.esaurito("E-01", "80.00");
        Integer id = amb.schedaInDiagnosi("SN-001");
        servizio.aggiungiRicambio(id, "E-01");

        servizio.rimuoviRicambio(id, "E-01");

        assertEquals(0, amb.giacenza("E-01"));
        assertTrue(preventivo(id).getVociRicambio().isEmpty());
    }

    @Test
    void rimuoviRicambioNonConsentitoFuoriDallaDiagnosi() {
        amb.disponibile("A-01", "15.00", 3);
        Integer id = amb.apriScheda("SN-001");

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.rimuoviRicambio(id, "A-01"));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.rimuoviRicambio(id, "NON-ESISTE"));
    }

    @Test
    void ricambioFuoriProduzioneRendeLaSchedaNonRiparabileERilasciaGliImpegnati() {
        amb.disponibile("A-01", "15.00", 3);
        amb.ricambio("F-01", "99.00", 0, Reperibilita.FUORI_PRODUZIONE);
        Integer id = amb.schedaInDiagnosi("SN-001");
        servizio.aggiungiRicambio(id, "A-01");
        assertEquals(2, amb.giacenza("A-01"));

        servizio.aggiungiRicambio(id, "F-01");

        assertEquals(StatoScheda.NON_RIPARABILE, amb.ricarica(id).getStatoCorrente());
        assertEquals(3, amb.giacenza("A-01"));
        assertEquals(List.of(EventoScheda.RICAMBIO_FUORI_PRODUZIONE), amb.notifiche.eventi());

        Pagamento rimborso = amb.schedaService.consegnaDispositivo(id);
        assertEquals(TipoPagamento.RIMBORSO, rimborso.getTipo());
        assertEquals(euro("-10.00"), rimborso.getImporto());
        assertEquals(3, amb.giacenza("A-01"), "La chiusura non deve rilasciare di nuovo i ricambi");
    }

    @Test
    void richiediVerificaMagazzinoRichiedeVociDaOrdinare() {
        amb.disponibile("A-01", "15.00", 3);
        amb.esaurito("E-01", "80.00");
        Integer id = amb.schedaInDiagnosi("SN-001");

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.richiediVerificaMagazzino(id));
        servizio.aggiungiRicambio(id, "A-01");
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.richiediVerificaMagazzino(id));
        servizio.aggiungiRicambio(id, "E-01");

        servizio.richiediVerificaMagazzino(id);

        assertEquals(StatoScheda.IN_VERIFICA_MAGAZZINO, amb.ricarica(id).getStatoCorrente());
        assertEquals(2, amb.giacenza("A-01"));
    }

    @Test
    void inviaPreventivoRifiutaPreventiviNonInviabili() {
        amb.esaurito("E-01", "80.00");
        Integer senzaPreventivo = amb.schedaInDiagnosi("SN-001");
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.inviaPreventivo(senzaPreventivo));

        servizio.impostaCostoManodopera(senzaPreventivo, euro("0.00"));
        assertThrows(DatiNonValidiException.class, () -> servizio.inviaPreventivo(senzaPreventivo));

        servizio.aggiungiRicambio(senzaPreventivo, "E-01");
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.inviaPreventivo(senzaPreventivo),
                "Le voci DA_ORDINARE vanno prima verificate dal magazzino");

        assertEquals(StatoScheda.IN_DIAGNOSI, amb.ricarica(senzaPreventivo).getStatoCorrente());
        assertTrue(amb.notifiche.eventi().isEmpty());
    }

    @Test
    void inviaPreventivoNotificaIlClienteEBloccaLaBozza() {
        LocalDate prima = LocalDate.now();
        Integer id = schedaConPreventivoInviato();

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.IN_ATTESA_APPROVAZIONE, salvata.getStatoCorrente());
        assertEquals(StatoPreventivo.INVIATO, salvata.getPreventivo().getStatoPreventivo());
        assertDataOdierna(prima, salvata.getPreventivo().getDataInvio());
        assertEquals(euro("35.00"), salvata.getPreventivo().calcolaTotale());
        assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO), amb.notifiche.eventi());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.aggiungiRicambio(id, "A-01"));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.inviaPreventivo(id));
    }

    @Test
    void approvaPreventivoSenzaVociDaOrdinarePortaInRiparazione() {
        LocalDate prima = LocalDate.now();
        Integer id = schedaConPreventivoInviato();

        servizio.approvaPreventivo(id);

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.IN_RIPARAZIONE, salvata.getStatoCorrente());
        assertEquals(StatoPreventivo.APPROVATO, salvata.getPreventivo().getStatoPreventivo());
        assertDataOdierna(prima, salvata.getPreventivo().getDataDecisione());
        assertEquals(2, amb.giacenza("A-01"));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.approvaPreventivo(id));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.rifiutaPreventivo(id));
    }

    @Test
    void rifiutaPreventivoAnnullaLaSchedaERilasciaUnaSolaVolta() {
        Integer id = schedaConPreventivoInviato();

        servizio.rifiutaPreventivo(id);

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.ANNULLATA, salvata.getStatoCorrente());
        assertEquals(StatoPreventivo.RIFIUTATO, salvata.getPreventivo().getStatoPreventivo());
        assertEquals(3, amb.giacenza("A-01"));

        Pagamento saldo = amb.schedaService.consegnaDispositivo(id);
        assertEquals(euro("0.00"), saldo.getImporto());
        assertEquals(3, amb.giacenza("A-01"), "Nessun ulteriore rilascio alla chiusura");
    }

    @Test
    void decisioneNonConsentitaPrimaDellInvio() {
        Integer id = amb.schedaInDiagnosi("SN-001");
        servizio.impostaCostoManodopera(id, euro("20.00"));

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.approvaPreventivo(id));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.rifiutaPreventivo(id));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> servizio.modificaPreventivo(id, Set.of(), Set.of(), euro("30.00")));
    }

    @Test
    void modificaPreventivoConRicambiDisponibiliReinviaIlPreventivo() {
        Integer id = schedaConPreventivoInviato();
        amb.disponibile("B-01", "25.00", 5);

        servizio.modificaPreventivo(id, Set.of("B-01"), Set.of("A-01"), euro("30.00"));

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.IN_ATTESA_APPROVAZIONE, salvata.getStatoCorrente());
        Preventivo preventivo = salvata.getPreventivo();
        assertEquals(StatoPreventivo.INVIATO, preventivo.getStatoPreventivo());
        assertEquals(euro("30.00"), preventivo.getCostoManodopera());
        assertEquals(1, preventivo.getVociRicambio().size());
        assertEquals("B-01", preventivo.getVociRicambio().get(0).getRicambio().getCodiceRicambio());
        assertEquals(3, amb.giacenza("A-01"), "A-01 rilasciato una volta");
        assertEquals(4, amb.giacenza("B-01"), "B-01 impegnato una volta");
        assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO, EventoScheda.PREVENTIVO_INVIATO), amb.notifiche.eventi());
    }

    @Test
    void modificaPreventivoSoloManodoperaConInsiemiNulli() {
        Integer id = schedaConPreventivoInviato();

        servizio.modificaPreventivo(id, null, null, euro("45.00"));

        Preventivo preventivo = preventivo(id);
        assertEquals(euro("45.00"), preventivo.getCostoManodopera());
        assertEquals(StatoPreventivo.INVIATO, preventivo.getStatoPreventivo());
        assertEquals(2, amb.giacenza("A-01"));
    }

    @Test
    void modificaPreventivoConRicambioEsauritoTornaInVerificaMagazzino() {
        Integer id = schedaConPreventivoInviato();
        amb.esaurito("E-01", "80.00");

        servizio.modificaPreventivo(id, Set.of("E-01"), Set.of(), null);

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.IN_VERIFICA_MAGAZZINO, salvata.getStatoCorrente());
        assertEquals(StatoPreventivo.BOZZA, salvata.getPreventivo().getStatoPreventivo());
        assertEquals(2, salvata.getPreventivo().getVociRicambio().size());
        assertEquals(2, amb.giacenza("A-01"));
        assertEquals(0, amb.giacenza("E-01"));
    }

    @Test
    void modificaPreventivoConRicambioFuoriProduzioneRendeNonRiparabile() {
        Integer id = schedaConPreventivoInviato();
        amb.ricambio("F-01", "99.00", 0, Reperibilita.FUORI_PRODUZIONE);

        servizio.modificaPreventivo(id, Set.of("F-01"), Set.of(), null);

        assertEquals(StatoScheda.NON_RIPARABILE, amb.ricarica(id).getStatoCorrente());
        assertEquals(3, amb.giacenza("A-01"));
        assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO, EventoScheda.RICAMBIO_FUORI_PRODUZIONE), amb.notifiche.eventi());
    }

    @Test
    void modificaPreventivoNonValidaNonAlteraNullaSuDatabase() {
        Integer id = schedaConPreventivoInviato();

        assertThrows(ElementoNonTrovatoException.class,
                () -> servizio.modificaPreventivo(id, Set.of("NON-ESISTE"), Set.of(), null));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.modificaPreventivo(id, Set.of(), Set.of("A-01"), euro("0.00")));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.modificaPreventivo(id, Set.of("A-01"), Set.of(), null));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.modificaPreventivo(id, Set.of(), Set.of(), euro("-5.00")));

        SchedaRiparazione salvata = amb.ricarica(id);
        assertEquals(StatoScheda.IN_ATTESA_APPROVAZIONE, salvata.getStatoCorrente());
        assertEquals(StatoPreventivo.INVIATO, salvata.getPreventivo().getStatoPreventivo());
        assertEquals(euro("20.00"), salvata.getPreventivo().getCostoManodopera());
        assertEquals(2, amb.giacenza("A-01"));
    }

    @Test
    void rinunciaInDiagnosiRilasciaIRicambiImpegnati() {
        amb.disponibile("A-01", "15.00", 3);
        Integer id = amb.schedaInDiagnosi("SN-001");
        servizio.aggiungiRicambio(id, "A-01");

        amb.schedaService.registraRinuncia(id);

        assertEquals(StatoScheda.ANNULLATA, amb.ricarica(id).getStatoCorrente());
        assertEquals(3, amb.giacenza("A-01"));
    }
}
