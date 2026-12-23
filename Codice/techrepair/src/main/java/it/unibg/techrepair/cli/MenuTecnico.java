package it.unibg.techrepair.cli;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.servizi.ClienteService;
import it.unibg.techrepair.servizi.ElementoNonTrovatoException;
import it.unibg.techrepair.servizi.PreventivoService;
import it.unibg.techrepair.servizi.SchedaService;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import java.util.Set;

/**
 * Menu a riga di comando dedicato al Tecnico Riparatore (RI-01, DA-04).
 * Collega ai servizi i flussi di accettazione, diagnosi/preventivo,
 * riparazione/consegna e consultazione delle schede.
 */
class MenuTecnico {

    private final ConsoleIO io;
    private final ClienteService clienteService;
    private final SchedaService schedaService;
    private final PreventivoService preventivoService;
    private final Map<String, Runnable> azioniPrincipali;

    MenuTecnico(
            Scanner input,
            PrintStream output,
            ClienteService clienteService,
            SchedaService schedaService,
            PreventivoService preventivoService) {
        this.io = new ConsoleIO(input, output);
        this.clienteService = Objects.requireNonNull(clienteService, "ClienteService obbligatorio");
        this.schedaService = Objects.requireNonNull(schedaService, "SchedaService obbligatorio");
        this.preventivoService = Objects.requireNonNull(preventivoService, "PreventivoService obbligatorio");
        this.azioniPrincipali = creaAzioniPrincipali();
    }

    void avvia() {
        while (true) {
            stampaMenu();
            String scelta = io.leggiRiga("Seleziona un'opzione: ");
            if (scelta == null || "0".equals(scelta)) {
                return;
            }
            eseguiAzione(azioniPrincipali.get(scelta), "Scelta non valida. Inserire un numero tra 0 e 4.");
        }
    }

    private Map<String, Runnable> creaAzioniPrincipali() {
        Map<String, Runnable> azioni = new LinkedHashMap<>();
        azioni.put("1", this::eseguiAccettazione);
        azioni.put("2", this::eseguiDiagnosiEPreventivo);
        azioni.put("3", this::eseguiRiparazioneEConsegna);
        azioni.put("4", this::eseguiConsultazione);
        return azioni;
    }

    private void stampaMenu() {
        PrintStream out = io.output();
        out.println();
        out.println("--- Menu Tecnico Riparatore ---");
        out.println("1. Accettazione e creazione scheda");
        out.println("2. Diagnosi e gestione preventivo");
        out.println("3. Riparazione e consegna dispositivo");
        out.println("4. Consultazione schede");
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
        }
    }

    private void eseguiAccettazione() {
        io.output().println();
        io.output().println("-- Accettazione e creazione scheda --");
        String cf = io.leggiRiga("Codice fiscale cliente: ");
        if (cf == null) {
            return;
        }
        Cliente cliente = clienteService.cercaPerCodiceFiscale(cf);
        if (cliente == null) {
            cliente = registraNuovoCliente(cf);
            if (cliente == null) {
                return;
            }
        } else {
            io.output().println("Cliente trovato: " + cliente.getNome() + " " + cliente.getCognome());
        }

        Dispositivo dispositivo = selezionaORegistraDispositivo(cliente);
        if (dispositivo == null) {
            return;
        }
        String guasto = io.leggiRiga("Guasto dichiarato: ");
        if (guasto == null) {
            return;
        }
        SchedaRiparazione scheda = schedaService.apriScheda(dispositivo, guasto);
        io.output().println(schedaService.generaRicevutaIngresso(scheda.getIdScheda()));
    }

    private Cliente registraNuovoCliente(String cf) {
        io.output().println("Cliente non registrato. Inserire i dati anagrafici:");
        String nome = io.leggiRiga("Nome: ");
        String cognome = io.leggiRiga("Cognome: ");
        String telefono = io.leggiRiga("Telefono: ");
        String email = io.leggiRiga("Email: ");
        if (nome == null || cognome == null || telefono == null || email == null) {
            return null;
        }
        Cliente cliente = clienteService.registraCliente(nome, cognome, cf, telefono, email);
        io.output().println("Cliente registrato con id " + cliente.getIdCliente() + ".");
        return cliente;
    }

    private Dispositivo selezionaORegistraDispositivo(Cliente cliente) {
        List<Dispositivo> esistenti = new ArrayList<>(cliente.getDispositivi());
        if (esistenti.isEmpty()) {
            return registraNuovoDispositivo(cliente);
        }
        io.output().println("Dispositivi del cliente:");
        for (int i = 0; i < esistenti.size(); i++) {
            Dispositivo d = esistenti.get(i);
            io.output().println("  " + (i + 1) + ". " + d.getMarca() + " " + d.getModello()
                    + " (Seriale: " + d.getSeriale() + ")");
        }
        io.output().println("  0. Registra nuovo dispositivo");
        Integer scelta = io.leggiIntero("Seleziona dispositivo (0 per nuovo): ");
        if (scelta == null) {
            return null;
        }
        if (scelta == 0) {
            return registraNuovoDispositivo(cliente);
        }
        if (scelta < 1 || scelta > esistenti.size()) {
            throw new DatiNonValidiException("Selezione dispositivo non valida.");
        }
        return esistenti.get(scelta - 1);
    }

    private Dispositivo registraNuovoDispositivo(Cliente cliente) {
        String seriale = io.leggiRiga("Seriale dispositivo: ");
        String marca = io.leggiRiga("Marca: ");
        String modello = io.leggiRiga("Modello: ");
        if (seriale == null || marca == null || modello == null) {
            return null;
        }
        return clienteService.registraDispositivo(cliente, seriale, marca, modello);
    }

    private void eseguiDiagnosiEPreventivo() {
        Integer idScheda = io.leggiIntero("ID scheda: ");
        if (idScheda == null) {
            return;
        }
        io.stampaDettaglioScheda(schedaService.cercaPerId(idScheda));
        Map<String, Runnable> azioni = creaAzioniDiagnosiEPreventivo(idScheda);

        while (true) {
            stampaMenuDiagnosiEPreventivo();
            String scelta = io.leggiRiga("Seleziona un'operazione: ");
            if (scelta == null || "0".equals(scelta)) {
                return;
            }
            eseguiAzione(azioni.get(scelta), "Scelta non valida. Inserire un numero tra 0 e 11.");
        }
    }

    private Map<String, Runnable> creaAzioniDiagnosiEPreventivo(Integer idScheda) {
        Map<String, Runnable> azioni = new LinkedHashMap<>();
        azioni.put("1", () -> {
            schedaService.avviaDiagnosi(idScheda);
            stampaStatoAggiornato(idScheda);
        });
        azioni.put("2", () -> registraDiagnosi(idScheda));
        azioni.put("3", () -> impostaManodopera(idScheda));
        azioni.put("4", () -> aggiungiRicambio(idScheda));
        azioni.put("5", () -> rimuoviRicambio(idScheda));
        azioni.put("6", () -> {
            preventivoService.richiediVerificaMagazzino(idScheda);
            stampaStatoAggiornato(idScheda);
        });
        azioni.put("7", () -> {
            preventivoService.inviaPreventivo(idScheda);
            stampaStatoAggiornato(idScheda);
        });
        azioni.put("8", () -> modificaPreventivo(idScheda));
        azioni.put("9", () -> {
            preventivoService.approvaPreventivo(idScheda);
            stampaStatoAggiornato(idScheda);
        });
        azioni.put("10", () -> {
            preventivoService.rifiutaPreventivo(idScheda);
            stampaStatoAggiornato(idScheda);
        });
        azioni.put("11", () -> {
            schedaService.registraRinuncia(idScheda);
            stampaStatoAggiornato(idScheda);
        });
        return azioni;
    }

    private void stampaMenuDiagnosiEPreventivo() {
        PrintStream out = io.output();
        out.println();
        out.println("-- Diagnosi e gestione preventivo --");
        out.println("1. Avvia diagnosi");
        out.println("2. Registra diagnosi tecnica");
        out.println("3. Imposta costo manodopera");
        out.println("4. Aggiungi ricambio al preventivo");
        out.println("5. Rimuovi ricambio dal preventivo");
        out.println("6. Richiedi verifica magazzino");
        out.println("7. Invia preventivo al cliente");
        out.println("8. Modifica preventivo inviato");
        out.println("9. Registra approvazione preventivo");
        out.println("10. Registra rifiuto preventivo");
        out.println("11. Registra rinuncia cliente");
        out.println("0. Torna al menu tecnico");
    }

    private void registraDiagnosi(Integer idScheda) {
        String diagnosi = io.leggiRiga("Diagnosi tecnica: ");
        if (diagnosi == null) {
            return;
        }
        schedaService.registraDiagnosi(idScheda, diagnosi);
        stampaStatoAggiornato(idScheda);
    }

    private void impostaManodopera(Integer idScheda) {
        BigDecimal costo = io.leggiImporto("Costo manodopera (EUR): ");
        if (costo == null) {
            return;
        }
        preventivoService.impostaCostoManodopera(idScheda, costo);
        stampaStatoAggiornato(idScheda);
    }

    private void aggiungiRicambio(Integer idScheda) {
        String codice = io.leggiRiga("Codice ricambio da aggiungere: ");
        if (codice == null) {
            return;
        }
        preventivoService.aggiungiRicambio(idScheda, codice);
        stampaStatoAggiornato(idScheda);
    }

    private void rimuoviRicambio(Integer idScheda) {
        String codice = io.leggiRiga("Codice ricambio da rimuovere: ");
        if (codice == null) {
            return;
        }
        preventivoService.rimuoviRicambio(idScheda, codice);
        stampaStatoAggiornato(idScheda);
    }

    private void modificaPreventivo(Integer idScheda) {
        Set<String> aggiunte = io.leggiCodiciOpzionali("Codici ricambi da aggiungere (separati da virgola, vuoto = nessuno): ");
        Set<String> rimozioni = io.leggiCodiciOpzionali("Codici ricambi da rimuovere (separati da virgola, vuoto = nessuno): ");
        BigDecimal costo = io.leggiImportoOpzionale("Nuovo costo manodopera (vuoto = invariato): ");
        preventivoService.modificaPreventivo(idScheda, aggiunte, rimozioni, costo);
        stampaStatoAggiornato(idScheda);
    }

    private void stampaStatoAggiornato(Integer idScheda) {
        SchedaRiparazione aggiornata = schedaService.cercaPerId(idScheda);
        io.output().println("Operazione completata. Stato scheda #" + idScheda + ": " + aggiornata.getStatoCorrente());
        if (aggiornata.getPreventivo() != null) {
            io.output().println("Totale preventivo: " + ConsoleIO.formattaImporto(aggiornata.getPreventivo().calcolaTotale()));
        }
    }

    private void eseguiRiparazioneEConsegna() {
        Integer idScheda = io.leggiIntero("ID scheda: ");
        if (idScheda == null) {
            return;
        }
        io.stampaDettaglioScheda(schedaService.cercaPerId(idScheda));
        Map<String, Runnable> azioni = creaAzioniRiparazioneEConsegna(idScheda);

        while (true) {
            stampaMenuRiparazioneEConsegna();
            String scelta = io.leggiRiga("Seleziona un'operazione: ");
            if (scelta == null || "0".equals(scelta)) {
                return;
            }
            eseguiAzione(azioni.get(scelta), "Scelta non valida. Inserire un numero tra 0 e 4.");
        }
    }

    private Map<String, Runnable> creaAzioniRiparazioneEConsegna(Integer idScheda) {
        Map<String, Runnable> azioni = new LinkedHashMap<>();
        azioni.put("1", () -> aggiornaSeriale(idScheda));
        azioni.put("2", () -> {
            schedaService.chiudiRiparazione(idScheda);
            stampaStatoAggiornato(idScheda);
        });
        azioni.put("3", () -> consegnaDispositivo(idScheda));
        azioni.put("4", () -> io.output().println(schedaService.generaRicevutaIngresso(idScheda)));
        return azioni;
    }

    private void stampaMenuRiparazioneEConsegna() {
        PrintStream out = io.output();
        out.println();
        out.println("-- Riparazione e consegna dispositivo --");
        out.println("1. Aggiorna seriale dispositivo");
        out.println("2. Chiudi riparazione");
        out.println("3. Consegna dispositivo e calcola saldo/rimborso");
        out.println("4. Stampa ricevuta di ingresso");
        out.println("0. Torna al menu tecnico");
    }

    private void aggiornaSeriale(Integer idScheda) {
        String nuovoSeriale = io.leggiRiga("Nuovo seriale dispositivo: ");
        if (nuovoSeriale == null) {
            return;
        }
        schedaService.aggiornaSeriale(idScheda, nuovoSeriale);
        io.output().println("Seriale aggiornato a " + nuovoSeriale + ".");
    }

    private void consegnaDispositivo(Integer idScheda) {
        Pagamento pagamento = schedaService.consegnaDispositivo(idScheda);
        io.output().println("Consegna completata. Pagamento registrato: "
                + pagamento.getTipo() + " di " + ConsoleIO.formattaImporto(pagamento.getImporto()) + ".");
    }

    private void eseguiConsultazione() {
        Map<String, Runnable> azioni = creaAzioniConsultazione();
        while (true) {
            stampaMenuConsultazione();
            String scelta = io.leggiRiga("Seleziona un criterio: ");
            if (scelta == null || "0".equals(scelta)) {
                return;
            }
            eseguiAzione(azioni.get(scelta), "Scelta non valida. Inserire un numero tra 0 e 4.");
        }
    }

    private Map<String, Runnable> creaAzioniConsultazione() {
        Map<String, Runnable> azioni = new LinkedHashMap<>();
        azioni.put("1", this::cercaPerId);
        azioni.put("2", this::cercaPerCodiceFiscale);
        azioni.put("3", this::cercaPerSeriale);
        azioni.put("4", this::cercaPerStato);
        return azioni;
    }

    private void stampaMenuConsultazione() {
        PrintStream out = io.output();
        out.println();
        out.println("-- Consultazione schede --");
        out.println("1. Cerca per ID scheda");
        out.println("2. Cerca per codice fiscale cliente");
        out.println("3. Cerca per seriale dispositivo");
        out.println("4. Cerca per stato");
        out.println("0. Torna al menu tecnico");
    }

    private void cercaPerId() {
        Integer idScheda = io.leggiIntero("ID scheda: ");
        if (idScheda == null) {
            return;
        }
        io.stampaDettaglioScheda(schedaService.cercaPerId(idScheda));
    }

    private void cercaPerCodiceFiscale() {
        String cf = io.leggiRiga("Codice fiscale cliente: ");
        if (cf == null) {
            return;
        }
        io.stampaElencoSchede(schedaService.cercaPerCodiceFiscale(cf));
    }

    private void cercaPerSeriale() {
        String seriale = io.leggiRiga("Seriale dispositivo: ");
        if (seriale == null) {
            return;
        }
        io.stampaElencoSchede(schedaService.cercaPerSeriale(seriale));
    }

    private void cercaPerStato() {
        io.output().println("Stati disponibili:");
        StatoScheda stato = io.leggiEnum("Stato (numero o nome): ", StatoScheda.values(), "stato scheda");
        if (stato == null) {
            return;
        }
        io.stampaElencoSchede(schedaService.cercaPerStato(stato));
    }
}
