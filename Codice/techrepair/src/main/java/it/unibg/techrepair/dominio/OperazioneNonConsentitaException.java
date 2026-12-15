package it.unibg.techrepair.dominio;

import java.lang.RuntimeException;


/**
 * Sollevata da StatoSchedaState per le transizioni non ammesse.
 */
public class OperazioneNonConsentitaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Default constructor
     */
    public OperazioneNonConsentitaException() {
    }

    /**
     * @param statoCorrente 
     * @param operazione
     */
    public OperazioneNonConsentitaException(StatoScheda statoCorrente, String operazione) {
        super("Operazione '" + operazione + "' non consentita: la scheda e' nello stato " + statoCorrente + ".");
    }

    /**
     * Per i vincoli di dominio non legati allo stato della scheda (preventivo bloccato, giacenza esaurita, scheda gia' attiva sul dispositivo).
     * @param messaggio
     */
    public OperazioneNonConsentitaException(String messaggio) {
        super(messaggio);
    }

}