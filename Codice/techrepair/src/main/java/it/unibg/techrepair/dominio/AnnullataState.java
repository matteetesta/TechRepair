package it.unibg.techrepair.dominio;

import it.unibg.techrepair.saldo.SaldoSchedaAnnullataStrategy;

/**
 * Scheda annullata per rinuncia o rifiuto del preventivo (Specifica sez. 5, riga 22).
 */
class AnnullataState extends StatoSchedaState {

    /**
     * Default constructor
     */
    AnnullataState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.ANNULLATA;
    }

    /**
     * Consegna con strategia SaldoSchedaAnnullataStrategy: registra il pagamento SALDO_FINALE e porta la scheda a CHIUSA.
     * @param scheda 
     * @return
     */
    @Override
    public Pagamento consegna(SchedaRiparazione scheda) {
        return registraSaldoEChiudi(scheda, new SaldoSchedaAnnullataStrategy(), TipoPagamento.SALDO_FINALE);
    }

    /**
     * Azione di ingresso: rilascio (+1) dei ricambi IMPEGNATO (mai dei DA_ORDINARE).
     * @param scheda
     */
    @Override
    void azioneIngresso(SchedaRiparazione scheda) {
        scheda.rilasciaRicambiImpegnati();
    }


}