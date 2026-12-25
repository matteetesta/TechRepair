package it.unibg.techrepair.dominio;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.time.LocalDate;

/**
 *
 */
public class OrdineAcquisto {

    /**
     * Default constructor
     */
    public OrdineAcquisto() {
    }

    /**
     *
     */
    private Integer idOrdine;

    /**
     *
     */
    private LocalDate dataOrdine;

    /**
     *
     */
    private LocalDate dataRicezione;

    /**
     *
     */
    private StatoOrdine statoOrdine;

    /**
     *
     */
    private SchedaRiparazione schedaAssociata;

    /**
     *
     */
    private Set<Ricambio> ricambiOrdinati = new LinkedHashSet<>();

    /**
     * Crea l'ordine IN_CORSO per i ricambi DA_ORDINARE della scheda (almeno uno). Il collegamento alla scheda si completa con scheda.registraOrdine(ordine).
     * @param schedaAssociata
     * @param ricambiOrdinati
     * @param dataOrdine
     */
    public OrdineAcquisto(SchedaRiparazione schedaAssociata, Set<Ricambio> ricambiOrdinati, LocalDate dataOrdine) {
        this.schedaAssociata = Objects.requireNonNull(schedaAssociata, "La scheda associata all'ordine e' obbligatoria.");
        this.dataOrdine = Objects.requireNonNull(dataOrdine, "La data dell'ordine e' obbligatoria.");
        if (ricambiOrdinati == null || ricambiOrdinati.isEmpty()) {
            throw new OperazioneNonConsentitaException("Un ordine di acquisto deve contenere almeno un ricambio da ordinare.");
        }
        for (Ricambio ricambio : ricambiOrdinati) {
            if (ricambio == null) {
                throw new DatiNonValidiException("I ricambi dell'ordine non possono contenere valori nulli.");
            }
        }
        this.ricambiOrdinati = new LinkedHashSet<>(ricambiOrdinati);
        this.statoOrdine = StatoOrdine.IN_CORSO;
    }

    /**
     * IN_CORSO -> RICEVUTO.
     * @param dataRicezione
     */
    public void registraRicezione(LocalDate dataRicezione) {
        Objects.requireNonNull(dataRicezione, "La data di ricezione e' obbligatoria.");
        if (isRicevuto()) {
            throw new OperazioneNonConsentitaException("L'ordine di acquisto e' gia' stato ricevuto.");
        }
        if (dataOrdine != null && dataRicezione.isBefore(dataOrdine)) {
            throw new DatiNonValidiException("La data di ricezione non puo' precedere la data dell'ordine.");
        }
        this.statoOrdine = StatoOrdine.RICEVUTO;
        this.dataRicezione = dataRicezione;
    }

    /**
     * @return
     */
    public Boolean isRicevuto() {
        return statoOrdine == StatoOrdine.RICEVUTO;
    }

    /**
     * Collega l'ordine alla scheda durante la ricostruzione dal database (SchedaRiparazione.ricostruisci).
     * @param scheda
     */
    void associaScheda(SchedaRiparazione scheda) {
        this.schedaAssociata = scheda;
    }

    /**
     * Assegna l'identificativo generato dal database (layer persistenza).
     * @param idOrdine
     */
    public void setIdOrdine(Integer idOrdine) {
        this.idOrdine = idOrdine;
    }

    /**
     * @return
     */
    public Integer getIdOrdine() {
        return idOrdine;
    }

    /**
     * @return
     */
    public LocalDate getDataOrdine() {
        return dataOrdine;
    }

    /**
     * @return
     */
    public LocalDate getDataRicezione() {
        return dataRicezione;
    }

    /**
     * @return
     */
    public StatoOrdine getStatoOrdine() {
        return statoOrdine;
    }

    /**
     * @return
     */
    public SchedaRiparazione getSchedaAssociata() {
        return schedaAssociata;
    }

    /**
     * @return vista non modificabile dei ricambi ordinati
     */
    public Set<Ricambio> getRicambiOrdinati() {
        return Collections.unmodifiableSet(ricambiOrdinati);
    }

    /**
     * Factory per il layer persistenza. Non passa dal costruttore di creazione e non modifica scheda o giacenze, salvo il collegamento bidirezionale: se schedaAssociata non e' null, l'ordine diventa anche il suo ordineAcquisto. schedaAssociata puo' essere null se l'ordine viene passato poi a SchedaRiparazione.ricostruisci, che completa il collegamento.
     * @param idOrdine
     * @param schedaAssociata
     * @param ricambiOrdinati
     * @param dataOrdine
     * @param dataRicezione
     * @param statoOrdine
     * @return
     */
    public static OrdineAcquisto ricostruisci(Integer idOrdine, SchedaRiparazione schedaAssociata, Set<Ricambio> ricambiOrdinati, LocalDate dataOrdine, LocalDate dataRicezione, StatoOrdine statoOrdine) {
        OrdineAcquisto ordine = new OrdineAcquisto();
        ordine.idOrdine = idOrdine;
        ordine.dataOrdine = dataOrdine;
        ordine.dataRicezione = dataRicezione;
        ordine.statoOrdine = Objects.requireNonNull(statoOrdine, "Lo stato dell'ordine e' obbligatorio.");
        ordine.ricambiOrdinati = ricambiOrdinati == null ? new LinkedHashSet<>() : new LinkedHashSet<>(ricambiOrdinati);
        if (schedaAssociata != null) {
            ordine.schedaAssociata = schedaAssociata;
            schedaAssociata.impostaOrdine(ordine);
        }
        return ordine;
    }

}
