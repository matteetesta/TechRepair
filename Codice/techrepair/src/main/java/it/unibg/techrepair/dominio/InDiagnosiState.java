package it.unibg.techrepair.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Diagnosi e composizione del preventivo in BOZZA (Specifica sez. 5, righe 5-9).
 */
class InDiagnosiState extends StatoSchedaState {

    /**
     * Default constructor
     */
    InDiagnosiState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.IN_DIAGNOSI;
    }

    /**
     * @param scheda 
     * @param diagnosi
     */
    @Override
    public void registraDiagnosi(SchedaRiparazione scheda, String diagnosi) {
        scheda.impostaDiagnosi(diagnosi);
    }

    /**
     * @param scheda 
     * @param costo
     */
    @Override
    public void impostaCostoManodopera(SchedaRiparazione scheda, BigDecimal costo) {
        Validatore.validaCostoManodopera(costo);
        scheda.ottieniPreventivo().impostaCostoManodopera(costo);
    }

    /**
     * Ricambio gia' FUORI_PRODUZIONE a catalogo: la scheda passa a NON_RIPARABILE (transizione 9). Altrimenti la voce e' aggiunta alla bozza: IMPEGNATO (giacenza - 1) se disponibile, DA_ORDINARE se esaurito (transizione 6).
     * @param scheda 
     * @param ricambio
     */
    @Override
    public void aggiungiRicambio(SchedaRiparazione scheda, Ricambio ricambio) {
        Objects.requireNonNull(ricambio, "Il ricambio e' obbligatorio.");
        if (ricambio.isFuoriProduzione()) {
            scheda.cambiaStato(new NonRiparabileState());
            return;
        }
        scheda.ottieniPreventivo().aggiungiVoce(ricambio);
    }

    /**
     * Rimuove la voce dalla bozza, rilasciando (+1) il ricambio solo se IMPEGNATO (transizione 5).
     * @param scheda 
     * @param ricambio
     */
    @Override
    public void rimuoviRicambio(SchedaRiparazione scheda, Ricambio ricambio) {
        Objects.requireNonNull(ricambio, "Il ricambio e' obbligatorio.");
        Preventivo preventivo = scheda.getPreventivo();
        if (preventivo == null) {
            throw new DatiNonValidiException("Il ricambio " + ricambio.getCodiceRicambio() + " non e' presente nel preventivo.");
        }
        preventivo.rimuoviVoce(ricambio);
    }

    /**
     * Guardia: almeno un ricambio DA_ORDINARE nel preventivo (transizione 7).
     * @param scheda
     */
    @Override
    public void richiediVerificaMagazzino(SchedaRiparazione scheda) {
        Preventivo preventivo = scheda.getPreventivo();
        if (preventivo == null || !preventivo.haVociDaOrdinare()) {
            throw new OperazioneNonConsentitaException("La verifica del magazzino richiede almeno un ricambio DA_ORDINARE nel preventivo.");
        }
        scheda.cambiaStato(new InVerificaMagazzinoState());
    }

    /**
     * Guardia preventivo.isInviabile() (transizione 10): se non e' rispettata solleva l'eccezione che ne spiega il motivo e la scheda resta in IN_DIAGNOSI. L'invio vero e proprio e la notifica sono l'azione di ingresso di IN_ATTESA_APPROVAZIONE.
     * @param scheda
     */
    @Override
    public void inviaPreventivo(SchedaRiparazione scheda) {
        preventivoObbligatorio(scheda, "inviaPreventivo").verificaInviabile();
        scheda.cambiaStato(new InAttesaApprovazioneState());
    }

    /**
     * Rinuncia anticipata del cliente (transizione 11): il rilascio degli impegnati e' l'azione di ingresso di ANNULLATA.
     * @param scheda
     */
    @Override
    public void rinuncia(SchedaRiparazione scheda) {
        scheda.cambiaStato(new AnnullataState());
    }


}