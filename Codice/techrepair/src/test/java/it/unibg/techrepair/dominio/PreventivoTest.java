package it.unibg.techrepair.dominio;

import static it.unibg.techrepair.dominio.FixtureDominio.disponibile;
import static it.unibg.techrepair.dominio.FixtureDominio.esaurito;
import static it.unibg.techrepair.dominio.FixtureDominio.euro;
import static it.unibg.techrepair.dominio.FixtureDominio.fuoriProduzione;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Regole del Preventivo: voci IMPEGNATO/DA_ORDINARE, totale, invio, decisione e blocco dopo l'approvazione (RF-05 - RF-09, RD-03, Specifica sez. 7).
 */
public class PreventivoTest {

    private static final LocalDate OGGI = LocalDate.of(2026, 12, 15);

    @Test
    public void nuovoPreventivoEInBozzaSenzaVociEConManodoperaZero() {
        Preventivo preventivo = new Preventivo();

        assertEquals(StatoPreventivo.BOZZA, preventivo.getStatoPreventivo());
        assertTrue(preventivo.getVociRicambio().isEmpty());
        assertEquals(euro("0.00"), preventivo.getCostoManodopera());
        assertEquals(euro("0.00"), preventivo.calcolaTotale());
        assertNull(preventivo.getDataInvio());
        assertNull(preventivo.getDataDecisione());
    }

    @Test
    public void impostaCostoManodoperaMemorizzaDueDecimaliERifiutaValoriNonValidi() {
        Preventivo preventivo = new Preventivo();

        preventivo.impostaCostoManodopera(euro("15.5"));

        assertEquals(euro("15.50"), preventivo.getCostoManodopera());
        assertThrows(DatiNonValidiException.class, () -> preventivo.impostaCostoManodopera(euro("-1.00")));
        assertThrows(DatiNonValidiException.class, () -> preventivo.impostaCostoManodopera(euro("1.234")));
        assertThrows(DatiNonValidiException.class, () -> preventivo.impostaCostoManodopera(null));
        assertEquals(euro("15.50"), preventivo.getCostoManodopera());
    }

    @Test
    public void aggiungiVoceImpegnaUnRicambioDisponibile() {
        Preventivo preventivo = new Preventivo();
        Ricambio ricambio = disponibile("R-1", "20.00", 1);

        VoceRicambio voce = preventivo.aggiungiVoce(ricambio);

        assertTrue(voce.isImpegnato());
        assertEquals(StatoVoce.IMPEGNATO, voce.getStato());
        assertEquals(ricambio, voce.getRicambio());
        assertEquals(0, ricambio.getGiacenza());
        assertEquals(Reperibilita.DA_VERIFICARE, ricambio.getReperibilita());
        assertEquals(List.of(voce), preventivo.getVociRicambio());
    }

    @Test
    public void aggiungiVoceMarcaDaOrdinareUnRicambioEsauritoSenzaToccareLaGiacenza() {
        Preventivo preventivo = new Preventivo();
        Ricambio ricambio = esaurito("R-1", "20.00");

        VoceRicambio voce = preventivo.aggiungiVoce(ricambio);

        assertFalse(voce.isImpegnato());
        assertEquals(StatoVoce.DA_ORDINARE, voce.getStato());
        assertEquals(0, ricambio.getGiacenza());
        assertTrue(preventivo.haVociDaOrdinare());
        assertEquals(Set.of(ricambio), preventivo.getRicambiDaOrdinare());
    }

    @Test
    public void aggiungiVoceRifiutaRicambiDuplicatiAncheSeIstanzeDiverse() {
        Preventivo preventivo = new Preventivo();
        Ricambio ricambio = disponibile("R-1", "20.00", 3);
        preventivo.aggiungiVoce(ricambio);

        assertThrows(DatiNonValidiException.class, () -> preventivo.aggiungiVoce(ricambio));
        assertThrows(DatiNonValidiException.class, () -> preventivo.aggiungiVoce(disponibile("R-1", "20.00", 3)));
        assertEquals(1, preventivo.getVociRicambio().size());
        assertEquals(2, ricambio.getGiacenza());
    }

    @Test
    public void aggiungiVoceRifiutaUnRicambioFuoriProduzione() {
        Preventivo preventivo = new Preventivo();

        assertThrows(OperazioneNonConsentitaException.class, () -> preventivo.aggiungiVoce(fuoriProduzione("R-1", "20.00")));
        assertTrue(preventivo.getVociRicambio().isEmpty());
    }

    @Test
    public void rimuoviVoceRilasciaSoloIRicambiImpegnati() {
        Preventivo preventivo = new Preventivo();
        Ricambio impegnato = disponibile("R-1", "20.00", 1);
        Ricambio daOrdinare = esaurito("R-2", "30.00");
        preventivo.aggiungiVoce(impegnato);
        preventivo.aggiungiVoce(daOrdinare);

        preventivo.rimuoviVoce(impegnato);
        preventivo.rimuoviVoce(daOrdinare);

        assertEquals(1, impegnato.getGiacenza());
        assertEquals(Reperibilita.DISPONIBILE, impegnato.getReperibilita());
        assertEquals(0, daOrdinare.getGiacenza());
        assertTrue(preventivo.getVociRicambio().isEmpty());
    }

    @Test
    public void rimuoviVoceIndividuaLaVocePerCodiceERilasciaLIstanzaPassata() {
        Preventivo preventivo = new Preventivo();
        preventivo.aggiungiVoce(disponibile("R-1", "20.00", 1));
        Ricambio caricatoDalDatabase = new Ricambio("R-1", "Ricambio R-1", QualitaRicambio.ORIGINALE, euro("20.00"), 0, Reperibilita.DA_VERIFICARE);

        preventivo.rimuoviVoce(caricatoDalDatabase);

        assertEquals(1, caricatoDalDatabase.getGiacenza());
        assertTrue(preventivo.getVociRicambio().isEmpty());
    }

    @Test
    public void rimuoviVoceDiUnRicambioAssenteSollevaDatiNonValidi() {
        Preventivo preventivo = new Preventivo();

        assertThrows(DatiNonValidiException.class, () -> preventivo.rimuoviVoce(disponibile("R-9", "1.00", 1)));
    }

    @Test
    public void calcolaTotaleSommaManodoperaEPrezziDelleVoci() {
        Preventivo preventivo = new Preventivo();
        preventivo.impostaCostoManodopera(euro("15.00"));
        preventivo.aggiungiVoce(disponibile("R-1", "20.10", 1));
        preventivo.aggiungiVoce(esaurito("R-2", "4.95"));

        assertEquals(euro("40.05"), preventivo.calcolaTotale());
    }

    @Test
    public void isInviabileConSolaManodoperaPositiva() {
        Preventivo preventivo = new Preventivo();
        assertFalse(preventivo.isInviabile());

        preventivo.impostaCostoManodopera(euro("5.00"));

        assertTrue(preventivo.isInviabile());
    }

    @Test
    public void isInviabileConRicambiImpegnatiAncheSenzaManodopera() {
        Preventivo preventivo = new Preventivo();
        preventivo.aggiungiVoce(disponibile("R-1", "20.00", 1));

        assertTrue(preventivo.isInviabile());
    }

    @Test
    public void isInviabileSoloQuandoIRicambiDaOrdinareSonoOrdinabili() {
        Preventivo preventivo = new Preventivo();
        Ricambio daOrdinare = esaurito("R-1", "20.00");
        preventivo.aggiungiVoce(daOrdinare);
        assertFalse(preventivo.isInviabile());

        daOrdinare.segnaOrdinabile();

        assertTrue(preventivo.isInviabile());
    }

    @Test
    public void inviaPortaInInviatoConData() {
        Preventivo preventivo = new Preventivo();
        preventivo.impostaCostoManodopera(euro("5.00"));

        preventivo.invia(OGGI);

        assertEquals(StatoPreventivo.INVIATO, preventivo.getStatoPreventivo());
        assertEquals(OGGI, preventivo.getDataInvio());
        assertFalse(preventivo.isInviabile());
    }

    @Test
    public void inviaSenzaRicambiEConManodoperaZeroSollevaDatiNonValidi() {
        Preventivo preventivo = new Preventivo();

        assertThrows(DatiNonValidiException.class, () -> preventivo.invia(OGGI));
        assertEquals(StatoPreventivo.BOZZA, preventivo.getStatoPreventivo());
    }

    @Test
    public void inviaConRicambiDaOrdinareNonVerificatiSollevaOperazioneNonConsentita() {
        Preventivo preventivo = new Preventivo();
        preventivo.aggiungiVoce(esaurito("R-1", "20.00"));

        assertThrows(OperazioneNonConsentitaException.class, () -> preventivo.invia(OGGI));
        assertEquals(StatoPreventivo.BOZZA, preventivo.getStatoPreventivo());
    }

    @Test
    public void inviaUnPreventivoGiaInviatoSollevaOperazioneNonConsentita() {
        Preventivo preventivo = inviato();

        assertThrows(OperazioneNonConsentitaException.class, () -> preventivo.invia(OGGI));
    }

    @Test
    public void riportaInBozzaRendeDiNuovoInviabile() {
        Preventivo preventivo = inviato();

        preventivo.riportaInBozza();

        assertEquals(StatoPreventivo.BOZZA, preventivo.getStatoPreventivo());
        assertTrue(preventivo.isInviabile());
    }

    @Test
    public void approvaERegistraLaDataDellaDecisione() {
        Preventivo preventivo = inviato();

        preventivo.approva(OGGI);

        assertEquals(StatoPreventivo.APPROVATO, preventivo.getStatoPreventivo());
        assertEquals(OGGI, preventivo.getDataDecisione());
    }

    @Test
    public void rifiutaERegistraLaDataDellaDecisione() {
        Preventivo preventivo = inviato();

        preventivo.rifiuta(OGGI);

        assertEquals(StatoPreventivo.RIFIUTATO, preventivo.getStatoPreventivo());
        assertEquals(OGGI, preventivo.getDataDecisione());
    }

    @Test
    public void laDecisioneRichiedeUnPreventivoInviato() {
        Preventivo bozza = new Preventivo();
        bozza.impostaCostoManodopera(euro("5.00"));

        assertThrows(OperazioneNonConsentitaException.class, () -> bozza.approva(OGGI));
        assertThrows(OperazioneNonConsentitaException.class, () -> bozza.rifiuta(OGGI));
        assertEquals(StatoPreventivo.BOZZA, bozza.getStatoPreventivo());
    }

    @Test
    public void unPreventivoApprovatoEBloccato() {
        Preventivo preventivo = inviato();
        Ricambio ricambio = disponibile("R-1", "20.00", 2);
        preventivo.approva(OGGI);

        assertBloccato(preventivo, ricambio);
        assertEquals(StatoPreventivo.APPROVATO, preventivo.getStatoPreventivo());
        assertEquals(2, ricambio.getGiacenza());
    }

    @Test
    public void unPreventivoRifiutatoEBloccato() {
        Preventivo preventivo = inviato();
        Ricambio ricambio = disponibile("R-1", "20.00", 2);
        preventivo.rifiuta(OGGI);

        assertBloccato(preventivo, ricambio);
        assertEquals(StatoPreventivo.RIFIUTATO, preventivo.getStatoPreventivo());
    }

    @Test
    public void assegnaRicambiOrdinatiPortaLeVociAImpegnatoSenzaToccareLaGiacenza() {
        Preventivo preventivo = new Preventivo();
        Ricambio daOrdinare = esaurito("R-1", "20.00");
        preventivo.aggiungiVoce(daOrdinare);
        daOrdinare.segnaOrdinabile();
        preventivo.invia(OGGI);
        preventivo.approva(OGGI);

        preventivo.assegnaRicambiOrdinati();

        assertFalse(preventivo.haVociDaOrdinare());
        assertTrue(preventivo.getRicambiDaOrdinare().isEmpty());
        assertTrue(preventivo.getVociRicambio().get(0).isImpegnato());
        assertEquals(0, daOrdinare.getGiacenza());
    }

    @Test
    public void assegnaRicambiOrdinatiRichiedeUnPreventivoApprovato() {
        Preventivo preventivo = new Preventivo();
        preventivo.aggiungiVoce(esaurito("R-1", "20.00"));

        assertThrows(OperazioneNonConsentitaException.class, preventivo::assegnaRicambiOrdinati);
        assertTrue(preventivo.haVociDaOrdinare());
    }

    @Test
    public void rilasciaRicambiImpegnatiNonIncrementaMaiIDaOrdinare() {
        Preventivo preventivo = new Preventivo();
        Ricambio impegnato = disponibile("R-1", "20.00", 1);
        Ricambio daOrdinare = esaurito("R-2", "20.00");
        preventivo.aggiungiVoce(impegnato);
        preventivo.aggiungiVoce(daOrdinare);

        preventivo.rilasciaRicambiImpegnati();

        assertEquals(1, impegnato.getGiacenza());
        assertEquals(0, daOrdinare.getGiacenza());
    }

    @Test
    public void leVociNonSonoModificabiliDallEsterno() {
        Preventivo preventivo = new Preventivo();
        preventivo.aggiungiVoce(disponibile("R-1", "20.00", 1));

        assertThrows(UnsupportedOperationException.class, () -> preventivo.getVociRicambio().clear());
    }

    private static Preventivo inviato() {
        Preventivo preventivo = new Preventivo();
        preventivo.impostaCostoManodopera(euro("25.00"));
        preventivo.invia(OGGI);
        return preventivo;
    }

    private static void assertBloccato(Preventivo preventivo, Ricambio ricambio) {
        List<Executable> modifiche = List.of(
                () -> preventivo.impostaCostoManodopera(euro("1.00")),
                () -> preventivo.aggiungiVoce(ricambio),
                () -> preventivo.rimuoviVoce(ricambio),
                preventivo::riportaInBozza,
                () -> preventivo.invia(OGGI),
                () -> preventivo.approva(OGGI),
                () -> preventivo.rifiuta(OGGI));
        for (Executable modifica : modifiche) {
            assertThrows(OperazioneNonConsentitaException.class, modifica);
        }
    }
}
