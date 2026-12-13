package it.unibg.techrepair.cli;

import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.app.App;
import it.unibg.techrepair.servizi.ClienteService;
import it.unibg.techrepair.servizi.MagazzinoService;
import it.unibg.techrepair.servizi.PreventivoService;
import it.unibg.techrepair.servizi.SchedaService;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

/**
 * Test della navigazione base della CLI (scelta ruolo Tecnico / Magazzino senza password, RI-01).
 */
public class MenuPrincipaleTest {

    @Test
    public void dovrebbeNavigareTraMenuTecnicoMagazzinoEUscita() {
        String inputSimulato = String.join(System.lineSeparator(), "9", "1", "0", "2", "0", "0")
                + System.lineSeparator();
        ByteArrayInputStream in = new ByteArrayInputStream(inputSimulato.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);

        MenuPrincipale menu = App.creaMenuPrincipale(
                new Scanner(in, StandardCharsets.UTF_8),
                out,
                new ClienteService(),
                new SchedaService(),
                new PreventivoService(),
                new MagazzinoService());
        menu.avvia();

        String testo = outBytes.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Scelta non valida"));
        assertTrue(testo.contains("Menu Tecnico Riparatore"));
        assertTrue(testo.contains("Menu Responsabile Magazzino"));
        assertTrue(testo.contains("Chiusura Tech Repair."));
    }
}
