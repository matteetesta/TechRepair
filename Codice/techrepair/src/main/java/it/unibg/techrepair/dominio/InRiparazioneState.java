package it.unibg.techrepair.dominio;

/**
 * Esecuzione della riparazione (Specifica sez. 5, riga 20).
 */
class InRiparazioneState extends StatoSchedaState {

    /**
     * Default constructor
     */
    InRiparazioneState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.IN_RIPARAZIONE;
    }

    /**
     * Sostituzione della scheda madre (transizione 24): l'univocita' del seriale e' verificata dal servizio.
     * @param scheda 
     * @param nuovoSeriale
     */
    @Override
    public void aggiornaSeriale(SchedaRiparazione scheda, String nuovoSeriale) {
        scheda.getDispositivo().aggiornaSeriale(nuovoSeriale);
    }

    /**
     * Chiusura dell'intervento (transizione 25): la notifica RIPARAZIONE_COMPLETATA e' l'azione di ingresso di RIPARATA.
     * @param scheda
     */
    @Override
    public void chiudiRiparazione(SchedaRiparazione scheda) {
        scheda.cambiaStato(new RiparataState());
    }


}