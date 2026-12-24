package it.unibg.techrepair.notifica;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.Preventivo;
import it.unibg.techrepair.dominio.SchedaObserver;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.EventoScheda;

import java.math.BigDecimal;
import java.util.Locale;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Registra tramite Log4j (logger dedicato con ConsoleAppender e FileAppender) le notifiche simulate al cliente.
 */
public class NotificaClienteObserver implements SchedaObserver {

    /**
     * Default constructor
     */
    public NotificaClienteObserver() {
    }

    /**
     *
     */
    private static final Logger LOGGER = LogManager.getLogger(NotificaClienteObserver.class);

    /**
     * Notifica simulata (RI-03): il messaggio e' scritto a livello INFO sul logger dedicato it.unibg.techrepair.notifica, che lo mostra in console e lo traccia su file (log4j2.xml).
     * @param scheda
     * @param evento
     */
    @Override
    public void aggiorna(SchedaRiparazione scheda, EventoScheda evento) {
        if (scheda == null || evento == null) {
            LOGGER.warn("Notifica ignorata: scheda o evento mancante.");
            return;
        }
        LOGGER.info(componiMessaggio(scheda, evento));
    }

    /**
     * @param scheda
     * @param evento
     * @return
     */
    private String componiMessaggio(SchedaRiparazione scheda, EventoScheda evento) {
        StringBuilder messaggio = new StringBuilder();
        messaggio.append("Gentile ").append(destinatario(scheda)).append(", ");
        switch (evento) {
            case PREVENTIVO_INVIATO:
                messaggio.append("e' disponibile il preventivo relativo alla ").append(riferimento(scheda))
                        .append(": totale ").append(formattaImporto(totalePreventivo(scheda)))
                        .append(" EUR (i 10,00 EUR di diagnosi gia' versati saranno scontati). ")
                        .append("Puo' approvarlo, chiederne la modifica o rifiutarlo presso l'officina.");
                break;
            case RICAMBIO_FUORI_PRODUZIONE:
                messaggio.append("purtroppo la riparazione relativa alla ").append(riferimento(scheda))
                        .append(" non e' possibile perche' un ricambio necessario e' fuori produzione. ")
                        .append("Al ritiro del dispositivo le saranno rimborsati i 10,00 EUR di diagnosi.");
                break;
            case RIPARAZIONE_COMPLETATA:
                messaggio.append("la riparazione relativa alla ").append(riferimento(scheda))
                        .append(" e' completata: il dispositivo e' pronto per il ritiro.");
                break;
            default:
                messaggio.append("ci sono aggiornamenti sulla ").append(riferimento(scheda)).append(".");
                break;
        }
        return "[" + evento + "] " + messaggio;
    }

    /**
     * @param scheda
     * @return nome e cognome del proprietario del dispositivo, oppure "cliente"
     */
    private static String destinatario(SchedaRiparazione scheda) {
        Dispositivo dispositivo = scheda.getDispositivo();
        Cliente cliente = dispositivo == null ? null : dispositivo.getProprietario();
        if (cliente == null || cliente.getNome() == null || cliente.getCognome() == null) {
            return "cliente";
        }
        return cliente.getNome() + " " + cliente.getCognome();
    }

    /**
     * @param scheda
     * @return descrizione della scheda e del dispositivo, senza articolo (es. "scheda n. 42 (Apple iPhone 13, S/N SN-0001)")
     */
    private static String riferimento(SchedaRiparazione scheda) {
        StringBuilder testo = new StringBuilder("scheda");
        if (scheda.getIdScheda() != null) {
            testo.append(" n. ").append(scheda.getIdScheda());
        }
        Dispositivo dispositivo = scheda.getDispositivo();
        if (dispositivo != null && dispositivo.getMarca() != null && dispositivo.getModello() != null) {
            testo.append(" (").append(dispositivo.getMarca()).append(' ').append(dispositivo.getModello())
                    .append(", S/N ").append(dispositivo.getSeriale() != null ? dispositivo.getSeriale() : "N/D").append(')');
        }
        return testo.toString();
    }

    /**
     * @param scheda
     * @return
     */
    private static BigDecimal totalePreventivo(SchedaRiparazione scheda) {
        Preventivo preventivo = scheda.getPreventivo();
        return preventivo == null ? BigDecimal.ZERO : preventivo.calcolaTotale();
    }

    /**
     * @param importo
     * @return importo con due decimali e virgola decimale (es. 45,00)
     */
    private static String formattaImporto(BigDecimal importo) {
        return String.format(Locale.ITALY, "%.2f", importo);
    }

}
