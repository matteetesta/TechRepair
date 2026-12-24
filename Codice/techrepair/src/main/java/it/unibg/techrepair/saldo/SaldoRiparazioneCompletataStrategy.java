package it.unibg.techrepair.saldo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Restituisce max(0,00; totale - 10,00).
 */
public class SaldoRiparazioneCompletataStrategy implements CalcoloSaldoStrategy {

    /**
     * Default constructor
     */
    public SaldoRiparazioneCompletataStrategy() {
    }

    /**
     * @param totalePreventivo 
     * @return
     */
    @Override
    public BigDecimal calcolaSaldo(BigDecimal totalePreventivo) {
        Objects.requireNonNull(totalePreventivo, "Il totale del preventivo e' obbligatorio.");
        if (totalePreventivo.signum() < 0) {
            throw new IllegalArgumentException("Il totale del preventivo non puo' essere negativo.");
        }
        return totalePreventivo.subtract(COSTO_DIAGNOSI).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

}