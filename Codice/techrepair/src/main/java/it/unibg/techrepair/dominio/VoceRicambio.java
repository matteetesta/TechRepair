package it.unibg.techrepair.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Senza identificativo proprio: il costruttore pubblico VoceRicambio(ricambio, stato) basta anche per la ricostruzione dal database (non tocca la giacenza).
 */
public class VoceRicambio {

    /**
     * Default constructor
     */
    public VoceRicambio() {
    }

    /**
     *
     */
    private StatoVoce stato;


    /**
     *
     */
    private Ricambio ricambio;

    /**
     * @param ricambio
     * @param stato
     */
    public VoceRicambio(Ricambio ricambio, StatoVoce stato) {
        this.ricambio = Objects.requireNonNull(ricambio, "Il ricambio della voce e' obbligatorio.");
        this.stato = Objects.requireNonNull(stato, "Lo stato della voce e' obbligatorio.");
    }

    /**
     * @return
     */
    public Boolean isImpegnato() {
        return stato == StatoVoce.IMPEGNATO;
    }

    /**
     * DA_ORDINARE -> IMPEGNATO, senza toccare la giacenza (ricambio arrivato con l'ordine di acquisto).
     */
    public void segnaImpegnato() {
        stato = StatoVoce.IMPEGNATO;
    }

    /**
     * @return
     */
    public BigDecimal getPrezzo() {
        return ricambio.getPrezzoUnitario();
    }

    /**
     * @return
     */
    public StatoVoce getStato() {
        return stato;
    }

    /**
     * @return
     */
    public Ricambio getRicambio() {
        return ricambio;
    }

}
