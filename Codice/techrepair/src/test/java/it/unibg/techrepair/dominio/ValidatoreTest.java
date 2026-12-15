package it.unibg.techrepair.dominio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Regole di validazione dell'input (Specifica sez. 7, RF-18).
 */
public class ValidatoreTest {

    @Test
    public void validaObbligatorioAccettaUnValoreNonVuoto() {
        assertDoesNotThrow(() -> Validatore.validaObbligatorio("Apple", "marca"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    public void validaObbligatorioRifiutaValoriNulliVuotiOSoloSpazi(String valore) {
        DatiNonValidiException e = assertThrows(DatiNonValidiException.class, () -> Validatore.validaObbligatorio(valore, "seriale"));
        assertTrue(e.getMessage().contains("seriale"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"RSSMRA80A01H501U", "rssmra80a01h501u", "1234567890ABCDEF"})
    public void validaCodiceFiscaleAccetta16CaratteriAlfanumerici(String codiceFiscale) {
        assertDoesNotThrow(() -> Validatore.validaCodiceFiscale(codiceFiscale));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"RSSMRA80A01H501", "RSSMRA80A01H501UX", "RSSMRA80A01H501-", "RSSMRA80 01H501U", " RSSMRA80A01H501U"})
    public void validaCodiceFiscaleRifiutaFormatiNonValidi(String codiceFiscale) {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaCodiceFiscale(codiceFiscale));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0351234567", "+393331234567", "3"})
    public void validaTelefonoAccettaCifreConEventualePiuIniziale(String telefono) {
        assertDoesNotThrow(() -> Validatore.validaTelefono(telefono));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"+", "035 123456", "035-123456", "33a1234567", "39+3331234", "++39333"})
    public void validaTelefonoRifiutaFormatiNonValidi(String telefono) {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaTelefono(telefono));
    }

    @ParameterizedTest
    @ValueSource(strings = {"mario.rossi@example.it", "a@b.co", "nome+tag@studenti.unibg.it"})
    public void validaEmailAccettaIndirizziConChiocciolaEDominio(String email) {
        assertDoesNotThrow(() -> Validatore.validaEmail(email));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"mario.rossi", "mario@", "@example.it", "mario@example", "mario@@example.it", "mario rossi@example.it", "mario@example.", "mario@.it"})
    public void validaEmailRifiutaFormatiNonValidi(String email) {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaEmail(email));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "10", "10.5", "10.50", "10.500"})
    public void validaPrezzoUnitarioAccettaImportiPositiviConAlPiuDueDecimali(String prezzo) {
        assertDoesNotThrow(() -> Validatore.validaPrezzoUnitario(new BigDecimal(prezzo)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-1.00", "10.001"})
    public void validaPrezzoUnitarioRifiutaImportiNonPositiviOConPiuDiDueDecimali(String prezzo) {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaPrezzoUnitario(new BigDecimal(prezzo)));
    }

    @Test
    public void validaPrezzoUnitarioRifiutaIlValoreNullo() {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaPrezzoUnitario(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "5.00", "35.9"})
    public void validaCostoManodoperaAccettaImportiNonNegativiConAlPiuDueDecimali(String costo) {
        assertDoesNotThrow(() -> Validatore.validaCostoManodopera(new BigDecimal(costo)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "-10", "5.005"})
    public void validaCostoManodoperaRifiutaImportiNegativiOConPiuDiDueDecimali(String costo) {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaCostoManodopera(new BigDecimal(costo)));
    }

    @Test
    public void validaCostoManodoperaRifiutaIlValoreNullo() {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaCostoManodopera(null));
    }

    @Test
    public void validaIncrementoGiacenzaAccettaUnaQuantitaPositiva() {
        assertDoesNotThrow(() -> Validatore.validaIncrementoGiacenza(1));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    public void validaIncrementoGiacenzaRifiutaQuantitaNonPositive(int quantita) {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaIncrementoGiacenza(quantita));
    }

    @Test
    public void validaIncrementoGiacenzaRifiutaIlValoreNullo() {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaIncrementoGiacenza(null));
    }

    @ParameterizedTest
    @CsvSource({
        "5, DISPONIBILE",
        "1, DISPONIBILE",
        "0, DA_VERIFICARE",
        "0, ORDINABILE",
        "0, FUORI_PRODUZIONE"
    })
    public void validaCoerenzaGiacenzaAccettaLeCombinazioniCoerenti(int giacenza, Reperibilita reperibilita) {
        assertDoesNotThrow(() -> Validatore.validaCoerenzaGiacenza(giacenza, reperibilita));
    }

    @ParameterizedTest
    @CsvSource({
        "0, DISPONIBILE",
        "3, FUORI_PRODUZIONE",
        "3, ORDINABILE",
        "3, DA_VERIFICARE",
        "-1, DA_VERIFICARE"
    })
    public void validaCoerenzaGiacenzaRifiutaLeCombinazioniIncoerenti(int giacenza, Reperibilita reperibilita) {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaCoerenzaGiacenza(giacenza, reperibilita));
    }

    @Test
    public void validaCoerenzaGiacenzaRifiutaValoriNulli() {
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaCoerenzaGiacenza(null, Reperibilita.DISPONIBILE));
        assertThrows(DatiNonValidiException.class, () -> Validatore.validaCoerenzaGiacenza(1, null));
    }

    @Test
    public void validatoreNonEIstanziabile() throws Exception {
        Constructor<Validatore> costruttore = Validatore.class.getDeclaredConstructor();
        costruttore.setAccessible(true);
        InvocationTargetException e = assertThrows(InvocationTargetException.class, costruttore::newInstance);
        assertInstanceOf(AssertionError.class, e.getCause());
    }
}
