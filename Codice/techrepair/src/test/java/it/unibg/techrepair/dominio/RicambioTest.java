package it.unibg.techrepair.dominio;

import static it.unibg.techrepair.dominio.FixtureDominio.disponibile;
import static it.unibg.techrepair.dominio.FixtureDominio.esaurito;
import static it.unibg.techrepair.dominio.FixtureDominio.euro;
import static it.unibg.techrepair.dominio.FixtureDominio.fuoriProduzione;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Regole di magazzino del Ricambio: impegno, rilascio, rifornimento e coerenza giacenza-reperibilita' (Specifica sez. 1 e 7, RF-09, RF-19).
 */
public class RicambioTest {

    @Test
    public void costruttoreMemorizzaIDatiConPrezzoADueDecimali() {
        Ricambio ricambio = new Ricambio("DSP-01", "Display", QualitaRicambio.COMPATIBILE, euro("39.9"), 4, Reperibilita.DISPONIBILE);

        assertEquals("DSP-01", ricambio.getCodiceRicambio());
        assertEquals("Display", ricambio.getNome());
        assertEquals(QualitaRicambio.COMPATIBILE, ricambio.getQualita());
        assertEquals(euro("39.90"), ricambio.getPrezzoUnitario());
        assertEquals(4, ricambio.getGiacenza());
        assertEquals(Reperibilita.DISPONIBILE, ricambio.getReperibilita());
    }

    @ParameterizedTest
    @CsvSource({
        "0, DISPONIBILE",
        "2, FUORI_PRODUZIONE",
        "2, ORDINABILE",
        "-1, DA_VERIFICARE"
    })
    public void costruttoreRifiutaCombinazioniIncoerentiTraGiacenzaEReperibilita(int giacenza, Reperibilita reperibilita) {
        assertThrows(DatiNonValidiException.class,
                () -> new Ricambio("R-1", "Batteria", QualitaRicambio.ORIGINALE, euro("10.00"), giacenza, reperibilita));
    }

    @Test
    public void costruttoreRifiutaDatiObbligatoriMancantiOPrezzoNonValido() {
        assertThrows(DatiNonValidiException.class,
                () -> new Ricambio(" ", "Batteria", QualitaRicambio.ORIGINALE, euro("10.00"), 1, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class,
                () -> new Ricambio("R-1", "", QualitaRicambio.ORIGINALE, euro("10.00"), 1, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class,
                () -> new Ricambio("R-1", "Batteria", null, euro("10.00"), 1, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class,
                () -> new Ricambio("R-1", "Batteria", QualitaRicambio.ORIGINALE, euro("0.00"), 1, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class,
                () -> new Ricambio("R-1", "Batteria", QualitaRicambio.ORIGINALE, euro("9.999"), 1, Reperibilita.DISPONIBILE));
    }

    @Test
    public void impegnaDecrementaLaGiacenzaELasciaDisponibileSeResta() {
        Ricambio ricambio = disponibile("R-1", "10.00", 2);

        ricambio.impegna();

        assertEquals(1, ricambio.getGiacenza());
        assertEquals(Reperibilita.DISPONIBILE, ricambio.getReperibilita());
        assertTrue(ricambio.isDisponibile());
    }

    @Test
    public void impegnaPortaADaVerificareQuandoLaGiacenzaScendeAZero() {
        Ricambio ricambio = disponibile("R-1", "10.00", 1);

        ricambio.impegna();

        assertEquals(0, ricambio.getGiacenza());
        assertEquals(Reperibilita.DA_VERIFICARE, ricambio.getReperibilita());
        assertFalse(ricambio.isDisponibile());
    }

    @Test
    public void impegnaConGiacenzaZeroSollevaOperazioneNonConsentita() {
        Ricambio ricambio = esaurito("R-1", "10.00");

        assertThrows(OperazioneNonConsentitaException.class, ricambio::impegna);
        assertEquals(0, ricambio.getGiacenza());
        assertEquals(Reperibilita.DA_VERIFICARE, ricambio.getReperibilita());
    }

    @ParameterizedTest
    @EnumSource(value = Reperibilita.class, names = {"DA_VERIFICARE", "ORDINABILE"})
    public void rilasciaIncrementaLaGiacenzaERiportaADisponibile(Reperibilita reperibilitaIniziale) {
        Ricambio ricambio = new Ricambio("R-1", "Batteria", QualitaRicambio.ORIGINALE, euro("10.00"), 0, reperibilitaIniziale);

        ricambio.rilascia();

        assertEquals(1, ricambio.getGiacenza());
        assertEquals(Reperibilita.DISPONIBILE, ricambio.getReperibilita());
    }

    @Test
    public void impegnoERilascioSonoSimmetrici() {
        Ricambio ricambio = disponibile("R-1", "10.00", 1);

        ricambio.impegna();
        ricambio.rilascia();

        assertEquals(1, ricambio.getGiacenza());
        assertEquals(Reperibilita.DISPONIBILE, ricambio.getReperibilita());
    }

    @Test
    public void rifornisciIncrementaLaGiacenzaRiportaADisponibileEMantieneIlPrezzo() {
        Ricambio ricambio = fuoriProduzione("R-1", "12.50");

        ricambio.rifornisci(5);

        assertEquals(5, ricambio.getGiacenza());
        assertEquals(Reperibilita.DISPONIBILE, ricambio.getReperibilita());
        assertEquals(euro("12.50"), ricambio.getPrezzoUnitario());
    }

    @Test
    public void rifornisciRifiutaQuantitaNonPositive() {
        Ricambio ricambio = disponibile("R-1", "10.00", 1);

        assertThrows(DatiNonValidiException.class, () -> ricambio.rifornisci(0));
        assertThrows(DatiNonValidiException.class, () -> ricambio.rifornisci(-3));
        assertThrows(DatiNonValidiException.class, () -> ricambio.rifornisci(null));
        assertEquals(1, ricambio.getGiacenza());
    }

    @Test
    public void segnaOrdinabileMarcaUnRicambioEsaurito() {
        Ricambio ricambio = esaurito("R-1", "10.00");

        ricambio.segnaOrdinabile();

        assertEquals(Reperibilita.ORDINABILE, ricambio.getReperibilita());
        assertTrue(ricambio.isOrdinabile());
        assertFalse(ricambio.isFuoriProduzione());
    }

    @Test
    public void segnaOrdinabileNonAlteraUnRicambioDisponibile() {
        Ricambio ricambio = disponibile("R-1", "10.00", 2);

        ricambio.segnaOrdinabile();

        assertEquals(Reperibilita.DISPONIBILE, ricambio.getReperibilita());
    }

    @Test
    public void segnaFuoriProduzioneMarcaUnRicambioEsaurito() {
        Ricambio ricambio = esaurito("R-1", "10.00");

        ricambio.segnaFuoriProduzione();

        assertEquals(Reperibilita.FUORI_PRODUZIONE, ricambio.getReperibilita());
        assertTrue(ricambio.isFuoriProduzione());
        assertFalse(ricambio.isOrdinabile());
    }

    @Test
    public void segnaFuoriProduzioneRifiutaUnRicambioConGiacenza() {
        Ricambio ricambio = disponibile("R-1", "10.00", 2);

        assertThrows(OperazioneNonConsentitaException.class, ricambio::segnaFuoriProduzione);
        assertEquals(Reperibilita.DISPONIBILE, ricambio.getReperibilita());
    }

    @Test
    public void dueRicambiConLoStessoCodiceSonoUguali() {
        Ricambio a = disponibile("R-1", "10.00", 2);
        Ricambio b = esaurito("R-1", "10.00");
        Ricambio c = disponibile("R-2", "10.00", 2);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertNotEquals(a, null);
        assertEquals(new Ricambio(), new Ricambio());
    }

    @Test
    public void prezzoUnitarioRestaInvariatoDopoImpegnoERifornimento() {
        Ricambio ricambio = disponibile("R-1", "20.00", 1);

        ricambio.impegna();
        ricambio.rifornisci(3);

        assertEquals(new BigDecimal("20.00"), ricambio.getPrezzoUnitario());
    }
}
