package it.unibg.techrepair.dominio;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 *
 */
public class CambioStato {

    /**
     * Default constructor
     */
    public CambioStato() {
    }

    /**
     *
     */
    private StatoScheda stato;

    /**
     *
     */
    private LocalDateTime data;


    /**
     * @param stato
     * @param data
     */
    public CambioStato(StatoScheda stato, LocalDateTime data) {
        this.stato = Objects.requireNonNull(stato, "Lo stato del cambio di stato e' obbligatorio.");
        this.data = Objects.requireNonNull(data, "La data del cambio di stato e' obbligatoria.");
    }

    /**
     * @return
     */
    public StatoScheda getStato() {
        return stato;
    }

    /**
     * @return
     */
    public LocalDateTime getData() {
        return data;
    }

}
