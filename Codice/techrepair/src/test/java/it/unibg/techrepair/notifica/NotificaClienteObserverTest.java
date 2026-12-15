package it.unibg.techrepair.notifica;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.EventoScheda;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pattern Observer: notifiche simulate al cliente registrate con il logger Log4j dedicato (RI-03, RV-02, AD-05).
 */
public class NotificaClienteObserverTest {

    private Logger logger;
    private AppenderDiTest appender;
    private NotificaClienteObserver osservatore;

    @BeforeEach
    public void agganciaAppender() {
        LoggerContext contesto = (LoggerContext) LogManager.getContext(false);
        logger = contesto.getLogger(NotificaClienteObserver.class.getName());
        appender = new AppenderDiTest();
        appender.start();
        logger.addAppender(appender);
        osservatore = new NotificaClienteObserver();
    }

    @AfterEach
    public void sganciaAppender() {
        logger.removeAppender(appender);
        appender.stop();
    }

    @Test
    public void ilLoggerAppartieneAlLoggerDedicatoAlleNotifiche() {
        assertTrue(logger.getName().startsWith("it.unibg.techrepair.notifica"));
    }

    @Test
    public void notificaInvioPreventivoConTotaleEDatiDelCliente() {
        SchedaRiparazione scheda = schedaConPreventivoInviato();

        List<String> messaggi = appender.messaggi();
        assertEquals(1, messaggi.size(), "L'invio del preventivo deve produrre una sola notifica");
        String messaggio = messaggi.get(0);
        assertTrue(messaggio.startsWith("[PREVENTIVO_INVIATO]"), messaggio);
        assertTrue(messaggio.contains("Gentile Mario Rossi"), messaggio);
        assertTrue(messaggio.contains("scheda n. 42"), messaggio);
        assertTrue(messaggio.contains("Apple iPhone 13, S/N SN-0001"), messaggio);
        assertTrue(messaggio.contains("totale 45,00 EUR"), messaggio);
        assertEquals(Level.INFO, appender.eventi.get(0).getLevel());
        assertEquals(42, scheda.getIdScheda());
    }

    @Test
    public void notificaRicambioFuoriProduzioneConRimborso() {
        SchedaRiparazione scheda = nuovaScheda();

        osservatore.aggiorna(scheda, EventoScheda.RICAMBIO_FUORI_PRODUZIONE);

        String messaggio = appender.messaggi().get(0);
        assertTrue(messaggio.startsWith("[RICAMBIO_FUORI_PRODUZIONE]"), messaggio);
        assertTrue(messaggio.contains("fuori produzione"), messaggio);
        assertTrue(messaggio.contains("rimborsati i 10,00 EUR"), messaggio);
    }

    @Test
    public void notificaRiparazioneCompletata() {
        SchedaRiparazione scheda = nuovaScheda();

        osservatore.aggiorna(scheda, EventoScheda.RIPARAZIONE_COMPLETATA);

        String messaggio = appender.messaggi().get(0);
        assertTrue(messaggio.startsWith("[RIPARAZIONE_COMPLETATA]"), messaggio);
        assertTrue(messaggio.contains("pronto per il ritiro"), messaggio);
        assertTrue(messaggio.contains("Gentile Mario Rossi"), messaggio);
    }

    @Test
    public void unaSchedaNonAncoraSalvataNonMostraLIdentificativo() {
        SchedaRiparazione scheda = new SchedaRiparazione(dispositivo(), "Schermo rotto", LocalDate.now());

        osservatore.aggiorna(scheda, EventoScheda.RIPARAZIONE_COMPLETATA);

        String messaggio = appender.messaggi().get(0);
        assertTrue(messaggio.contains("la riparazione relativa alla scheda (Apple iPhone 13"), messaggio);
        assertFalse(messaggio.contains("n. null"), messaggio);
    }

    @Test
    public void percorsoCompletoProduceLeTreNotifichePrevisteNellOrdine() {
        SchedaRiparazione riparata = schedaConPreventivoInviato();
        riparata.approvaPreventivo();
        riparata.chiudiRiparazione();
        riparata.consegna();
        SchedaRiparazione nonRiparabile = nuovaScheda();
        nonRiparabile.aggiungiOsservatore(osservatore);
        nonRiparabile.avviaDiagnosi();
        nonRiparabile.aggiungiRicambio(new Ricambio("FP-1", "Scheda madre", QualitaRicambio.ORIGINALE,
                new BigDecimal("90.00"), 0, Reperibilita.FUORI_PRODUZIONE));

        List<String> messaggi = appender.messaggi();
        assertEquals(3, messaggi.size(), messaggi.toString());
        assertTrue(messaggi.get(0).startsWith("[PREVENTIVO_INVIATO]"));
        assertTrue(messaggi.get(1).startsWith("[RIPARAZIONE_COMPLETATA]"));
        assertTrue(messaggi.get(2).startsWith("[RICAMBIO_FUORI_PRODUZIONE]"));
    }

    @Test
    public void schedaOEventoMancantiNonSollevanoEccezioni() {
        assertDoesNotThrow(() -> osservatore.aggiorna(null, EventoScheda.RIPARAZIONE_COMPLETATA));
        assertDoesNotThrow(() -> osservatore.aggiorna(nuovaScheda(), null));
        assertEquals(2, appender.eventi.size());
        assertEquals(Level.WARN, appender.eventi.get(0).getLevel());
    }

    private SchedaRiparazione schedaConPreventivoInviato() {
        SchedaRiparazione scheda = nuovaScheda();
        scheda.aggiungiOsservatore(osservatore);
        scheda.avviaDiagnosi();
        scheda.impostaCostoManodopera(new BigDecimal("15.00"));
        scheda.aggiungiRicambio(new Ricambio("DSP-1", "Display", QualitaRicambio.ORIGINALE, new BigDecimal("30.00"), 2, Reperibilita.DISPONIBILE));
        scheda.inviaPreventivo();
        return scheda;
    }

    private static SchedaRiparazione nuovaScheda() {
        SchedaRiparazione scheda = new SchedaRiparazione(dispositivo(), "Schermo rotto", LocalDate.now());
        scheda.setIdScheda(42);
        return scheda;
    }

    private static Dispositivo dispositivo() {
        Cliente cliente = new Cliente("Mario", "Rossi", "RSSMRA80A01H501U", "+393331234567", "mario.rossi@example.it");
        return new Dispositivo("SN-0001", "Apple", "iPhone 13", cliente);
    }

    /**
     * Appender Log4j in memoria per verificare le notifiche registrate.
     */
    private static final class AppenderDiTest extends AbstractAppender {

        private final List<LogEvent> eventi = new CopyOnWriteArrayList<>();

        private AppenderDiTest() {
            super("AppenderDiTest", null, null, true, Property.EMPTY_ARRAY);
        }

        @Override
        public void append(LogEvent evento) {
            eventi.add(evento.toImmutable());
        }

        private List<String> messaggi() {
            return eventi.stream().map(e -> e.getMessage().getFormattedMessage()).toList();
        }
    }
}
