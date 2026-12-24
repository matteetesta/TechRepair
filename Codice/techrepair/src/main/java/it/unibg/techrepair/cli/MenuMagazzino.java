package it.unibg.techrepair.cli;

import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.dominio.OrdineAcquisto;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.servizi.ElementoNonTrovatoException;
import it.unibg.techrepair.servizi.MagazzinoService;
import it.unibg.techrepair.servizi.SchedaService;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Menu a riga di comando dedicato al Responsabile Magazzino (RI-01, DA-04).
 * Collega a {@link MagazzinoService} e {@link SchedaService} la verifica di reperibilita',
 * la gestione degli ordini di acquisto, il catalogo e la consultazione di inventario e schede.
 */
class MenuMagazzino {

    private static final Logger LOGGER = LogManager.getLogger(MenuMagazzino.class);

    private final ConsoleIO io;
    private final MagazzinoService magazzinoService;
    private final SchedaService schedaService;
    private final Map<String, Runnable> azioniPrincipali;

    MenuMagazzino(
            Scanner input,
            PrintStream output,
            MagazzinoService magazzinoService,
            SchedaService schedaService) {
        this.io = new ConsoleIO(input, output);
        this.magazzinoService = Objects.requireNonNull(magazzinoService, "MagazzinoService obbligatorio");
        this.schedaService = Objects.requireNonNull(schedaService, "SchedaService obbligatorio");
        this.azioniPrincipali = creaAzioniPrincipali();
    }

    void avvia() {
        while (true) {
            stampaMenu();
            String scelta = io.leggiRiga("Seleziona un'opzione: ");
            if (scelta == null || "0".equals(scelta)) {
                return;
            }
            eseguiAzione(azioniPrincipali.get(scelta), "Scelta non valida. Inserire un numero tra 0 e 5.");
        }
    }

    private Map<String, Runnable> creaAzioniPrincipali() {
        Map<String, Runnable> azioni = new LinkedHashMap<>();
        azioni.put("1", this::eseguiVerificaReperibilita);
        azioni.put("2", this::eseguiGestioneOrdini);
        azioni.put("3", this::eseguiGestioneCatalogo);
        azioni.put("4", this::eseguiConsultazioneInventario);
        azioni.put("5", this::eseguiConsultazioneSchede);
        return azioni;
    }

    private void stampaMenu() {
        PrintStream out = io.output();
        out.println();
        out.println("--- Menu Responsabile Magazzino ---");
        out.println("1. Verifica reperibilita' ricambi esauriti");
        out.println("2. Gestione ordini di acquisto");
        out.println("3. Gestione catalogo ricambi");
        out.println("4. Consultazione inventario");
        out.println("5. Consultazione schede");
        out.println("0. Torna al menu principale");
    }

    private void eseguiAzione(Runnable azione, String messaggioNonValida) {
        if (azione == null) {
            io.output().println(messaggioNonValida);
            return;
        }
        try {
            azione.run();
        } catch (DatiNonValidiException | OperazioneNonConsentitaException | ElementoNonTrovatoException e) {
            io.output().println("Errore: " + e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.error("Errore imprevisto durante l'esecuzione del comando magazzino", e);
            io.output().println("Errore di sistema: " + e.getMessage());
        }
    }

    private void eseguiVerificaReperibilita() {
        io.output().println();
        io.output().println("-- Verifica reperibilita' ricambi esauriti --");
        List<SchedaRiparazione> inVerifica = magazzinoService.schedeInVerifica();
        if (inVerifica.isEmpty()) {
            io.output().println("Nessuna scheda in attesa di verifica magazzino.");
            return;
        }
        for (SchedaRiparazione scheda : inVerifica) {
            stampaSchedaConRicambiDaOrdinare(scheda);
        }
        Integer idScheda = io.leggiIntero("ID scheda da verificare (0 per annullare): ");
        if (idScheda == null || idScheda == 0) {
            return;
        }
        if (!contieneScheda(inVerifica, idScheda)) {
            io.output().println("Errore: La scheda #" + idScheda + " non e' tra quelle in attesa di verifica magazzino.");
            return;
        }
        applicaEsitoVerifica(idScheda);
    }

    private void applicaEsitoVerifica(Integer idScheda) {
        io.output().println("1. Conferma tutti i ricambi come ORDINABILE");
        io.output().println("2. Segnala un ricambio come FUORI_PRODUZIONE");
        io.output().println("0. Annulla");
        String scelta = io.leggiRiga("Esito verifica: ");
        if ("1".equals(scelta)) {
            magazzinoService.confermaRicambiOrdinabili(idScheda);
            io.output().println("Scheda #" + idScheda + ": ricambi confermati ORDINABILE.");
        } else if ("2".equals(scelta)) {
            String codice = io.leggiRiga("Codice ricambio fuori produzione: ");
            if (codice != null) {
                magazzinoService.segnalaFuoriProduzione(idScheda, codice);
                io.output().println("Scheda #" + idScheda + ": ricambio " + codice + " segnalato FUORI_PRODUZIONE.");
            }
        } else if (scelta != null && !"0".equals(scelta)) {
            io.output().println("Scelta non valida.");
        }
    }

    private static boolean contieneScheda(List<SchedaRiparazione> schede, Integer idScheda) {
        for (SchedaRiparazione scheda : schede) {
            if (idScheda.equals(scheda.getIdScheda())) {
                return true;
            }
        }
        return false;
    }

    private void stampaSchedaConRicambiDaOrdinare(SchedaRiparazione scheda) {
        io.stampaSchedaSintetica(scheda);
        if (scheda.getPreventivo() == null) {
            return;
        }
        Set<Ricambio> daOrdinare = scheda.getPreventivo().getRicambiDaOrdinare();
        for (Ricambio r : daOrdinare) {
            io.output().println("  - Da ordinare: " + r.getCodiceRicambio() + " (" + r.getNome()
                    + ") [" + r.getReperibilita() + "]");
        }
    }

    private void eseguiGestioneOrdini() {
        while (true) {
            io.output().println();
            io.output().println("-- Gestione ordini di acquisto --");
            stampaSchedeInAttesaRicambi();
            io.output().println("1. Emetti ordine di acquisto per una scheda");
            io.output().println("2. Registra ricezione ordine di acquisto");
            io.output().println("0. Torna al menu magazzino");
            String scelta = io.leggiRiga("Seleziona un'operazione: ");
            if (scelta == null || "0".equals(scelta)) {
                return;
            }
            eseguiOperazioneOrdine(scelta);
        }
    }

    private void stampaSchedeInAttesaRicambi() {
        List<SchedaRiparazione> inAttesa = magazzinoService.schedeInAttesaRicambi();
        if (inAttesa.isEmpty()) {
            io.output().println("Nessuna scheda in attesa ricambi.");
            return;
        }
        for (SchedaRiparazione scheda : inAttesa) {
            stampaSchedaConRicambiDaOrdinare(scheda);
            OrdineAcquisto ordine = scheda.getOrdineAcquisto();
            if (ordine != null) {
                io.output().println("  Ordine associato: #" + ordine.getIdOrdine()
                        + " [" + ordine.getStatoOrdine() + "]");
            } else {
                io.output().println("  Nessun ordine ancora emesso.");
            }
        }
    }

    private void eseguiOperazioneOrdine(String scelta) {
        if ("1".equals(scelta)) {
            eseguiAzione(this::emettiOrdine, "");
        } else if ("2".equals(scelta)) {
            eseguiAzione(this::registraRicezioneOrdine, "");
        } else {
            io.output().println("Scelta non valida. Inserire 1, 2 oppure 0.");
        }
    }

    private void emettiOrdine() {
        Integer idScheda = io.leggiIntero("ID scheda per cui emettere l'ordine: ");
        if (idScheda == null) {
            return;
        }
        OrdineAcquisto ordine = magazzinoService.emettiOrdine(idScheda);
        io.output().println("Emesso ordine #" + ordine.getIdOrdine()
                + " per la scheda #" + idScheda + " (data " + ordine.getDataOrdine() + ").");
    }

    private void registraRicezioneOrdine() {
        Integer idOrdine = io.leggiIntero("ID ordine ricevuto: ");
        if (idOrdine == null) {
            return;
        }
        magazzinoService.registraRicezioneOrdine(idOrdine);
        io.output().println("Ricezione registrata per l'ordine #" + idOrdine + ".");
    }

    private void eseguiGestioneCatalogo() {
        while (true) {
            io.output().println();
            io.output().println("-- Gestione catalogo ricambi --");
            io.output().println("1. Inserisci nuovo ricambio");
            io.output().println("2. Rifornisci ricambio esistente");
            io.output().println("0. Torna al menu magazzino");
            String scelta = io.leggiRiga("Seleziona un'operazione: ");
            if (scelta == null || "0".equals(scelta)) {
                return;
            }
            eseguiOperazioneCatalogo(scelta);
        }
    }

    private void eseguiOperazioneCatalogo(String scelta) {
        if ("1".equals(scelta)) {
            eseguiAzione(this::inserisciRicambio, "");
        } else if ("2".equals(scelta)) {
            eseguiAzione(this::rifornisciRicambio, "");
        } else {
            io.output().println("Scelta non valida. Inserire 1, 2 oppure 0.");
        }
    }

    private void inserisciRicambio() {
        String codice = io.leggiRiga("Codice ricambio: ");
        if (codice == null) {
            return;
        }
        String nome = io.leggiRiga("Nome ricambio: ");
        if (nome == null) {
            return;
        }
        io.output().println("Qualita' disponibili:");
        QualitaRicambio qualita = io.leggiEnum("Qualita' (numero o nome): ", QualitaRicambio.values(), "qualita' ricambio");
        if (qualita == null) {
            return;
        }
        BigDecimal prezzo = io.leggiImporto("Prezzo unitario (EUR): ");
        if (prezzo == null) {
            return;
        }
        Integer giacenza = io.leggiIntero("Giacenza iniziale: ");
        if (giacenza == null) {
            return;
        }
        io.output().println("Reperibilita' disponibili:");
        Reperibilita reperibilita = io.leggiEnum("Reperibilita' (numero o nome): ", Reperibilita.values(), "reperibilita'");
        if (reperibilita == null) {
            return;
        }
        Ricambio inserito = magazzinoService.inserisciRicambio(codice, nome, qualita, prezzo, giacenza, reperibilita);
        io.output().println("Ricambio inserito a catalogo:");
        io.stampaRicambio(inserito);
    }

    private void rifornisciRicambio() {
        String codice = io.leggiRiga("Codice ricambio da rifornire: ");
        if (codice == null) {
            return;
        }
        Integer quantita = io.leggiIntero("Quantita' da aggiungere: ");
        if (quantita == null) {
            return;
        }
        magazzinoService.rifornisciRicambio(codice, quantita);
        io.output().println("Rifornimento completato per il ricambio " + codice + " (+" + quantita + ").");
    }

    private void eseguiConsultazioneInventario() {
        io.stampaInventario(magazzinoService.consultaInventario());
    }

    private void eseguiConsultazioneSchede() {
        Map<String, Runnable> azioni = creaAzioniConsultazioneSchede();
        while (true) {
            stampaMenuConsultazioneSchede();
            String scelta = io.leggiRiga("Seleziona un criterio: ");
            if (scelta == null || "0".equals(scelta)) {
                return;
            }
            eseguiAzione(azioni.get(scelta), "Scelta non valida. Inserire un numero tra 0 e 4.");
        }
    }

    private Map<String, Runnable> creaAzioniConsultazioneSchede() {
        Map<String, Runnable> azioni = new LinkedHashMap<>();
        azioni.put("1", () -> io.cercaSchedaPerId(schedaService));
        azioni.put("2", () -> io.cercaSchedePerCodiceFiscale(schedaService));
        azioni.put("3", () -> io.cercaSchedePerSeriale(schedaService));
        azioni.put("4", () -> io.cercaSchedePerStato(schedaService));
        return azioni;
    }

    private void stampaMenuConsultazioneSchede() {
        PrintStream out = io.output();
        out.println();
        out.println("-- Consultazione schede --");
        out.println("1. Cerca per ID scheda");
        out.println("2. Cerca per codice fiscale cliente");
        out.println("3. Cerca per seriale dispositivo");
        out.println("4. Cerca per stato");
        out.println("0. Torna al menu magazzino");
    }
}
