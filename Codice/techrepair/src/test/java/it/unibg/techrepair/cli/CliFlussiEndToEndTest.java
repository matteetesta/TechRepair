package it.unibg.techrepair.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.app.App;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoOrdine;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.TipoPagamento;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

/**
 * Test end-to-end dei flussi principali di Tech Repair eseguiti interamente via CLI
 * (alternando Tecnico Riparatore e Responsabile Magazzino) su database SQLite in memoria.
 */
public class CliFlussiEndToEndTest {

    private static App.ContestoApplicazione creaContesto(ByteArrayOutputStream outBytes, String... righe) {
        String input = String.join(System.lineSeparator(), righe) + System.lineSeparator();
        Scanner scanner = new Scanner(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                StandardCharsets.UTF_8);
        PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
        return App.creaApplicazione(":memory:", scanner, out);
    }

    @Test
    public void flussoCompletoRiparazioneConRicambioDisponibileESaldoFinale() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                // 1. Magazzino inserisce ricambio disponibile in giacenza (2 pezzi, 80,00 EUR)
                "2", "3", "1",
                "DISP-01", "Display OLED", "1", "80,00", "2", "1",
                "0", "0",
                // 2. Tecnico accetta cliente + dispositivo + scheda #1
                "1", "1",
                "RSSMRA80A01A794K", "Mario", "Rossi", "3331234567", "mario@example.it",
                "SN-IPH-001", "Apple", "iPhone 14", "Display incrinato",
                // 3. Diagnosi, manodopera 50,00 EUR, ricambio DISP-01, invio e approvazione
                "2", "1",
                "1",                                    // Avvia diagnosi
                "2", "Display rotto, touch difettoso",  // Registra diagnosi
                "3", "50,00",                           // Manodopera
                "4", "DISP-01",                         // Aggiungi ricambio disponibile
                "7",                                    // Invia preventivo (totale 130,00 EUR)
                "9",                                    // Approva preventivo -> IN_RIPARAZIONE
                "0",
                // 4. Riparazione: aggiorna seriale, chiudi e consegna (saldo 120,00 EUR)
                "3", "1",
                "1", "SN-IPH-001-REV",
                "2",
                "3",
                "0",
                // 5. Consultazione dettaglio scheda #1
                "4", "1", "1",
                "0",
                // 6. Uscita
                "0", "0"
        )) {
            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione scheda = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.CHIUSA, scheda.getStatoCorrente());
            assertNotNull(scheda.getDataChiusura());
            assertEquals("SN-IPH-001-REV", scheda.getDispositivo().getSeriale());
            assertEquals(2, scheda.getPagamenti().size());

            Pagamento saldo = scheda.getPagamenti().get(1);
            assertEquals(TipoPagamento.SALDO_FINALE, saldo.getTipo());
            assertEquals(0, new BigDecimal("120.00").compareTo(saldo.getImporto()));

            List<Ricambio> inventario = ctx.getMagazzinoService().consultaInventario();
            assertEquals(1, inventario.size());
            assertEquals(1, inventario.get(0).getGiacenza());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Totale preventivo: 130,00 EUR"));
        assertTrue(testo.contains("Stato scheda #1: IN_RIPARAZIONE"));
        assertTrue(testo.contains("Consegna completata. Pagamento registrato: SALDO_FINALE di 120,00 EUR."));
        assertTrue(testo.contains("Diagnosi tecnica: Display rotto, touch difettoso"));
        assertTrue(testo.contains("SALDO_FINALE: 120,00 EUR"));
        assertTrue(testo.contains("Chiusura Tech Repair."));
    }

    @Test
    public void flussoCompletoConRicambioEsauritoVerificaOrdineERicezione() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                // 1. Magazzino inserisce ricambio esaurito DA_VERIFICARE (40,00 EUR)
                "2", "3", "1",
                "BATT-01", "Batteria Li-Ion", "COMPATIBILE", "40.00", "0", "DA_VERIFICARE",
                "0", "0",
                // 2. Tecnico accetta scheda #1, avvia diagnosi, aggiunge BATT-01, richiede verifica
                "1", "1",
                "BNCLCU85B02F205X", "Luca", "Bianchi", "3397654321", "luca@example.it",
                "SN-SAM-100", "Samsung", "Galaxy S23", "Batteria scarica subito",
                "2", "1",
                "1",
                "2", "Batteria degradata al 40%",
                "3", "30,00",
                "4", "BATT-01",
                "6",          // Richiedi verifica magazzino -> IN_VERIFICA_MAGAZZINO
                "0", "0",
                // 3. Magazzino conferma ricambio ORDINABILE
                "2", "1", "1", "1",
                "0",
                // 4. Tecnico invia e approva preventivo -> IN_ATTESA_RICAMBI
                "1", "2", "1",
                "7",
                "9",
                "0", "0",
                // 5. Magazzino emette ordine #1 e registra ricezione -> IN_RIPARAZIONE
                "2", "2",
                "1", "1",
                "2", "1",
                "0", "0",
                // 6. Tecnico chiude riparazione, consegna (saldo 60,00 EUR) e consulta dettaglio
                "1", "3", "1",
                "2",
                "3",
                "0",
                "4", "1", "1",
                "0", "0", "0"
        )) {
            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione scheda = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.CHIUSA, scheda.getStatoCorrente());
            assertNotNull(scheda.getOrdineAcquisto());
            assertEquals(StatoOrdine.RICEVUTO, scheda.getOrdineAcquisto().getStatoOrdine());
            assertNotNull(scheda.getOrdineAcquisto().getDataRicezione());

            Pagamento saldo = scheda.getPagamenti().get(1);
            assertEquals(TipoPagamento.SALDO_FINALE, saldo.getTipo());
            assertEquals(0, new BigDecimal("60.00").compareTo(saldo.getImporto()));
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Stato scheda #1: IN_VERIFICA_MAGAZZINO"));
        assertTrue(testo.contains("Scheda #1: ricambi confermati ORDINABILE."));
        assertTrue(testo.contains("Stato scheda #1: IN_ATTESA_RICAMBI"));
        assertTrue(testo.contains("Emesso ordine #1 per la scheda #1"));
        assertTrue(testo.contains("Ricezione registrata per l'ordine #1."));
        assertTrue(testo.contains("Consegna completata. Pagamento registrato: SALDO_FINALE di 60,00 EUR."));
        assertTrue(testo.contains("Ordine #1 [RICEVUTO]"));
    }

    @Test
    public void flussoConRicambioFuoriProduzioneERimborsoCaparra() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                // 1. Magazzino inserisce ricambio esaurito DA_VERIFICARE
                "2", "3", "1",
                "MB-OLD", "Scheda Madre Legacy", "1", "95,00", "0", "2",
                "0", "0",
                // 2. Tecnico accetta, diagnosi, aggiunge MB-OLD, richiede verifica magazzino
                "1", "1",
                "VRDGLI90C41F205Z", "Giulia", "Verdi", "3401239876", "giulia@example.it",
                "SN-OLD-77", "HP", "Pavilion", "Non si avvia",
                "2", "1",
                "1",
                "2", "Cortocircuito scheda madre",
                "3", "40,00",
                "4", "MB-OLD",
                "6",
                "0", "0",
                // 3. Magazzino segnala MB-OLD FUORI_PRODUZIONE -> NON_RIPARABILE
                "2", "1", "1", "2", "MB-OLD",
                "0",
                // 4. Tecnico consegna dispositivo -> RIMBORSO di -10,00 EUR
                "1", "3", "1",
                "3",
                "0", "0", "0"
        )) {
            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione scheda = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.CHIUSA, scheda.getStatoCorrente());
            Pagamento rimborso = scheda.getPagamenti().get(1);
            assertEquals(TipoPagamento.RIMBORSO, rimborso.getTipo());
            assertEquals(0, new BigDecimal("-10.00").compareTo(rimborso.getImporto()));
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Scheda #1: ricambio MB-OLD segnalato FUORI_PRODUZIONE."));
        assertTrue(testo.contains("Consegna completata. Pagamento registrato: RIMBORSO di -10,00 EUR."));
    }

    @Test
    public void flussoConRifiutoPreventivoConsegnaZeroERilascioScorta() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                // 1. Magazzino inserisce ricambio con giacenza 1
                "2", "3", "1",
                "SCH-01", "Schermo LCD", "2", "60,00", "1", "1",
                "0", "0",
                // 2. Tecnico accetta, diagnosi, aggiunge SCH-01, invia, modifica manodopera, rifiuta
                "1", "1",
                "NRIPLA88D15H501W", "Paolo", "Neri", "3475556667", "paolo@example.it",
                "SN-ACR-01", "Acer", "Aspire 5", "Righe sullo schermo",
                "2", "1",
                "1",
                "2", "Pannello danneggiato",
                "3", "25,00",
                "4", "SCH-01",
                "7",              // Invia preventivo (impegna SCH-01 -> giacenza 0)
                "8", "", "", "20,00", // Modifica solo manodopera a 20,00 EUR
                "10",             // Rifiuta preventivo -> ANNULLATA (rilascia SCH-01 -> giacenza 1)
                "0",
                // 3. Consegna a saldo 0,00 EUR
                "3", "1",
                "3",
                "0", "0",
                // 4. Magazzino verifica inventario: giacenza SCH-01 ripristinata a 1
                "2", "4",
                "0", "0"
        )) {
            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione scheda = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.CHIUSA, scheda.getStatoCorrente());
            Pagamento saldo = scheda.getPagamenti().get(1);
            assertEquals(TipoPagamento.SALDO_FINALE, saldo.getTipo());
            assertEquals(0, BigDecimal.ZERO.compareTo(saldo.getImporto()));

            Ricambio ricambio = ctx.getMagazzinoService().consultaInventario().get(0);
            assertEquals(1, ricambio.getGiacenza());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Totale preventivo: 80,00 EUR"));
        assertTrue(testo.contains("Consegna completata. Pagamento registrato: SALDO_FINALE di 0,00 EUR."));
        assertTrue(testo.contains("SCH-01 | Schermo LCD | COMPATIBILE | 60,00 EUR | Giacenza: 1 | DISPONIBILE"));
    }

    @Test
    public void flussoConRinunciaInDiagnosiERiaccettazioneStessoDispositivo() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                // 1. Prima accettazione
                "1", "1",
                "FRNMRC92E10L219K", "Marco", "Ferri", "3209988112", "marco@example.it",
                "SN-ASUS-5", "Asus", "ZenBook", "Ventola rumorosa",
                // 2. Avvia diagnosi e registra rinuncia -> ANNULLATA
                "2", "1",
                "1",
                "11",
                "0",
                // 3. Consegna dispositivo -> CHIUSA con saldo 0,00 EUR
                "3", "1",
                "3",
                "0",
                // 4. Seconda accettazione dello stesso cliente selezionando il dispositivo esistente (1)
                "1",
                "FRNMRC92E10L219K",
                "1",
                "Sostituzione ventola richiesta",
                "0", "0"
        )) {
            ctx.getMenuPrincipale().avvia();

            assertEquals(StatoScheda.CHIUSA, ctx.getSchedaService().cercaPerId(1).getStatoCorrente());
            SchedaRiparazione seconda = ctx.getSchedaService().cercaPerId(2);
            assertEquals(StatoScheda.ACCETTATA, seconda.getStatoCorrente());
            assertEquals("SN-ASUS-5", seconda.getDispositivo().getSeriale());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Stato scheda #1: ANNULLATA"));
        assertTrue(testo.contains("Consegna completata. Pagamento registrato: SALDO_FINALE di 0,00 EUR."));
        assertTrue(testo.contains("Cliente trovato: Marco Ferri"));
        assertTrue(testo.contains("Dispositivi del cliente:"));
        assertTrue(testo.contains("1. Asus ZenBook (Seriale: SN-ASUS-5)"));
    }
}
