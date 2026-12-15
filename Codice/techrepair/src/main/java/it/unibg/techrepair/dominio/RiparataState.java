package it.unibg.techrepair.dominio;

import it.unibg.techrepair.saldo.SaldoRiparazioneCompletataStrategy;

/**
 * Riparazione completata, dispositivo pronto per il ritiro (Specifica sez. 5, riga 21).
 */
class RiparataState extends StatoSchedaState {

    /**
     * Default constructor
     */
    RiparataState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.RIPARATA;
    }

    /**
     * Consegna con strategia SaldoRiparazioneCompletataStrategy: registra il pagamento SALDO_FINALE e porta la scheda a CHIUSA.
     * @param scheda 
     * @return
     */
    @Override
    public Pagamento consegna(SchedaRiparazione scheda) {
        return registraSaldoEChiudi(scheda, new SaldoRiparazioneCompletataStrategy(), TipoPagamento.SALDO_FINALE);
    }

    /**
     * Azione di ingresso: notifica RIPARAZIONE_COMPLETATA.
     * @param scheda
     */
    @Override
    void azioneIngresso(SchedaRiparazione scheda) {
        scheda.notificaOsservatori(EventoScheda.RIPARAZIONE_COMPLETATA);
    }


}