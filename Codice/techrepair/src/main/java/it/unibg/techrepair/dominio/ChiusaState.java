package it.unibg.techrepair.dominio;

import java.time.LocalDate;

/**
 * Stato finale: nessun evento ammesso (Specifica sez. 5).
 */
class ChiusaState extends StatoSchedaState {

    /**
     * Default constructor
     */
    ChiusaState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.CHIUSA;
    }

    /**
     * Azione di ingresso: dataChiusura = oggi.
     * @param scheda
     */
    @Override
    void azioneIngresso(SchedaRiparazione scheda) {
        scheda.impostaDataChiusura(LocalDate.now());
    }

}