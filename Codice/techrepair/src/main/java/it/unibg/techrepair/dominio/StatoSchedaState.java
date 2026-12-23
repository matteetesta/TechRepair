package it.unibg.techrepair.dominio;

import it.unibg.techrepair.saldo.CalcoloSaldoStrategy;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * State: comportamento della SchedaRiparazione nello stato corrente. L'implementazione di default di ogni evento solleva OperazioneNonConsentitaException; gli stati concreti ridefiniscono solo le transizioni ammesse (Specifica sez. 5).
 */
abstract class StatoSchedaState {

    /**
     * Default constructor
     */
    StatoSchedaState() {
    }


    /**
     * @return
     */
    public abstract StatoScheda getStato();

    /**
     * Default: throw nonConsentita(scheda, "avviaDiagnosi"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void avviaDiagnosi(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "avviaDiagnosi");
    }

    /**
     * Default: throw nonConsentita(scheda, "registraDiagnosi"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @param diagnosi
     */
    public void registraDiagnosi(SchedaRiparazione scheda, String diagnosi) {
        throw nonConsentita(scheda, "registraDiagnosi");
    }

    /**
     * Default: throw nonConsentita(scheda, "impostaCostoManodopera"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @param costo
     */
    public void impostaCostoManodopera(SchedaRiparazione scheda, BigDecimal costo) {
        throw nonConsentita(scheda, "impostaCostoManodopera");
    }

    /**
     * Default: throw nonConsentita(scheda, "aggiungiRicambio"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @param ricambio
     */
    public void aggiungiRicambio(SchedaRiparazione scheda, Ricambio ricambio) {
        throw nonConsentita(scheda, "aggiungiRicambio");
    }

    /**
     * Default: throw nonConsentita(scheda, "rimuoviRicambio"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @param ricambio
     */
    public void rimuoviRicambio(SchedaRiparazione scheda, Ricambio ricambio) {
        throw nonConsentita(scheda, "rimuoviRicambio");
    }

    /**
     * Default: throw nonConsentita(scheda, "richiediVerificaMagazzino"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void richiediVerificaMagazzino(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "richiediVerificaMagazzino");
    }

    /**
     * Default: throw nonConsentita(scheda, "confermaRicambiOrdinabili"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void confermaRicambiOrdinabili(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "confermaRicambiOrdinabili");
    }

    /**
     * Default: throw nonConsentita(scheda, "segnalaFuoriProduzione"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @param ricambio
     */
    public void segnalaFuoriProduzione(SchedaRiparazione scheda, Ricambio ricambio) {
        throw nonConsentita(scheda, "segnalaFuoriProduzione");
    }

    /**
     * Default: throw nonConsentita(scheda, "inviaPreventivo"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void inviaPreventivo(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "inviaPreventivo");
    }

    /**
     * Default: throw nonConsentita(scheda, "modificaPreventivo"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @param aggiunte 
     * @param rimozioni 
     * @param costoManodopera
     */
    public void modificaPreventivo(SchedaRiparazione scheda, Set<Ricambio> aggiunte, Set<Ricambio> rimozioni, BigDecimal costoManodopera) {
        throw nonConsentita(scheda, "modificaPreventivo");
    }

    /**
     * Default: throw nonConsentita(scheda, "approvaPreventivo"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void approvaPreventivo(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "approvaPreventivo");
    }

    /**
     * Default: throw nonConsentita(scheda, "rifiutaPreventivo"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void rifiutaPreventivo(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "rifiutaPreventivo");
    }

    /**
     * Default: throw nonConsentita(scheda, "rinuncia"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void rinuncia(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "rinuncia");
    }

    /**
     * Default: throw nonConsentita(scheda, "registraOrdine"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @param ordine
     */
    public void registraOrdine(SchedaRiparazione scheda, OrdineAcquisto ordine) {
        throw nonConsentita(scheda, "registraOrdine");
    }

    /**
     * Default: throw nonConsentita(scheda, "registraRicezioneOrdine"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void registraRicezioneOrdine(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "registraRicezioneOrdine");
    }

    /**
     * Default: throw nonConsentita(scheda, "aggiornaSeriale"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @param nuovoSeriale
     */
    public void aggiornaSeriale(SchedaRiparazione scheda, String nuovoSeriale) {
        throw nonConsentita(scheda, "aggiornaSeriale");
    }

    /**
     * Default: throw nonConsentita(scheda, "chiudiRiparazione"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda
     */
    public void chiudiRiparazione(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "chiudiRiparazione");
    }

    /**
     * Default: throw nonConsentita(scheda, "consegna"); ridefinito solo dagli stati che ammettono l'evento.
     * @param scheda 
     * @return
     */
    public Pagamento consegna(SchedaRiparazione scheda) {
        throw nonConsentita(scheda, "consegna");
    }

    private static final Map<StatoScheda, Supplier<StatoSchedaState>> FACTORY_STATI = creaFactoryStati();

    private static Map<StatoScheda, Supplier<StatoSchedaState>> creaFactoryStati() {
        Map<StatoScheda, Supplier<StatoSchedaState>> mappa = new EnumMap<>(StatoScheda.class);
        mappa.put(StatoScheda.ACCETTATA, AccettataState::new);
        mappa.put(StatoScheda.IN_DIAGNOSI, InDiagnosiState::new);
        mappa.put(StatoScheda.IN_VERIFICA_MAGAZZINO, InVerificaMagazzinoState::new);
        mappa.put(StatoScheda.IN_ATTESA_APPROVAZIONE, InAttesaApprovazioneState::new);
        mappa.put(StatoScheda.IN_ATTESA_RICAMBI, InAttesaRicambiState::new);
        mappa.put(StatoScheda.IN_RIPARAZIONE, InRiparazioneState::new);
        mappa.put(StatoScheda.RIPARATA, RiparataState::new);
        mappa.put(StatoScheda.ANNULLATA, AnnullataState::new);
        mappa.put(StatoScheda.NON_RIPARABILE, NonRiparabileState::new);
        mappa.put(StatoScheda.CHIUSA, ChiusaState::new);
        return mappa;
    }

    /**
     * Ricostruisce l'oggetto stato dal valore persistito statoCorrente.
     *
     * @param stato stato persistito della scheda
     * @return istanza dello stato concreto corrispondente
     */
    public static StatoSchedaState daStato(StatoScheda stato) {
        Objects.requireNonNull(stato, "Lo stato da ricostruire e' obbligatorio.");
        Supplier<StatoSchedaState> factory = FACTORY_STATI.get(stato);
        if (factory == null) {
            throw new IllegalArgumentException("Stato scheda non supportato: " + stato);
        }
        return factory.get();
    }

    /**
     * @param scheda 
     * @param operazione 
     * @return
     */
    protected OperazioneNonConsentitaException nonConsentita(SchedaRiparazione scheda, String operazione) {
        return new OperazioneNonConsentitaException(getStato(), operazione);
    }

    /**
     * Azione di ingresso nello stato (Documento 4, sez. 2.3), eseguita da SchedaRiparazione.cambiaStato dopo l'aggiornamento di stato e statoCorrente e la registrazione del CambioStato. Non e' eseguita dalla ricostruzione dal database. Default: nessuna azione.
     * @param scheda
     */
    void azioneIngresso(SchedaRiparazione scheda) {
        // Nessuna azione di ingresso per default: la ridefiniscono IN_ATTESA_APPROVAZIONE, RIPARATA, ANNULLATA, NON_RIPARABILE e CHIUSA.
    }

    /**
     * Restituisce il preventivo della scheda, sollevando OperazioneNonConsentitaException se assente.
     * @param scheda 
     * @param operazione 
     * @return
     */
    Preventivo preventivoObbligatorio(SchedaRiparazione scheda, String operazione) {
        Preventivo preventivo = scheda.getPreventivo();
        if (preventivo == null) {
            throw new OperazioneNonConsentitaException("Operazione '" + operazione + "' non consentita: la scheda non ha un preventivo.");
        }
        return preventivo;
    }

    /**
     * Effetto comune delle tre transizioni di consegna (Specifica sez. 5, righe 21-23): calcola il saldo con la strategia scelta dallo stato concreto (pattern Strategy), registra il pagamento e porta la scheda a CHIUSA.
     * @param scheda 
     * @param strategia 
     * @param tipo 
     * @return il pagamento registrato
     */
    Pagamento registraSaldoEChiudi(SchedaRiparazione scheda, CalcoloSaldoStrategy strategia, TipoPagamento tipo) {
        Preventivo preventivo = scheda.getPreventivo();
        BigDecimal totale = preventivo == null ? BigDecimal.ZERO.setScale(2) : preventivo.calcolaTotale();
        Pagamento pagamento = scheda.registraPagamento(strategia.calcolaSaldo(totale), tipo);
        scheda.cambiaStato(new ChiusaState());
        return pagamento;
    }

}