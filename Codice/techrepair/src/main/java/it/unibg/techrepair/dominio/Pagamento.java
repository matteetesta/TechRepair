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
        Objects.requireNonNull(tipo, "Il tipo di pagamento e' obbligatorio.");
        Objects.requireNonNull(data, "La data del pagamento e' obbligatoria.");
        if (importo.stripTrailingZeros().scale() > 2) {
            throw new DatiNonValidiException("L'importo del pagamento puo' avere al massimo 2 cifre decimali.");
        }
        Validatore.validaLimiteImporto(importo, "importo del pagamento");
        validaCoerenzaSegno(importo, tipo);
        this.importo = importo.setScale(2);
        this.tipo = tipo;
        this.data = data;
    }

    private static void validaCoerenzaSegno(BigDecimal importo, TipoPagamento tipo) {
        if (tipo == TipoPagamento.DIAGNOSI_INIZIALE && importo.signum() <= 0) {
            throw new DatiNonValidiException("L'importo della diagnosi iniziale deve essere maggiore di 0,00 EUR.");
        }
        if (tipo == TipoPagamento.SALDO_FINALE && importo.signum() < 0) {
            throw new DatiNonValidiException("Il saldo finale non puo' essere negativo.");
        }
        if (tipo == TipoPagamento.RIMBORSO && importo.signum() >= 0) {
            throw new DatiNonValidiException("L'importo del rimborso deve essere negativo.");
        }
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
