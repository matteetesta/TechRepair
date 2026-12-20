package it.unibg.techrepair.servizi;

import static it.unibg.techrepair.servizi.AmbienteServizi.assertDataOdierna;
import static it.unibg.techrepair.servizi.AmbienteServizi.euro;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.EventoScheda;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.dominio.OrdineAcquisto;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoOrdine;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.StatoVoce;
import it.unibg.techrepair.dominio.TipoPagamento;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test di integrazione di {@link MagazzinoService} su SQLite {@code :memory:}
 * (catalogo, verifica reperibilita' e sequenceOrdinePezzoRicambio).
 */
public class MagazzinoServiceTest {

    private AmbienteServizi amb;
    private MagazzinoService servizio;

    @BeforeEach
    void setUp() {
        amb = new AmbienteServizi();
        servizio = amb.magazzinoService;
    }

    @AfterEach
    void tearDown() {
        amb.close();
    }

    /** Scheda IN_VERIFICA_MAGAZZINO con manodopera 60,00 e voce DA_ORDINARE su SCH-01 (esaurito, 120,00). */
    private Integer schedaInVerifica() {
        amb.esaurito("SCH-01", "120.00");
        Integer id = amb.schedaInDiagnosi("SN-001");
        amb.preventivoService.impostaCostoManodopera(id, euro("60.00"));
        amb.preventivoService.aggiungiRicambio(id, "SCH-01");
        amb.preventivoService.richiediVerificaMagazzino(id);
        return id;
    }

    /** Porta la scheda da IN_VERIFICA_MAGAZZINO a IN_ATTESA_RICAMBI (conferma, invio, approvazione). */
    private Integer schedaInAttesaRicambi() {
        Integer id = schedaInVerifica();
        servizio.confermaRicambiOrdinabili(id);
        amb.preventivoService.inviaPreventivo(id);
        amb.preventivoService.approvaPreventivo(id);
        return id;
    }

    @Test
    void costruttoreRifiutaDipendenzeNulle() {
        assertThrows(NullPointerException.class, () -> new MagazzinoService(null, amb.ordineRepo, amb.schedaService));
        assertThrows(NullPointerException.class, () -> new MagazzinoService(amb.ricambioRepo, null, amb.schedaService));
        assertThrows(NullPointerException.class, () -> new MagazzinoService(amb.ricambioRepo, amb.ordineRepo, null));
    }

    @Test
    void inserisciRicambioPersisteEConsultaInventarioOrdinaPerCodice() {
        Ricambio inserito = servizio.inserisciRicambio(" Z-01 ", "Altoparlante", QualitaRicambio.COMPATIBILE, euro("12.5"), 4, Reperibilita.DISPONIBILE);
        servizio.inserisciRicambio("A-01", "Batteria", QualitaRicambio.ORIGINALE, euro("40.00"), 0, Reperibilita.DA_VERIFICARE);
        servizio.rifornisciRicambio("Z-01", 1);

        assertEquals("Z-01", inserito.getCodiceRicambio());
        assertEquals(euro("12.50"), inserito.getPrezzoUnitario());
        List<Ricambio> inventario = servizio.consultaInventario();
        assertEquals(2, inventario.size());
        assertEquals("A-01", inventario.get(0).getCodiceRicambio());
        assertEquals("Z-01", inventario.get(1).getCodiceRicambio());
        assertEquals(5, inventario.get(1).getGiacenza());
        assertEquals(QualitaRicambio.COMPATIBILE, inventario.get(1).getQualita());
        assertEquals(euro("12.50"), inventario.get(1).getPrezzoUnitario());
    }

    @Test
    void inserisciRicambioRifiutaDuplicatiEDatiIncoerenti() {
        amb.disponibile("A-01", "40.00", 2);

        assertThrows(DatiNonValidiException.class,
                () -> servizio.inserisciRicambio("A-01", "Altro", QualitaRicambio.ORIGINALE, euro("10.00"), 9, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.inserisciRicambio("B-01", "Cover", QualitaRicambio.ORIGINALE, euro("10.00"), 0, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.inserisciRicambio("B-01", "Cover", QualitaRicambio.ORIGINALE, euro("10.00"), 3, Reperibilita.ORDINABILE));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.inserisciRicambio("B-01", "Cover", QualitaRicambio.ORIGINALE, euro("0.00"), 1, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.inserisciRicambio("B-01", "Cover", null, euro("10.00"), 1, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.inserisciRicambio(" ", "Cover", QualitaRicambio.ORIGINALE, euro("10.00"), 1, Reperibilita.DISPONIBILE));

        assertEquals(1, servizio.consultaInventario().size());
        assertEquals(2, amb.giacenza("A-01"));
        assertEquals("Ricambio A-01", amb.ricambioRepo.trovaPerCodice("A-01").getNome());
    }

    @Test
    void rifornisciRicambioIncrementaGiacenzaERipristinaDisponibile() {
        amb.esaurito("A-01", "40.00");

        servizio.rifornisciRicambio("A-01", 4);

        assertEquals(4, amb.giacenza("A-01"));
        assertEquals(Reperibilita.DISPONIBILE, amb.reperibilita("A-01"));
        assertEquals(euro("40.00"), amb.ricambioRepo.trovaPerCodice("A-01").getPrezzoUnitario());
    }

    @Test
    void rifornisciRicambioRifiutaCodiceInesistenteEQuantitaNonPositiva() {
        amb.disponibile("A-01", "40.00", 2);

        assertThrows(ElementoNonTrovatoException.class, () -> servizio.rifornisciRicambio("NON-ESISTE", 3));
        assertThrows(DatiNonValidiException.class, () -> servizio.rifornisciRicambio("A-01", 0));
        assertThrows(DatiNonValidiException.class, () -> servizio.rifornisciRicambio("A-01", -2));
        assertThrows(DatiNonValidiException.class, () -> servizio.rifornisciRicambio("A-01", null));
        assertThrows(DatiNonValidiException.class, () -> servizio.rifornisciRicambio(null, 1));

        assertEquals(2, amb.giacenza("A-01"));
    }

    @Test
    void rifornimentoIntermedioNonVieneSovrascrittoDalRilascioDellaScheda() {
        amb.disponibile("A-01", "40.00", 2);
        Integer id = amb.schedaInDiagnosi("SN-001");
        amb.preventivoService.aggiungiRicambio(id, "A-01");
        assertEquals(1, amb.giacenza("A-01"));

        servizio.rifornisciRicambio("A-01", 5);
        assertEquals(6, amb.giacenza("A-01"));
        amb.preventivoService.rimuoviRicambio(id, "A-01");

        assertEquals(7, amb.giacenza("A-01"), "Delta atomico +1 sul valore corrente, senza Lost Update");
    }

    @Test
    void confermaRicambiOrdinabiliRiportaInDiagnosiEPersisteLaReperibilita() {
        Integer id = schedaInVerifica();
        List<SchedaRiparazione> inVerifica = servizio.schedeInVerifica();
        assertEquals(1, inVerifica.size());
        assertEquals(id, inVerifica.get(0).getIdScheda());

        servizio.confermaRicambiOrdinabili(id);

        assertEquals(StatoScheda.IN_DIAGNOSI, amb.ricarica(id).getStatoCorrente());
        assertEquals(Reperibilita.ORDINABILE, amb.reperibilita("SCH-01"));
        assertEquals(0, amb.giacenza("SCH-01"));
        assertTrue(servizio.schedeInVerifica().isEmpty());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.confermaRicambiOrdinabili(id));
    }

    @Test
    void confermaNonConsentitaSeLaSchedaNonEInVerifica() {
        Integer id = amb.schedaInDiagnosi("SN-001");

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.confermaRicambiOrdinabili(id));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.confermaRicambiOrdinabili(99));
    }

    @Test
    void segnalaFuoriProduzioneRendeNonRiparabileERilasciaGliImpegnati() {
        amb.disponibile("A-01", "15.00", 2);
        amb.esaurito("SCH-01", "120.00");
        Integer id = amb.schedaInDiagnosi("SN-001");
        amb.preventivoService.aggiungiRicambio(id, "A-01");
        amb.preventivoService.aggiungiRicambio(id, "SCH-01");
        amb.preventivoService.richiediVerificaMagazzino(id);
        assertEquals(1, amb.giacenza("A-01"));

        servizio.segnalaFuoriProduzione(id, "SCH-01");

        assertEquals(StatoScheda.NON_RIPARABILE, amb.ricarica(id).getStatoCorrente());
        assertEquals(Reperibilita.FUORI_PRODUZIONE, amb.reperibilita("SCH-01"));
        assertEquals(2, amb.giacenza("A-01"));
        assertEquals(List.of(EventoScheda.RICAMBIO_FUORI_PRODUZIONE), amb.notifiche.eventi());
        Pagamento rimborso = amb.schedaService.consegnaDispositivo(id);
        assertEquals(TipoPagamento.RIMBORSO, rimborso.getTipo());
        assertEquals(2, amb.giacenza("A-01"));
    }

    @Test
    void segnalaFuoriProduzioneRifiutaRicambiNonValidiOStatoNonAmmesso() {
        Integer id = schedaInVerifica();
        amb.disponibile("A-01", "15.00", 2);

        assertThrows(ElementoNonTrovatoException.class, () -> servizio.segnalaFuoriProduzione(id, "NON-ESISTE"));
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.segnalaFuoriProduzione(id, "A-01"),
                "Il ricambio non e' tra le voci DA_ORDINARE della scheda");
        assertEquals(StatoScheda.IN_VERIFICA_MAGAZZINO, amb.ricarica(id).getStatoCorrente());
        assertEquals(Reperibilita.DA_VERIFICARE, amb.reperibilita("SCH-01"));

        servizio.confermaRicambiOrdinabili(id);
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.segnalaFuoriProduzione(id, "SCH-01"));
        assertEquals(Reperibilita.ORDINABILE, amb.reperibilita("SCH-01"));
    }

    @Test
    void rinunciaDuranteLaVerificaAnnullaLaScheda() {
        Integer id = schedaInVerifica();

        amb.schedaService.registraRinuncia(id);

        assertEquals(StatoScheda.ANNULLATA, amb.ricarica(id).getStatoCorrente());
        assertTrue(servizio.schedeInVerifica().isEmpty());
        assertEquals(Reperibilita.DA_VERIFICARE, amb.reperibilita("SCH-01"));
    }

    @Test
    void flussoCompletoOrdineRicezioneRiparazioneEConsegna() {
        Integer id = schedaInAttesaRicambi();
        assertEquals(StatoScheda.IN_ATTESA_RICAMBI, amb.ricarica(id).getStatoCorrente());
        List<SchedaRiparazione> inAttesa = servizio.schedeInAttesaRicambi();
        assertEquals(1, inAttesa.size());
        assertEquals(id, inAttesa.get(0).getIdScheda());

        LocalDate primaOrdine = LocalDate.now();
        OrdineAcquisto ordine = servizio.emettiOrdine(id);

        assertNotNull(ordine.getIdOrdine());
        assertEquals(StatoOrdine.IN_CORSO, ordine.getStatoOrdine());
        assertDataOdierna(primaOrdine, ordine.getDataOrdine());
        assertEquals(1, ordine.getRicambiOrdinati().size());
        OrdineAcquisto salvato = amb.ordineRepo.trovaPerScheda(id);
        assertEquals(ordine.getIdOrdine(), salvato.getIdOrdine());
        assertEquals("SCH-01", salvato.getRicambiOrdinati().iterator().next().getCodiceRicambio());
        assertNotNull(amb.ricarica(id).getOrdineAcquisto());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.emettiOrdine(id));

        LocalDate primaRicezione = LocalDate.now();
        servizio.registraRicezioneOrdine(ordine.getIdOrdine());

        SchedaRiparazione inRiparazione = amb.ricarica(id);
        assertEquals(StatoScheda.IN_RIPARAZIONE, inRiparazione.getStatoCorrente());
        assertEquals(StatoVoce.IMPEGNATO, inRiparazione.getPreventivo().getVociRicambio().get(0).getStato());
        assertEquals(StatoOrdine.RICEVUTO, inRiparazione.getOrdineAcquisto().getStatoOrdine());
        assertDataOdierna(primaRicezione, amb.ordineRepo.trovaPerId(ordine.getIdOrdine()).getDataRicezione());
        assertEquals(0, amb.giacenza("SCH-01"), "Il pezzo ordinato non consuma giacenza libera");
        assertTrue(servizio.schedeInAttesaRicambi().isEmpty());
        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.registraRicezioneOrdine(ordine.getIdOrdine()));

        amb.schedaService.chiudiRiparazione(id);
        Pagamento saldo = amb.schedaService.consegnaDispositivo(id);
        assertEquals(euro("170.00"), saldo.getImporto(), "Saldo = 60,00 + 120,00 - 10,00");
        assertEquals(0, amb.giacenza("SCH-01"));
        assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO, EventoScheda.RIPARAZIONE_COMPLETATA), amb.notifiche.eventi());
    }

    @Test
    void emettiOrdineNonConsentitoFuoriDaInAttesaRicambi() {
        Integer id = schedaInVerifica();

        assertThrows(OperazioneNonConsentitaException.class, () -> servizio.emettiOrdine(id));
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.emettiOrdine(99));
        assertThrows(DatiNonValidiException.class, () -> servizio.emettiOrdine(null));

        assertNull(amb.ordineRepo.trovaPerScheda(id));
    }

    @Test
    void registraRicezioneOrdineSegnalaOrdiniInesistenti() {
        assertThrows(ElementoNonTrovatoException.class, () -> servizio.registraRicezioneOrdine(99));
        assertThrows(DatiNonValidiException.class, () -> servizio.registraRicezioneOrdine(null));
    }
}
