package it.unibg.techrepair.app;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.notifica.NotificaClienteObserver;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Scanner;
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
    public void appMainShouldRunWithoutErrors() throws Exception {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        Path dbFile = Paths.get(App.DEFAULT_DB_PATH);
        Path dbDir = dbFile.getParent();
        boolean dbPreesistente = Files.exists(dbFile);
        boolean dirPreesistente = dbDir != null && Files.exists(dbDir);
        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        String input = String.join(System.lineSeparator(), "1", "0", "2", "0", "0") + System.lineSeparator();
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(outBytes, true, StandardCharsets.UTF_8));
            assertDoesNotThrow(() -> App.main(new String[0]));
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
            if (!dbPreesistente) {
                Files.deleteIfExists(dbFile);
            }
            if (!dirPreesistente && dbDir != null) {
                Files.deleteIfExists(dbDir);
            }
        }
        String testo = outBytes.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Tech Repair - Scelta ruolo"));
        assertTrue(testo.contains("Menu Tecnico Riparatore"));
        assertTrue(testo.contains("Menu Responsabile Magazzino"));
        assertTrue(testo.contains("Chiusura Tech Repair."));
    }

    @Test
    public void creaApplicazioneSoloDbPathShouldWireAllComponents() {
        try (App.ContestoApplicazione contesto = App.creaApplicazione(":memory:")) {
            assertNotNull(contesto.getDatabaseManager());
            assertNotNull(contesto.getClienteService());
            assertNotNull(contesto.getSchedaService());
            assertNotNull(contesto.getPreventivoService());
            assertNotNull(contesto.getMagazzinoService());
            assertNotNull(contesto.getMenuPrincipale());
        }
    }

    @Test
    public void defaultDbPathShouldBeRelative() {
        assertFalse(App.DEFAULT_DB_PATH.isBlank());
        assertFalse(Paths.get(App.DEFAULT_DB_PATH).isAbsolute(), "Il path predefinito del DB deve essere relativo");
    }

    @Test
    public void creaApplicazioneShouldWireAllComponentsAndCloseCleanly() {
        Scanner input = new Scanner("");
        PrintStream output = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);

        try (App.ContestoApplicazione contesto = App.creaApplicazione(":memory:", input, output)) {
            assertNotNull(contesto.getDatabaseManager());
            assertNotNull(contesto.getClienteService());
            assertNotNull(contesto.getSchedaService());
            assertNotNull(contesto.getPreventivoService());
            assertNotNull(contesto.getMagazzinoService());
            assertNotNull(contesto.getMenuPrincipale());
        }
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
