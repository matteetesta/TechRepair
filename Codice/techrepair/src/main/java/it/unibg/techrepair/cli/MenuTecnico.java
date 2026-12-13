package it.unibg.techrepair.cli;

import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.servizi.ClienteService;
import it.unibg.techrepair.servizi.ElementoNonTrovatoException;
import it.unibg.techrepair.servizi.PreventivoService;
import it.unibg.techrepair.servizi.SchedaService;

import java.io.PrintStream;
import java.util.Objects;
import java.util.Scanner;

/**
 * Menu a riga di comando dedicato al Tecnico Riparatore (RI-01, DA-04).
 * Struttura base predisposta per l'integrazione dei flussi di accettazione,
 * diagnosi/preventivo, riparazione/consegna e consultazione.
 */
class MenuTecnico {

    private final Scanner input;
    private final PrintStream output;
    private final ClienteService clienteService;
    private final SchedaService schedaService;
    private final PreventivoService preventivoService;

    MenuTecnico(
            Scanner input,
            PrintStream output,
            ClienteService clienteService,
            SchedaService schedaService,
            PreventivoService preventivoService) {
        this.input = Objects.requireNonNull(input, "Scanner di input obbligatorio");
        this.output = Objects.requireNonNull(output, "Stream di output obbligatorio");
        this.clienteService = Objects.requireNonNull(clienteService, "ClienteService obbligatorio");
        this.schedaService = Objects.requireNonNull(schedaService, "SchedaService obbligatorio");
        this.preventivoService = Objects.requireNonNull(preventivoService, "PreventivoService obbligatorio");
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
                        eseguiAccettazione();
                        break;
                    case "2":
                        eseguiDiagnosiEPreventivo();
                        break;
                    case "3":
                        eseguiRiparazioneEConsegna();
                        break;
                    case "4":
                        eseguiConsultazione();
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
        output.println("--- Menu Tecnico Riparatore ---");
        output.println("1. Accettazione e creazione scheda");
        output.println("2. Diagnosi e gestione preventivo");
        output.println("3. Riparazione e consegna dispositivo");
        output.println("4. Consultazione schede");
        output.println("0. Torna al menu principale");
        output.print("Seleziona un'opzione: ");
    }

    private void eseguiAccettazione() {
        // TODO collegare a clienteService e schedaService al completamento dei servizi (#53)
        Objects.requireNonNull(clienteService);
        Objects.requireNonNull(schedaService);
        output.println("Funzionalita' 'Accettazione e creazione scheda' non ancora implementata.");
    }

    private void eseguiDiagnosiEPreventivo() {
        // TODO collegare a schedaService e preventivoService al completamento dei servizi (#53)
        Objects.requireNonNull(schedaService);
        Objects.requireNonNull(preventivoService);
        output.println("Funzionalita' 'Diagnosi e gestione preventivo' non ancora implementata.");
    }

    private void eseguiRiparazioneEConsegna() {
        // TODO collegare a schedaService al completamento dei servizi (#53)
        Objects.requireNonNull(schedaService);
        output.println("Funzionalita' 'Riparazione e consegna dispositivo' non ancora implementata.");
    }

    private void eseguiConsultazione() {
        // TODO collegare a schedaService al completamento dei servizi (#53)
        Objects.requireNonNull(schedaService);
        output.println("Funzionalita' 'Consultazione schede' non ancora implementata.");
    }
}
