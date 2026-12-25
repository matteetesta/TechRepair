package it.unibg.techrepair.dominio;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Classe di utilita' (final) con le regole di validazione dell'input (Specifica sez. 7, RF-18). Ogni metodo solleva DatiNonValidiException.
 */
public final class Validatore {

    /**
     * Codice fiscale: esattamente 16 caratteri alfanumerici.
     */
    private static final Pattern CODICE_FISCALE = Pattern.compile("[A-Za-z0-9]{16}");

    /**
     * Telefono: sole cifre, con eventuale '+' iniziale.
     */
    private static final Pattern TELEFONO = Pattern.compile("\\+?[0-9]+");

    /**
     * Email: parte locale, '@' e dominio con almeno un punto (nessuno spazio).
     */
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+");

    /**
     * Numero massimo di cifre decimali ammesse per gli importi (RD-03).
     */
    private static final int DECIMALI_IMPORTI = 2;

    /**
     * Valore assoluto massimo ammesso per un importo monetario (evita overflow in centesimi su long).
     */
    private static final BigDecimal MAX_IMPORTO = new BigDecimal("999999999.99");

    /**
     *
     */
    private Validatore() {
        throw new AssertionError("Validatore e' una classe di utilita' non istanziabile.");
    }

    /**
     * Rifiuta valori nulli, vuoti o composti da soli spazi.
     * @param valore
     * @param campo
     */
    public static void validaObbligatorio(String valore, String campo) {
        if (valore == null || valore.isBlank()) {
            throw new DatiNonValidiException("Il campo '" + campo + "' e' obbligatorio.");
        }
    }

    /**
     * Obbligatorio, esattamente 16 caratteri alfanumerici. L'univocita' e' verificata dal repository.
     * @param codiceFiscale
     */
    public static void validaCodiceFiscale(String codiceFiscale) {
        validaObbligatorio(codiceFiscale, "codiceFiscale");
        if (!CODICE_FISCALE.matcher(codiceFiscale).matches()) {
            throw new DatiNonValidiException("Il codice fiscale deve essere composto da esattamente 16 caratteri alfanumerici.");
        }
    }

    /**
     * Obbligatorio, sole cifre numeriche con eventuale '+' iniziale.
     * @param telefono
     */
    public static void validaTelefono(String telefono) {
        validaObbligatorio(telefono, "telefono");
        if (!TELEFONO.matcher(telefono).matches()) {
            throw new DatiNonValidiException("Il telefono deve contenere solo cifre numeriche (con eventuale '+' iniziale).");
        }
    }

    /**
     * Obbligatoria, con '@' e dominio (es. nome@dominio.it).
     * @param email
     */
    public static void validaEmail(String email) {
        validaObbligatorio(email, "email");
        if (!EMAIL.matcher(email).matches()) {
            throw new DatiNonValidiException("L'email deve essere in un formato valido con '@' e dominio (es. nome@dominio.it).");
        }
    }

    /**
     * Non nullo, maggiore di 0,00 e con al piu' 2 decimali.
     * @param prezzo
     */
    public static void validaPrezzoUnitario(BigDecimal prezzo) {
        if (prezzo == null) {
            throw new DatiNonValidiException("Il prezzo unitario e' obbligatorio.");
        }
        if (prezzo.signum() <= 0) {
            throw new DatiNonValidiException("Il prezzo unitario deve essere maggiore di 0,00 EUR.");
        }
        validaDecimali(prezzo, "prezzo unitario");
        validaLimiteImporto(prezzo, "prezzo unitario");
    }

    /**
     * costo non nullo, >= 0,00 e con al piu' 2 decimali. Il vincolo 'manodopera > 0 se il preventivo non ha ricambi' e' verificato da Preventivo.isInviabile() e Preventivo.invia().
     * @param costo
     */
    public static void validaCostoManodopera(BigDecimal costo) {
        if (costo == null) {
            throw new DatiNonValidiException("Il costo di manodopera e' obbligatorio.");
        }
        if (costo.signum() < 0) {
            throw new DatiNonValidiException("Il costo di manodopera non puo' essere negativo.");
        }
        validaDecimali(costo, "costo di manodopera");
        validaLimiteImporto(costo, "costo di manodopera");
    }

    /**
     * Verifica che un importo monetario rientri nel limite rappresentabile in centesimi.
     * @param importo
     * @param campo
     */
    public static void validaLimiteImporto(BigDecimal importo, String campo) {
        if (importo.abs().compareTo(MAX_IMPORTO) > 0) {
            throw new DatiNonValidiException("Il " + campo + " supera il limite massimo consentito.");
        }
    }

    /**
     * Incremento di giacenza (rifornimento) non nullo e maggiore di zero.
     * @param quantita
     */
    public static void validaIncrementoGiacenza(Integer quantita) {
        if (quantita == null || quantita <= 0) {
            throw new DatiNonValidiException("L'incremento di giacenza deve essere maggiore di zero.");
        }
    }

    /**
     * Giacenza intera >= 0 e reperibilita' coerente (Specifica sez. 1 e 7): con giacenza = 0 non puo' essere DISPONIBILE; con giacenza > 0 e' sempre DISPONIBILE (in particolare non FUORI_PRODUZIONE).
     * @param giacenza
     * @param reperibilita
     */
    public static void validaCoerenzaGiacenza(Integer giacenza, Reperibilita reperibilita) {
        if (giacenza == null || giacenza < 0) {
            throw new DatiNonValidiException("La giacenza deve essere un intero maggiore o uguale a zero.");
        }
        if (reperibilita == null) {
            throw new DatiNonValidiException("La reperibilita' del ricambio e' obbligatoria.");
        }
        if (giacenza == 0 && reperibilita == Reperibilita.DISPONIBILE) {
            throw new DatiNonValidiException("Combinazione incoerente: giacenza 0 con reperibilita' DISPONIBILE.");
        }
        if (giacenza > 0 && reperibilita != Reperibilita.DISPONIBILE) {
            throw new DatiNonValidiException("Combinazione incoerente: giacenza " + giacenza + " con reperibilita' " + reperibilita + " (con giacenza > 0 il ricambio e' DISPONIBILE).");
        }
    }

    /**
     * @param importo
     * @param campo
     */
    private static void validaDecimali(BigDecimal importo, String campo) {
        if (importo.stripTrailingZeros().scale() > DECIMALI_IMPORTI) {
            throw new DatiNonValidiException("Il " + campo + " puo' avere al massimo " + DECIMALI_IMPORTI + " cifre decimali.");
        }
    }

}
