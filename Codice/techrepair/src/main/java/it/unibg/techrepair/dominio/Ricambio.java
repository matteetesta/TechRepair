package it.unibg.techrepair.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Ricambio a catalogo, identificato da codiceRicambio (equals e hashCode si basano solo sul codice, cosi' due istanze caricate separatamente dal database rappresentano lo stesso ricambio). Invariante (Specifica sez. 1): con giacenza > 0 la reperibilita' e' DISPONIBILE; con giacenza = 0 non e' mai DISPONIBILE.
 */
public class Ricambio {

    /**
     * Default constructor
     */
    public Ricambio() {
    }

    /**
     *
     */
    private String codiceRicambio;

    /**
     *
     */
    private String nome;

    /**
     *
     */
    private QualitaRicambio qualita;

    /**
     *
     */
    private BigDecimal prezzoUnitario;

    /**
     *
     */
    private Integer giacenza;

    /**
     *
     */
    private Reperibilita reperibilita;



    /**
     * Valida i dati con Validatore (RF-18, RF-19): usato sia per l'inserimento a catalogo sia per il caricamento dal database.
     * @param codiceRicambio
     * @param nome
     * @param qualita
     * @param prezzoUnitario
     * @param giacenza
     * @param reperibilita
     */
    public Ricambio(String codiceRicambio, String nome, QualitaRicambio qualita, BigDecimal prezzoUnitario, Integer giacenza, Reperibilita reperibilita) {
        Validatore.validaObbligatorio(codiceRicambio, "codiceRicambio");
        Validatore.validaObbligatorio(nome, "nome");
        if (qualita == null) {
            throw new DatiNonValidiException("La qualita' del ricambio (ORIGINALE o COMPATIBILE) e' obbligatoria.");
        }
        Validatore.validaPrezzoUnitario(prezzoUnitario);
        Validatore.validaCoerenzaGiacenza(giacenza, reperibilita);
        this.codiceRicambio = codiceRicambio.trim();
        this.nome = nome.trim();
        this.qualita = qualita;
        this.prezzoUnitario = prezzoUnitario.setScale(2);
        this.giacenza = giacenza;
        this.reperibilita = reperibilita;
    }

    /**
     * @return true se il ricambio ha giacenza > 0 (e quindi e' impegnabile)
     */
    public Boolean isDisponibile() {
        return giacenza != null && giacenza > 0;
    }

    /**
     * @return
     */
    public Boolean isOrdinabile() {
        return reperibilita == Reperibilita.ORDINABILE;
    }

    /**
     * @return
     */
    public Boolean isFuoriProduzione() {
        return reperibilita == Reperibilita.FUORI_PRODUZIONE;
    }

    /**
     * Precondizione giacenza > 0, altrimenti OperazioneNonConsentitaException. giacenza - 1; a 0 la reperibilita' passa a DA_VERIFICARE.
     */
    public void impegna() {
        if (!isDisponibile()) {
            throw new OperazioneNonConsentitaException("Il ricambio " + codiceRicambio + " non e' disponibile in magazzino (giacenza 0): non puo' essere impegnato.");
        }
        giacenza = giacenza - 1;
        aggiornaReperibilita();
    }

    /**
     * giacenza + 1; la reperibilita' torna DISPONIBILE.
     */
    public void rilascia() {
        giacenza = sommaGiacenza(giacenza, 1);
        aggiornaReperibilita();
    }

    /**
     * Rifornimento manuale (RF-19): quantita > 0; il prezzo unitario resta invariato e la reperibilita' torna DISPONIBILE.
     * @param quantita
     */
    public void rifornisci(Integer quantita) {
        Validatore.validaIncrementoGiacenza(quantita);
        giacenza = sommaGiacenza(giacenza, quantita);
        aggiornaReperibilita();
    }

    private static int sommaGiacenza(int attuale, int incremento) {
        try {
            return Math.addExact(attuale, incremento);
        } catch (ArithmeticException e) {
            throw new DatiNonValidiException("La giacenza risultante supera il limite massimo consentito.");
        }
    }

    /**
     * Esito della verifica del Responsabile Magazzino per un ricambio esaurito. Con giacenza > 0 il ricambio resta DISPONIBILE (invariante giacenza-reperibilita'), quindi la chiamata non ha effetto.
     * Se il ricambio e' gia' FUORI_PRODUZIONE solleva OperazioneNonConsentitaException.
     */
    public void segnaOrdinabile() {
        if (reperibilita == Reperibilita.FUORI_PRODUZIONE) {
            throw new OperazioneNonConsentitaException("Il ricambio " + codiceRicambio + " e' gia' segnalato FUORI_PRODUZIONE e non puo' essere confermato ORDINABILE.");
        }
        if (!isDisponibile()) {
            reperibilita = Reperibilita.ORDINABILE;
        }
    }

    /**
     * Esito della verifica del Responsabile Magazzino. Solleva OperazioneNonConsentitaException se il ricambio ha giacenza > 0 (combinazione incoerente, RF-18).
     */
    public void segnaFuoriProduzione() {
        if (isDisponibile()) {
            throw new OperazioneNonConsentitaException("Il ricambio " + codiceRicambio + " ha giacenza " + giacenza + ": non puo' essere segnato FUORI_PRODUZIONE.");
        }
        reperibilita = Reperibilita.FUORI_PRODUZIONE;
    }

    /**
     * Mantiene l'invariante giacenza-reperibilita': giacenza > 0 implica DISPONIBILE; il passaggio a 0 di un ricambio DISPONIBILE imposta DA_VERIFICARE. Con giacenza 0 gli esiti della verifica (ORDINABILE, FUORI_PRODUZIONE) restano invariati.
     */
    private void aggiornaReperibilita() {
        if (giacenza > 0) {
            reperibilita = Reperibilita.DISPONIBILE;
        } else if (reperibilita == Reperibilita.DISPONIBILE) {
            reperibilita = Reperibilita.DA_VERIFICARE;
        }
    }

    /**
     * @return
     */
    public String getCodiceRicambio() {
        return codiceRicambio;
    }

    /**
     * @return
     */
    public String getNome() {
        return nome;
    }

    /**
     * @return
     */
    public QualitaRicambio getQualita() {
        return qualita;
    }

    /**
     * @return
     */
    public BigDecimal getPrezzoUnitario() {
        return prezzoUnitario;
    }

    /**
     * @return
     */
    public Integer getGiacenza() {
        return giacenza;
    }

    /**
     * @return
     */
    public Reperibilita getReperibilita() {
        return reperibilita;
    }

    /**
     * Due ricambi sono uguali se hanno lo stesso codiceRicambio.
     * @param altro
     * @return
     */
    @Override
    public boolean equals(Object altro) {
        if (this == altro) {
            return true;
        }
        if (!(altro instanceof Ricambio)) {
            return false;
        }
        return Objects.equals(codiceRicambio, ((Ricambio) altro).codiceRicambio);
    }

    /**
     * @return
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(codiceRicambio);
    }

}
