package it.unibg.techrepair.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoScheda;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Test di unita' per l'utility di I/O e formattazione {@link ConsoleIO}.
 */
public class ConsoleIOTest {

    private static ConsoleIO creaIO(String input, ByteArrayOutputStream outBytes) {
        return new ConsoleIO(
                new Scanner(input),
                new PrintStream(outBytes, true, StandardCharsets.UTF_8));
    }

    @Test
    public void leggiRigaDovrebbeTrimmareEGestireEof() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = creaIO("   ciao mondo   " + System.lineSeparator(), out);

        assertEquals("ciao mondo", io.leggiRiga("Prompt: "));
        assertNull(io.leggiRiga("Prompt2: "));
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("Prompt: "));
    }

    @Test
    public void leggiInteroDovrebbeParsareValidareEGestireEof() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = creaIO("42" + System.lineSeparator() + "abc" + System.lineSeparator(), out);

        assertEquals(42, io.leggiIntero("Numero: "));
        assertThrows(DatiNonValidiException.class, () -> io.leggiIntero("Numero: "));
        assertNull(io.leggiIntero("Numero: "));
    }

    @Test
    public void leggiImportoDovrebbeAccettareVirgolaEPuntoERifiutareTestoNonNumerico() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String input = String.join(System.lineSeparator(), "25,50", "10.00", "nonvalido")
                + System.lineSeparator();
        ConsoleIO io = creaIO(input, out);

        assertEquals(new BigDecimal("25.50"), io.leggiImporto("Importo: "));
        assertEquals(new BigDecimal("10.00"), io.leggiImporto("Importo: "));
        assertThrows(DatiNonValidiException.class, () -> io.leggiImporto("Importo: "));
        assertNull(io.leggiImporto("Importo: "));
    }

    @Test
    public void leggiImportoOpzionaleDovrebbeGestireRigaVuotaValoreEdEof() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String input = String.join(System.lineSeparator(), "", "15,25", "err") + System.lineSeparator();
        ConsoleIO io = creaIO(input, out);

        assertNull(io.leggiImportoOpzionale("Opzionale: "));
        assertEquals(new BigDecimal("15.25"), io.leggiImportoOpzionale("Opzionale: "));
        assertThrows(DatiNonValidiException.class, () -> io.leggiImportoOpzionale("Opzionale: "));
        assertNull(io.leggiImportoOpzionale("Opzionale: "));
    }

    @Test
    public void leggiCodiciOpzionaliDovrebbeParsareElencoSeparatoDaVirgolaEVuoto() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String input = String.join(System.lineSeparator(), " R1 , R2 , , R1 ", "") + System.lineSeparator();
        ConsoleIO io = creaIO(input, out);

        assertEquals(Set.of("R1", "R2"), io.leggiCodiciOpzionali("Codici: "));
        assertEquals(Set.of(), io.leggiCodiciOpzionali("Codici: "));
        assertEquals(Set.of(), io.leggiCodiciOpzionali("Codici: "));
    }

    @Test
    public void leggiEnumDovrebbeRisolverePerIndicePerNomeERifiutareValoriNonValidi() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String input = String.join(
                System.lineSeparator(),
                "1",
                "compatibile",
                "0",
                "99",
                "INESISTENTE") + System.lineSeparator();
        ConsoleIO io = creaIO(input, out);

        assertEquals(QualitaRicambio.ORIGINALE,
                io.leggiEnum("Qualita': ", QualitaRicambio.values(), "qualita'"));
        assertEquals(QualitaRicambio.COMPATIBILE,
                io.leggiEnum("Qualita': ", QualitaRicambio.values(), "qualita'"));
        assertThrows(DatiNonValidiException.class,
                () -> io.leggiEnum("Qualita': ", QualitaRicambio.values(), "qualita'"));
        assertThrows(DatiNonValidiException.class,
                () -> io.leggiEnum("Qualita': ", QualitaRicambio.values(), "qualita'"));
        assertThrows(DatiNonValidiException.class,
                () -> io.leggiEnum("Qualita': ", QualitaRicambio.values(), "qualita'"));
        assertNull(io.leggiEnum("Qualita': ", QualitaRicambio.values(), "qualita'"));
    }

    @Test
    public void formattaImportoDovrebbeFormattareConVirgolaEGestireNull() {
        assertEquals("0,00 EUR", ConsoleIO.formattaImporto(null));
        assertEquals("125,50 EUR", ConsoleIO.formattaImporto(new BigDecimal("125.5")));
        assertEquals("-10,00 EUR", ConsoleIO.formattaImporto(new BigDecimal("-10.00")));
    }

    @Test
    public void stampaElencoEDettaglioSchedaERicambioDovrebberoScrivereOutputAtteso() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = creaIO("", out);

        io.stampaElencoSchede(List.of());
        Cliente cliente = new Cliente("Mario", "Rossi", "RSSMRA80A01A794K", "3331234567", "mario@example.it");
        Dispositivo dispositivo = new Dispositivo("SN-100", "Apple", "iPhone 14", cliente);
        SchedaRiparazione scheda = new SchedaRiparazione(dispositivo, "Schermo rotto", LocalDate.of(2026, 4, 10));
        scheda.setIdScheda(7);

        io.stampaElencoSchede(List.of(scheda));
        io.stampaDettaglioScheda(scheda);

        Ricambio ricambio = new Ricambio("DISP-01", "Display OLED", QualitaRicambio.ORIGINALE,
                new BigDecimal("85.00"), 3, Reperibilita.DISPONIBILE);
        io.stampaRicambio(ricambio);

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Nessuna scheda trovata."));
        assertTrue(testo.contains("Scheda #7 | Stato: " + StatoScheda.ACCETTATA));
        assertTrue(testo.contains("=== Scheda #7 ==="));
        assertTrue(testo.contains("Guasto dichiarato: Schermo rotto"));
        assertTrue(testo.contains("DISP-01 | Display OLED | ORIGINALE | 85,00 EUR | Giacenza: 3 | DISPONIBILE"));
    }

    @Test
    public void costruttoreDovrebbeRifiutareArgomentiNulli() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(out, true, StandardCharsets.UTF_8);
        assertThrows(NullPointerException.class, () -> new ConsoleIO(null, ps));
        assertThrows(NullPointerException.class, () -> new ConsoleIO(new Scanner(""), null));
    }
}
