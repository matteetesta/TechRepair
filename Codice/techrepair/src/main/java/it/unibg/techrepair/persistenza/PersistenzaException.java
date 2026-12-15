package it.unibg.techrepair.persistenza;

/**
 * Eccezione non controllata per errori di accesso o persistenza sul database SQLite.
 */
public class PersistenzaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Crea una nuova eccezione con messaggio descrittivo e causa.
     *
     * @param message descrizione dell'errore
     * @param cause eccezione originale
     */
    public PersistenzaException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Crea una nuova eccezione con messaggio descrittivo.
     *
     * @param message descrizione dell'errore
     */
    public PersistenzaException(String message) {
        super(message);
    }
}
