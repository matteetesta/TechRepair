package it.unibg.techrepair.saldo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pattern Strategy per il saldo alla consegna (Specifica sez. 3, RF-14, RQ-01): importi esatti con due decimali.
 */
public class CalcoloSaldoStrategyTest {

    @Test
    public void ilCostoDiDiagnosiEDiDieciEuro() {
        assertEquals(new BigDecimal("10.00"), CalcoloSaldoStrategy.COSTO_DIAGNOSI);
    }

    @ParameterizedTest(name = "totale {0} -> saldo {1}")
    @CsvSource({
        "25.00, 15.00",
        "25, 15.00",
        "10.00, 0.00",
        "10.01, 0.01",
        "7.00, 0.00",
        "0.00, 0.00",
        "123.45, 113.45"
    })
    public void riparazioneCompletataSaldoMaxZeroTotaleMenoDieci(String totale, String saldoAtteso) {
        BigDecimal saldo = new SaldoRiparazioneCompletataStrategy().calcolaSaldo(new BigDecimal(totale));

        assertEquals(new BigDecimal(saldoAtteso), saldo);
        assertEquals(2, saldo.scale());
    }

    @Test
    public void riparazioneCompletataRichiedeIlTotale() {
        assertThrows(NullPointerException.class, () -> new SaldoRiparazioneCompletataStrategy().calcolaSaldo(null));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0.00", "25.00", "7.00"})
    public void schedaAnnullataSaldoZero(String totale) {
        BigDecimal saldo = new SaldoSchedaAnnullataStrategy().calcolaSaldo(totale == null ? null : new BigDecimal(totale));

        assertEquals(new BigDecimal("0.00"), saldo);
        assertEquals(2, saldo.scale());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0.00", "25.00"})
    public void nonRiparabileRimborsoDiDieciEuro(String totale) {
        BigDecimal saldo = new RimborsoNonRiparabileStrategy().calcolaSaldo(totale == null ? null : new BigDecimal(totale));

        assertEquals(new BigDecimal("-10.00"), saldo);
        assertEquals(2, saldo.scale());
    }

    @Test
    public void leStrategieSonoIntercambiabili() {
        CalcoloSaldoStrategy[] strategie = {
            new SaldoRiparazioneCompletataStrategy(),
            new SaldoSchedaAnnullataStrategy(),
            new RimborsoNonRiparabileStrategy()
        };
        String[] attesi = {"30.00", "0.00", "-10.00"};

        for (int i = 0; i < strategie.length; i++) {
            assertEquals(new BigDecimal(attesi[i]), strategie[i].calcolaSaldo(new BigDecimal("40.00")));
        }
    }
}
