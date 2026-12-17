package it.unibg.techrepair.dominio;

import it.unibg.techrepair.saldo.RimborsoNonRiparabileStrategy;

/**
 * Scheda non riparabile per ricambio fuori produzione (Specifica sez. 5, riga 23).
 */
class NonRiparabileState extends StatoSchedaState {

    /**
     * Default constructor
     */
    NonRiparabileState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.NON_RIPARABILE;
    }

    /**
     * Consegna con strategia RimborsoNonRiparabileStrategy: registra il pagamento RIMBORSO e porta la scheda a CHIUSA.
     * @param scheda 
     * @return
     */
    @Override
    public Pagamento consegna(SchedaRiparazione scheda) {
        return registraSaldoEChiudi(scheda, new RimborsoNonRiparabileStrategy(), TipoPagamento.RIMBORSO);
    }

    /**
     * Azione di ingresso: rilascio (+1) dei ricambi IMPEGNATO e notifica RICAMBIO_FUORI_PRODUZIONE.
     * @param scheda
     */
    @Override
    void azioneIngresso(SchedaRiparazione scheda) {
        scheda.rilasciaRicambiImpegnati();
        scheda.notificaOsservatori(EventoScheda.RICAMBIO_FUORI_PRODUZIONE);
    }


}