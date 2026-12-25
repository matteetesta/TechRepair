package it.unibg.techrepair.cli;

import it.unibg.techrepair.servizi.ClienteService;
import it.unibg.techrepair.servizi.MagazzinoService;
import it.unibg.techrepair.servizi.PreventivoService;
import it.unibg.techrepair.servizi.SchedaService;

import java.io.PrintStream;
import java.util.Objects;
import java.util.Scanner;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Menu iniziale a riga di comando per la scelta del ruolo operativo (RI-01, DA-04).
 * Consente l'accesso senza autenticazione ai menu del Tecnico Riparatore e del Responsabile Magazzino.
 */
public class MenuPrincipale {

    private static final Logger LOGGER = LogManager.getLogger(MenuPrincipale.class);

    private final Scanner input;
    private final PrintStream output;
    private final MenuTecnico menuTecnico;
    private final MenuMagazzino menuMagazzino;

    /**
     * Crea il menu principale collegato a {@code System.in} e {@code System.out}.
     *
     * @param clienteService servizio clienti e dispositivi
     * @param schedaService servizio schede di riparazione
     * @param preventivoService servizio preventivi
     * @param magazzinoService servizio magazzino e ordini
     */
    public MenuPrincipale(
            ClienteService clienteService,
            SchedaService schedaService,
            PreventivoService preventivoService,
            MagazzinoService magazzinoService) {
        this(
                new Scanner(System.in),
                System.out,
                clienteService,
                schedaService,
                preventivoService,
                magazzinoService);
    }

    /**
     * Crea il menu principale con stream iniettabili per facilitare i test automatici.
     *
     * @param input scanner per la lettura dei comandi
     * @param output stream di stampa dei menu e dei messaggi
     * @param clienteService servizio clienti e dispositivi
     * @param schedaService servizio schede di riparazione
     * @param preventivoService servizio preventivi
     * @param magazzinoService servizio magazzino e ordini
     */
    public MenuPrincipale(
            Scanner input,
            PrintStream output,
            ClienteService clienteService,
            SchedaService schedaService,
            PreventivoService preventivoService,
            MagazzinoService magazzinoService) {
        this.input = Objects.requireNonNull(input, "Scanner di input obbligatorio");
        this.output = Objects.requireNonNull(output, "Stream di output obbligatorio");
        this.menuTecnico = new MenuTecnico(
                this.input,
                this.output,
                clienteService,
                schedaService,
                preventivoService,
                magazzinoService);
        this.menuMagazzino = new MenuMagazzino(
                this.input,
                this.output,
                magazzinoService,
                schedaService);
    }

    /**
     * Avvia il ciclo principale di selezione del ruolo fino all'uscita dell'operatore.
     */
    public void avvia() {
        boolean inEsecuzione = true;
        while (inEsecuzione) {
            stampaMenu();
            if (!input.hasNextLine()) {
                break;
            }
            String scelta = input.nextLine().trim();
            try {
                inEsecuzione = eseguiScelta(scelta);
            } catch (RuntimeException e) {
                LOGGER.error("Errore imprevisto nel menu principale", e);
                output.println("Errore imprevisto: " + e.getMessage());
            }
        }
    }

    private boolean eseguiScelta(String scelta) {
        switch (scelta) {
            case "1":
                menuTecnico.avvia();
                return true;
            case "2":
                menuMagazzino.avvia();
                return true;
            case "0":
                output.println("Chiusura Tech Repair.");
                return false;
            default:
                output.println("Scelta non valida. Inserire 1, 2 oppure 0.");
                return true;
        }
    }

    private void stampaMenu() {
        output.println();
        output.println("=== Tech Repair - Scelta ruolo ===");
        output.println("1. Tecnico Riparatore");
        output.println("2. Responsabile Magazzino");
        output.println("0. Esci");
        output.print("Seleziona un'opzione: ");
    }
}
