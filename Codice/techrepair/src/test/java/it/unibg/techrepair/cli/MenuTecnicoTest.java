package it.unibg.techrepair.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.app.App;
import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoScheda;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

/**
 * Test della CLI del Tecnico Riparatore con input simulato e database SQLite in memoria.
 */
public class MenuTecnicoTest {

    private static App.ContestoApplicazione creaContesto(ByteArrayOutputStream outBytes, String... righe) {
        String input = righe.length == 0
                ? ""
                : String.join(System.lineSeparator(), righe) + System.lineSeparator();
        Scanner scanner = new Scanner(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                StandardCharsets.UTF_8);
        PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
        return App.creaApplicazione(":memory:", scanner, out);
    }

    @Test
    public void dovrebbeGestireAccettazioneNuovoClienteClienteEsistenteEdErrori() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "1",                   // Menu Tecnico
                "9",                   // Scelta non valida menu tecnico
                "1",                   // Accettazione: nuovo cliente + nuovo dispositivo
                "RSSMRA80A01A794K",
                "Mario",
                "Rossi",
                "+393331234567",
                "mario.rossi@example.it",
                "SN-001",
                "Apple",
                "iPhone 15",
                "Vetro rotto",
                "1",                   // Accettazione: cliente esistente, scelta dispositivo fuori range -> Errore
                "RSSMRA80A01A794K",
                "5",
                "1",                   // Accettazione: cliente esistente, dispositivo esistente con scheda attiva -> Errore
                "RSSMRA80A01A794K",
                "1",
                "Altro guasto",
                "1",                   // Accettazione: cliente esistente, nuovo dispositivo (0) -> OK
                "RSSMRA80A01A794K",
                "0",
                "SN-002",
                "Apple",
                "iPad Air",
                "Batteria gonfia",
                "0",
                "0"
        )) {
            ctx.getMenuPrincipale().avvia();

            assertEquals(2, ctx.getSchedaService().cercaPerCodiceFiscale("rssmra80a01a794k").size());
            assertEquals("SN-002", ctx.getSchedaService().cercaPerId(2).getDispositivo().getSeriale());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Scelta non valida. Inserire un numero tra 0 e 4."));
        assertTrue(testo.contains("Cliente non registrato."));
        assertTrue(testo.contains("Cliente registrato con id 1."));
        assertTrue(testo.contains("Cliente trovato: Mario Rossi"));
        assertTrue(testo.contains("Errore: Selezione dispositivo non valida."));
        assertTrue(testo.contains("Errore:"));
        assertTrue(testo.contains("SN-002"));
    }

    @Test
    public void dovrebbeCoprireOperazioniDiagnosiPreventivoAggiuntaRimozioneModificaERifiuto() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "1",         // Menu Tecnico
                "2",         // Diagnosi e preventivo: ID non numerico -> Errore
                "abc",
                "2",         // Diagnosi e preventivo: ID inesistente -> Errore
                "999",
                "2",         // Diagnosi e preventivo: scheda #1
                "1",
                "99",        // Scelta non valida sottomenu diagnosi
                "1",         // Avvia diagnosi
                "2",         // Registra diagnosi tecnica
                "Connettore e display da sostituire",
                "3",         // Imposta costo manodopera
                "40,00",
                "4",         // Aggiungi ricambio R1
                "R1",
                "4",         // Aggiungi ricambio R2
                "R2",
                "5",         // Rimuovi ricambio R2
                "R2",
                "7",         // Invia preventivo al cliente
                "8",         // Modifica preventivo inviato: aggiunge R2, rimuove R1, aggiorna manodopera
                "R2",
                "R1",
                "35,50",
                "8",         // Modifica preventivo inviato con campi vuoti (nessuna modifica valida o manodopera invariata)
                "R1",
                "",
                "",
                "10",        // Registra rifiuto preventivo
                "0",         // Torna al menu tecnico
                "0",
                "0"
        )) {
            ctx.getMagazzinoService().inserisciRicambio(
                    "R1", "Display", QualitaRicambio.ORIGINALE,
                    new BigDecimal("60.00"), 2, Reperibilita.DISPONIBILE);
            ctx.getMagazzinoService().inserisciRicambio(
                    "R2", "Connettore USB-C", QualitaRicambio.COMPATIBILE,
                    new BigDecimal("15.00"), 2, Reperibilita.DISPONIBILE);
            Cliente c = ctx.getClienteService().registraCliente(
                    "Giulia", "Verdi", "VRDGLI90C41F205Z", "3401112223", "giulia@example.it");
            Dispositivo d = ctx.getClienteService().registraDispositivo(c, "SN-DIAG-1", "Dell", "XPS 13");
            ctx.getSchedaService().apriScheda(d, "Non carica");

            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione scheda = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.ANNULLATA, scheda.getStatoCorrente());
            assertEquals(new BigDecimal("110.50"), scheda.getPreventivo().calcolaTotale());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Errore: Inserire un numero intero valido."));
        assertTrue(testo.contains("Scelta non valida. Inserire un numero tra 0 e 11."));
        assertTrue(testo.contains("Stato scheda #1: IN_DIAGNOSI"));
        assertTrue(testo.contains("Stato scheda #1: IN_ATTESA_APPROVAZIONE"));
        assertTrue(testo.contains("Totale preventivo: 50,50 EUR"));
        assertTrue(testo.contains("Totale preventivo: 110,50 EUR"));
        assertTrue(testo.contains("Stato scheda #1: ANNULLATA"));
    }

    @Test
    public void dovrebbeCoprireRiparazioneConsegnaRistampaRicevutaEConsultazione() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "1",                  // Menu Tecnico
                "3",                  // Riparazione e consegna su scheda #1
                "1",
                "9",                  // Scelta non valida
                "1",                  // Aggiorna seriale
                "SN-NEW-999",
                "4",                  // Stampa ricevuta di ingresso
                "2",                  // Chiudi riparazione
                "3",                  // Consegna dispositivo
                "2",                  // Tentativo di chiudere scheda gia' chiusa -> Errore catturato
                "0",                  // Torna al menu tecnico
                "4",                  // Consultazione schede
                "9",                  // Scelta non valida consultazione
                "1",                  // Cerca per ID
                "1",
                "2",                  // Cerca per CF (case-insensitive)
                "nripla88d15h501w",
                "2",                  // Cerca per CF senza risultati
                "XXXXXXXXXXXXXXXX",
                "3",                  // Cerca per seriale aggiornato
                "SN-NEW-999",
                "4",                  // Cerca per stato (per numero: 10 = CHIUSA)
                "10",
                "4",                  // Cerca per stato (per nome)
                "ACCETTATA",
                "4",                  // Cerca per stato non valido -> Errore catturato
                "STATO_FALSO",
                "0",                  // Torna al menu tecnico
                "0",
                "0"
        )) {
            Cliente c = ctx.getClienteService().registraCliente(
                    "Paolo", "Neri", "NRIPLA88D15H501W", "3479988776", "paolo@example.it");
            Dispositivo d = ctx.getClienteService().registraDispositivo(c, "SN-OLD-001", "Lenovo", "ThinkPad");
            SchedaRiparazione s = ctx.getSchedaService().apriScheda(d, "Tastiera bloccata");
            ctx.getSchedaService().avviaDiagnosi(s.getIdScheda());
            ctx.getSchedaService().registraDiagnosi(s.getIdScheda(), "Pulizia e riallineamento contatti");
            ctx.getPreventivoService().impostaCostoManodopera(s.getIdScheda(), new BigDecimal("50.00"));
            ctx.getPreventivoService().inviaPreventivo(s.getIdScheda());
            ctx.getPreventivoService().approvaPreventivo(s.getIdScheda());

            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione finale = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.CHIUSA, finale.getStatoCorrente());
            assertEquals("SN-NEW-999", finale.getDispositivo().getSeriale());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Scelta non valida. Inserire un numero tra 0 e 4."));
        assertTrue(testo.contains("Seriale aggiornato a SN-NEW-999."));
        assertTrue(testo.contains("Stato scheda #1: RIPARATA"));
        assertTrue(testo.contains("Consegna completata. Pagamento registrato: SALDO_FINALE di 40,00 EUR."));
        assertTrue(testo.contains("=== Scheda #1 ==="));
        assertTrue(testo.contains("Storico stati:"));
        assertTrue(testo.contains("Data chiusura:"));
        assertTrue(testo.contains("Pagamenti:"));
        assertTrue(testo.contains("Nessuna scheda trovata."));
        assertTrue(testo.contains("Errore: Valore non valido per stato scheda: STATO_FALSO"));
    }

    @Test
    public void dovrebbeConsultareInventarioEAnnullareModificaVuotaOSuEof() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "1",        // Menu Tecnico
                "4",        // Consultazione schede e inventario
                "5",        // Consulta inventario ricambi (RF-17)
                "0",
                "2",        // Diagnosi e preventivo scheda #1
                "1",
                "8",        // Modifica vuota -> annullata senza reinvio
                "",
                "",
                "",
                "8",        // Modifica interrotta da EOF dopo le aggiunte -> NON eseguita
                "R2"
        )) {
            ctx.getMagazzinoService().inserisciRicambio(
                    "R1", "Display", QualitaRicambio.ORIGINALE,
                    new BigDecimal("50.00"), 2, Reperibilita.DISPONIBILE);
            ctx.getMagazzinoService().inserisciRicambio(
                    "R2", "Batteria", QualitaRicambio.COMPATIBILE,
                    new BigDecimal("20.00"), 2, Reperibilita.DISPONIBILE);
            Cliente c = ctx.getClienteService().registraCliente(
                    "Elena", "Blu", "BLULNE91A41F205A", "3490001122", "elena@example.it");
            Dispositivo d = ctx.getClienteService().registraDispositivo(c, "SN-INV-1", "Sony", "Xperia");
            SchedaRiparazione s = ctx.getSchedaService().apriScheda(d, "Audio assente");
            ctx.getSchedaService().avviaDiagnosi(s.getIdScheda());
            ctx.getPreventivoService().aggiungiRicambio(s.getIdScheda(), "R1");
            ctx.getPreventivoService().inviaPreventivo(s.getIdScheda());

            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione finale = ctx.getSchedaService().cercaPerId(1);
            assertEquals(1, finale.getPreventivo().getVociRicambio().size());
            assertEquals(2, ctx.getMagazzinoService().consultaInventario().stream()
                    .filter(r -> "R2".equals(r.getCodiceRicambio()))
                    .findFirst().orElseThrow().getGiacenza());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("-- Inventario ricambi --"));
        assertTrue(testo.contains("R1 | Display | ORIGINALE | 50,00 EUR | Giacenza: 1 | DISPONIBILE"));
        assertTrue(testo.contains("Nessuna modifica specificata. Operazione annullata."));
    }

    @Test
    public void dovrebbeTerminarePulitamenteSuEofDuranteAccettazione() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "1",                 // Menu Tecnico
                "1",                 // Accettazione
                "RSSMRA80A01A794K",  // Nuovo cliente
                "Mario"              // EOF prima di completare i campi
        )) {
            ctx.getMenuPrincipale().avvia();
            assertEquals(0, ctx.getSchedaService().cercaPerStato(StatoScheda.ACCETTATA).size());
        }
    }
}
