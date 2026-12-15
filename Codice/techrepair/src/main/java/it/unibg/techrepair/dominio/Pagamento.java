package it.unibg.techrepair.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 *
 */
public class Pagamento {

    /**
     * Default constructor
     */
    public Pagamento() {
    }

    /**
     *
     */
    private Integer idPagamento;

    /**
     *
     */
    private LocalDate data;

    /**
     *
     */
    private BigDecimal importo;

    /**
     *
     */
    private TipoPagamento tipo;


    /**
     * L'importo e' memorizzato con 2 decimali (RD-03); un importo con piu' di 2 decimali e' rifiutato.
     * @param importo
     * @param tipo
     * @param data
     */
    public Pagamento(BigDecimal importo, TipoPagamento tipo, LocalDate data) {
        Objects.requireNonNull(importo, "L'importo del pagamento e' obbligatorio.");
        if (importo.stripTrailingZeros().scale() > 2) {
            throw new DatiNonValidiException("L'importo del pagamento puo' avere al massimo 2 cifre decimali.");
        }
        this.importo = importo.setScale(2);
        this.tipo = Objects.requireNonNull(tipo, "Il tipo di pagamento e' obbligatorio.");
        this.data = Objects.requireNonNull(data, "La data del pagamento e' obbligatoria.");
    }

    /**
     * Assegna l'identificativo generato dal database (layer persistenza).
     * @param idPagamento
     */
    public void setIdPagamento(Integer idPagamento) {
        this.idPagamento = idPagamento;
    }

    /**
     * @return
     */
    public Integer getIdPagamento() {
        return idPagamento;
    }

    /**
     * @return
     */
    public LocalDate getData() {
        return data;
    }

    /**
     * @return
     */
    public BigDecimal getImporto() {
        return importo;
    }

    /**
     * @return
     */
    public TipoPagamento getTipo() {
        return tipo;
    }

}
