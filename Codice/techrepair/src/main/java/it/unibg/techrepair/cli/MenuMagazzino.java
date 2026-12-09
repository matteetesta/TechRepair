package it.unibg.techrepair.cli;

import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.servizi.ElementoNonTrovatoException;
import it.unibg.techrepair.servizi.MagazzinoService;

import java.io.PrintStream;
import java.util.Objects;
import java.util.Scanner;

/**
 * Menu a riga di comando dedicato al Responsabile Magazzino (RI-01, DA-04).
 * Struttura base predisposta per la verifica reperibilita', gli ordini di acquisto
 * e la gestione del catalogo ricambi.
 */
class MenuMagazzino {

    private final Scanner input;
    private final PrintStream output;
    private final MagazzinoService magazzinoService;

    MenuMagazzino(
            Scanner input,
            PrintStream output,
            MagazzinoService magazzinoService) {
        this.input = Objects.requireNonNull(input, "Scanner di input obbligatorio");
        this.output = Objects.requireNonNull(output, "Stream di output obbligatorio");
        this.magazzinoService = Objects.requireNonNull(magazzinoService, "MagazzinoService obbligatorio");
    }

    void avvia() {
        boolean attivo = true;
        while (attivo) {
            stampaMenu();
            if (!input.hasNextLine()) {
                break;
            }
            String scelta = input.nextLine().trim();
            try {
                switch (scelta) {
                    case "1":
                        eseguiVerificaReperibilita();
                        break;
                    case "2":
                        eseguiGestioneOrdini();
                        break;
                    case "3":
                        eseguiGestioneCatalogo();
                        break;
                    case "4":
                        eseguiConsultazioneInventario();
                        break;
                    case "0":
                        attivo = false;
                        break;
                    default:
                        output.println("Scelta non valida. Inserire un numero tra 0 e 4.");
                        break;
                }
            } catch (DatiNonValidiException | OperazioneNonConsentitaException | ElementoNonTrovatoException e) {
                output.println("Errore: " + e.getMessage());
            }
        }
    }

    private void stampaMenu() {
        output.println();
        output.println("--- Menu Responsabile Magazzino ---");
        output.println("1. Verifica reperibilita' ricambi esauriti");
        output.println("2. Gestione ordini di acquisto");
        output.println("3. Gestione catalogo ricambi");
        output.println("4. Consultazione inventario");
        output.println("0. Torna al menu principale");
        output.print("Seleziona un'opzione: ");
    }

    private void eseguiVerificaReperibilita() {
        // TODO collegare a magazzinoService al completamento dei servizi (#53)
        Objects.requireNonNull(magazzinoService);
        output.println("Funzionalita' 'Verifica reperibilita' ricambi esauriti' non ancora implementata.");
    }

    private void eseguiGestioneOrdini() {
        // TODO collegare a magazzinoService al completamento dei servizi (#53)
        Objects.requireNonNull(magazzinoService);
        output.println("Funzionalita' 'Gestione ordini di acquisto' non ancora implementata.");
    }

    private void eseguiGestioneCatalogo() {
        // TODO collegare a magazzinoService al completamento dei servizi (#53)
        Objects.requireNonNull(magazzinoService);
        output.println("Funzionalita' 'Gestione catalogo ricambi' non ancora implementata.");
    }

    private void eseguiConsultazioneInventario() {
        // TODO collegare a magazzinoService al completamento dei servizi (#53)
        Objects.requireNonNull(magazzinoService);
        output.println("Funzionalita' 'Consultazione inventario' non ancora implementata.");
    }
}
