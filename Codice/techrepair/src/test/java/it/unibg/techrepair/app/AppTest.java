package it.unibg.techrepair.app;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.notifica.NotificaClienteObserver;

import java.io.InputStream;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Test di verifica dell'avvio applicazione e della configurazione Log4j2 (AD-05, DA-04, DA-06).
 */
public class AppTest {

    @Test
    public void log4jShouldBeConfiguredAtInfoLevel() {
        Logger appLogger = LogManager.getLogger(App.class);
        Logger notificaLogger = LogManager.getLogger(NotificaClienteObserver.class);
        assertNotNull(appLogger);
        assertNotNull(notificaLogger);
        assertTrue(appLogger.isInfoEnabled());
        assertTrue(notificaLogger.isInfoEnabled());
    }

    @Test
    public void appMainShouldRunWithoutErrors() {
        assertDoesNotThrow(() -> App.main(new String[0]));
    }

    @Test
    public void mainLog4j2ConfigShouldIsolateConsoleToNotificaLoggerWithRelativePath() throws Exception {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("log4j2.xml")) {
            assertNotNull(stream, "log4j2.xml non trovato nelle risorse principali");

            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stream);
            doc.getDocumentElement().normalize();

            // Verifica FileAppender con percorso relativo (RV-02, RQ-06)
            NodeList fileNodes = doc.getElementsByTagName("File");
            assertEquals(1, fileNodes.getLength());
            Element fileAppender = (Element) fileNodes.item(0);
            String fileName = fileAppender.getAttribute("fileName");
            assertFalse(fileName.isBlank(), "fileName del FileAppender vuoto");
            assertFalse(Paths.get(fileName).isAbsolute(), "Il path del file di log deve essere relativo");

            // Verifica logger dedicato alle notifiche (Console + FileLog, additivity=false)
            NodeList loggerNodes = doc.getElementsByTagName("Logger");
            Element notificaLogger = null;
            for (int i = 0; i < loggerNodes.getLength(); i++) {
                Element el = (Element) loggerNodes.item(i);
                if ("it.unibg.techrepair.notifica".equals(el.getAttribute("name"))) {
                    notificaLogger = el;
                    break;
                }
            }
            assertNotNull(notificaLogger, "Logger dedicato it.unibg.techrepair.notifica mancante");
            assertEquals("false", notificaLogger.getAttribute("additivity"));
            Set<String> notificaRefs = collectAppenderRefs(notificaLogger);
            assertTrue(notificaRefs.contains("Console"), "Il logger notifica deve scrivere su Console");
            assertTrue(notificaRefs.contains("FileLog"), "Il logger notifica deve scrivere su FileLog");

            // Verifica Root logger solo su FileLog (niente Console per non sporcare la CLI)
            NodeList rootNodes = doc.getElementsByTagName("Root");
            assertEquals(1, rootNodes.getLength());
            Set<String> rootRefs = collectAppenderRefs((Element) rootNodes.item(0));
            assertTrue(rootRefs.contains("FileLog"), "Il Root logger deve scrivere su FileLog");
            assertFalse(rootRefs.contains("Console"), "Il Root logger non deve scrivere su Console");
        }
    }

    private static Set<String> collectAppenderRefs(Element parent) {
        Set<String> refs = new HashSet<>();
        NodeList children = parent.getElementsByTagName("AppenderRef");
        for (int i = 0; i < children.getLength(); i++) {
            Element ref = (Element) children.item(i);
            refs.add(ref.getAttribute("ref"));
        }
        return refs;
    }
}
