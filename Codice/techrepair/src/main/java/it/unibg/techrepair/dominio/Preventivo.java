package it.unibg.techrepair.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 *
 */
public class Preventivo {

    /**
     *
     */
    private Integer idPreventivo;

    /**
     *
     */
    private StatoPreventivo statoPreventivo;

    /**
     *
     */
    private LocalDate dataInvio;

    /**
     *
     */
    private BigDecimal costoManodopera;

    /**
     *
     */
    private LocalDate dataDecisione;


    /**
     *
     */
    private List<VoceRicambio> vociRicambio;

    private boolean ricambiRilasciati;

    /**
     * Crea un preventivo in BOZZA, senza voci e con costo di manodopera 0,00.
     */
    public Preventivo() {
        this.statoPreventivo = StatoPreventivo.BOZZA;
        this.costoManodopera = BigDecimal.ZERO.setScale(2);
        this.vociRicambio = new ArrayList<>();
    }

    /**
     * Usato solo da ricostruisci: assegna i valori salvati senza effetti sulle giacenze.
     * @param idPreventivo
     * @param statoPreventivo
     * @param dataInvio
     * @param dataDecisione
     * @param costoManodopera
     * @param vociRicambio
     */
    private Preventivo(Integer idPreventivo, StatoPreventivo statoPreventivo, LocalDate dataInvio, LocalDate dataDecisione, BigDecimal costoManodopera, List<VoceRicambio> vociRicambio) {
        this.idPreventivo = idPreventivo;
        this.statoPreventivo = Objects.requireNonNull(statoPreventivo, "Lo stato del preventivo e' obbligatorio.");
        this.dataInvio = dataInvio;
        this.dataDecisione = dataDecisione;
        Objects.requireNonNull(costoManodopera, "Il costo di manodopera e' obbligatorio.");
        Validatore.validaCostoManodopera(costoManodopera);
        this.costoManodopera = costoManodopera.setScale(2);
        this.vociRicambio = validaECopiaVoci(vociRicambio);
    }

    private static List<VoceRicambio> validaECopiaVoci(List<VoceRicambio> sorgente) {
        List<VoceRicambio> copia = new ArrayList<>();
        if (sorgente == null) {
            return copia;
        }
        Set<Ricambio> visti = new LinkedHashSet<>();
        for (VoceRicambio voce : sorgente) {
            if (voce == null || voce.getRicambio() == null) {
                throw new DatiNonValidiException("Le voci del preventivo non possono contenere valori nulli.");
            }
            if (!visti.add(voce.getRicambio())) {
                throw new DatiNonValidiException("Ricambio duplicato nel preventivo: " + voce.getRicambio().getCodiceRicambio());
            }
            copia.add(voce);
        }
        return copia;
    }

    /**
     * @param costo
     */
    public void impostaCostoManodopera(BigDecimal costo) {
        verificaInBozza();
        Validatore.validaCostoManodopera(costo);
        this.costoManodopera = costo.setScale(2);
    }

    /**
     * IMPEGNATO con giacenza > 0 (ricambio.impegna()), altrimenti DA_ORDINARE; rifiuta duplicati.
     * @param ricambio
     * @return
     */
    public VoceRicambio aggiungiVoce(Ricambio ricambio) {
        verificaInBozza();
        Objects.requireNonNull(ricambio, "Il ricambio e' obbligatorio.");
        if (contiene(ricambio)) {
            throw new DatiNonValidiException("Il ricambio " + ricambio.getCodiceRicambio() + " e' gia' presente nel preventivo.");
        }
        if (ricambio.isFuoriProduzione()) {
            throw new OperazioneNonConsentitaException("Il ricambio " + ricambio.getCodiceRicambio() + " e' FUORI_PRODUZIONE: non puo' essere inserito nel preventivo.");
        }
        VoceRicambio voce;
        if (ricambio.isDisponibile()) {
            ricambio.impegna();
            voce = new VoceRicambio(ricambio, StatoVoce.IMPEGNATO);
        } else {
            voce = new VoceRicambio(ricambio, StatoVoce.DA_ORDINARE);
        }
        vociRicambio.add(voce);
        return voce;
    }

    /**
     * Rilascia (+1) solo le voci IMPEGNATO. Il rilascio e' applicato all'istanza di ricambio passata come argomento (quella che il chiamante persiste); la voce e' individuata per codiceRicambio.
     * @param ricambio
     */
    public void rimuoviVoce(Ricambio ricambio) {
        verificaInBozza();
        Objects.requireNonNull(ricambio, "Il ricambio e' obbligatorio.");
        Iterator<VoceRicambio> iteratore = vociRicambio.iterator();
        while (iteratore.hasNext()) {
            VoceRicambio voce = iteratore.next();
            if (voce.getRicambio().equals(ricambio)) {
                iteratore.remove();
                if (voce.isImpegnato()) {
                    ricambio.rilascia();
                    if (voce.getRicambio() != ricambio) {
                        voce.getRicambio().rilascia();
                    }
                }
                return;
            }
        }
        throw new DatiNonValidiException("Il ricambio " + ricambio.getCodiceRicambio() + " non e' presente nel preventivo.");
    }

    /**
     * Rilascia (+1) in magazzino i ricambi delle voci IMPEGNATO (mai quelli DA_ORDINARE). Le voci restano nel preventivo come storico; l'operazione e' idempotente e blocca ulteriori modifiche al preventivo.
     */
    public void rilasciaRicambiImpegnati() {
        if (ricambiRilasciati) {
            return;
        }
        ricambiRilasciati = true;
        for (VoceRicambio voce : vociRicambio) {
            if (voce.isImpegnato()) {
                voce.getRicambio().rilascia();
            }
        }
    }

    /**
     * Calcolato a ogni chiamata: costoManodopera + somma(voce.getPrezzo()). totaleCalcolato e' derivato: nessun setter.
     * @return
     */
    public BigDecimal calcolaTotale() {
        BigDecimal totale = costoManodopera;
        for (VoceRicambio voce : vociRicambio) {
            totale = totale.add(voce.getPrezzo());
        }
        return totale.setScale(2);
    }

    /**
     * @return
     */
    public Boolean haVociDaOrdinare() {
        for (VoceRicambio voce : vociRicambio) {
            if (!voce.isImpegnato()) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return i ricambi delle voci DA_ORDINARE, nell'ordine di inserimento
     */
    public Set<Ricambio> getRicambiDaOrdinare() {
        Set<Ricambio> daOrdinare = new LinkedHashSet<>();
        for (VoceRicambio voce : vociRicambio) {
            if (!voce.isImpegnato()) {
                daOrdinare.add(voce.getRicambio());
            }
        }
        return daOrdinare;
    }

    /**
     * Porta le voci DA_ORDINARE a IMPEGNATO senza toccare la giacenza.
     */
    public void assegnaRicambiOrdinati() {
        if (statoPreventivo != StatoPreventivo.APPROVATO) {
            throw new OperazioneNonConsentitaException("I ricambi ordinati si assegnano solo a un preventivo APPROVATO (stato attuale: " + statoPreventivo + ").");
        }
        for (VoceRicambio voce : vociRicambio) {
            if (!voce.isImpegnato()) {
                voce.segnaImpegnato();
            }
        }
    }

    /**
     * true se ogni voce e' IMPEGNATO o riferita a un ricambio ORDINABILE e, quando vociRicambio e' vuota, costoManodopera > 0,00.
     * Richiede inoltre che il preventivo sia in BOZZA (solo una bozza puo' essere inviata).
     * @return
     */
    public Boolean isInviabile() {
        return statoPreventivo == StatoPreventivo.BOZZA && isManodoperaValida() && isVociPronte();
    }

    /**
     * BOZZA -> INVIATO. Solleva DatiNonValidiException se vociRicambio e' vuota e costoManodopera <= 0,00.
     * Eventuali voci DA_ORDINARE il cui ricambio e' nel frattempo tornato disponibile (giacenza > 0)
     * vengono impegnate (-1) e promosse a IMPEGNATO prima dell'invio.
     * @param data
     */
    public void invia(LocalDate data) {
        Objects.requireNonNull(data, "La data di invio e' obbligatoria.");
        verificaModificabile();
        verificaInviabile();
        impegnaRicambiTornatiDisponibili();
        this.statoPreventivo = StatoPreventivo.INVIATO;
        this.dataInvio = data;
    }

    private void impegnaRicambiTornatiDisponibili() {
        for (VoceRicambio voce : vociRicambio) {
            if (!voce.isImpegnato() && voce.getRicambio().isDisponibile()) {
                voce.getRicambio().impegna();
                voce.segnaImpegnato();
            }
        }
    }

    /**
     * INVIATO -> BOZZA (modifica su richiesta del cliente). dataInvio conserva la data dell'ultimo invio fino al nuovo invio.
     */
    public void riportaInBozza() {
        verificaModificabile();
        this.statoPreventivo = StatoPreventivo.BOZZA;
    }

    /**
     * INVIATO -> APPROVATO: da qui il preventivo e' bloccato.
     * @param data
     */
    public void approva(LocalDate data) {
        registraDecisione(StatoPreventivo.APPROVATO, data);
    }

    /**
     * INVIATO -> RIFIUTATO.
     * @param data
     */
    public void rifiuta(LocalDate data) {
        registraDecisione(StatoPreventivo.RIFIUTATO, data);
    }

    /**
     * Solleva OperazioneNonConsentitaException se il preventivo e' APPROVATO, RIFIUTATO o gia' rilasciato.
     */
    private void verificaModificabile() {
        if (statoPreventivo == StatoPreventivo.APPROVATO || statoPreventivo == StatoPreventivo.RIFIUTATO) {
            throw new OperazioneNonConsentitaException("Il preventivo e' " + statoPreventivo + ": non e' piu' modificabile.");
        }
        if (ricambiRilasciati) {
            throw new OperazioneNonConsentitaException("Il preventivo ha gia' rilasciato i ricambi impegnati: non e' piu' modificabile.");
        }
    }

    /**
     * Solleva OperazioneNonConsentitaException se il preventivo non e' in stato BOZZA modificabile.
     */
    private void verificaInBozza() {
        verificaModificabile();
        if (statoPreventivo != StatoPreventivo.BOZZA) {
            throw new OperazioneNonConsentitaException("Il preventivo puo' essere modificato solo in stato BOZZA (stato attuale: " + statoPreventivo + ").");
        }
    }

    /**
     * Solleva l'eccezione che spiega perche' il preventivo non e' inviabile: OperazioneNonConsentitaException se non e' in BOZZA o ha ricambi DA_ORDINARE non verificati come ORDINABILE, DatiNonValidiException se non ha ricambi e la manodopera e' 0,00 (RF-18).
     */
    void verificaInviabile() {
        if (statoPreventivo != StatoPreventivo.BOZZA) {
            throw new OperazioneNonConsentitaException("Il preventivo puo' essere inviato solo dallo stato BOZZA (stato attuale: " + statoPreventivo + ").");
        }
        if (!isManodoperaValida()) {
            throw new DatiNonValidiException("Un preventivo senza ricambi deve avere un costo di manodopera maggiore di 0,00 EUR.");
        }
        if (!isVociPronte()) {
            throw new OperazioneNonConsentitaException("Il preventivo contiene ricambi DA_ORDINARE non ancora verificati come ORDINABILE dal Responsabile Magazzino.");
        }
    }

    /**
     * @param ricambio
     * @return true se il preventivo ha gia' una voce per il ricambio (stesso codiceRicambio)
     */
    boolean contiene(Ricambio ricambio) {
        for (VoceRicambio voce : vociRicambio) {
            if (voce.getRicambio().equals(ricambio)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param esito
     * @param data
     */
    private void registraDecisione(StatoPreventivo esito, LocalDate data) {
        Objects.requireNonNull(data, "La data della decisione e' obbligatoria.");
        verificaModificabile();
        if (statoPreventivo != StatoPreventivo.INVIATO) {
            throw new OperazioneNonConsentitaException("La decisione del cliente si registra solo su un preventivo INVIATO (stato attuale: " + statoPreventivo + ").");
        }
        if (dataInvio != null && data.isBefore(dataInvio)) {
            throw new DatiNonValidiException("La data della decisione non puo' precedere la data di invio del preventivo.");
        }
        this.statoPreventivo = esito;
        this.dataDecisione = data;
    }

    /**
     * @return
     */
    private boolean isManodoperaValida() {
        return !vociRicambio.isEmpty() || costoManodopera.signum() > 0;
    }

    /**
     * @return
     */
    private boolean isVociPronte() {
        for (VoceRicambio voce : vociRicambio) {
            if (!voce.isImpegnato()) {
                Ricambio ricambio = voce.getRicambio();
                if (!ricambio.isOrdinabile() && !ricambio.isDisponibile()) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Assegna l'identificativo generato dal database (layer persistenza).
     * @param idPreventivo
     */
    public void setIdPreventivo(Integer idPreventivo) {
        this.idPreventivo = idPreventivo;
    }

    /**
     * @return
     */
    public Integer getIdPreventivo() {
        return idPreventivo;
    }

    /**
     * @return
     */
    public StatoPreventivo getStatoPreventivo() {
        return statoPreventivo;
    }

    /**
     * @return
     */
    public LocalDate getDataInvio() {
        return dataInvio;
    }

    /**
     * @return
     */
    public BigDecimal getCostoManodopera() {
        return costoManodopera;
    }

    /**
     * @return
     */
    public LocalDate getDataDecisione() {
        return dataDecisione;
    }

    /**
     * @return vista non modificabile delle voci, nell'ordine di inserimento
     */
    public List<VoceRicambio> getVociRicambio() {
        return Collections.unmodifiableList(vociRicambio);
    }

    /**
     * Factory per il layer persistenza: non modifica le giacenze dei ricambi.
     * @param idPreventivo
     * @param statoPreventivo
     * @param dataInvio
     * @param dataDecisione
     * @param costoManodopera
     * @param vociRicambio
     * @return
     */
    public static Preventivo ricostruisci(Integer idPreventivo, StatoPreventivo statoPreventivo, LocalDate dataInvio, LocalDate dataDecisione, BigDecimal costoManodopera, List<VoceRicambio> vociRicambio) {
        return new Preventivo(idPreventivo, statoPreventivo, dataInvio, dataDecisione, costoManodopera, vociRicambio);
    }

}
