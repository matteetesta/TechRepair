package it.unibg.techrepair.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.app.App;
import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoScheda;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

/**
 * Test della CLI del Responsabile Magazzino con input simulato e database SQLite in memoria.
 */
public class MenuMagazzinoTest {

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
    public void dovrebbeGestireCatalogoRifornimentoInventarioEdErrori() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "2",         // Menu Magazzino
                "9",         // Scelta non valida menu magazzino
                "4",         // Consultazione inventario vuoto
                "3",         // Gestione catalogo
                "9",         // Scelta non valida catalogo
                "1",         // Inserisci nuovo ricambio (enum per numero, virgola)
                "DISP-01",
                "Display OLED",
                "1",         // ORIGINALE
                "75,50",
                "2",
                "1",         // DISPONIBILE
                "1",         // Inserisci secondo ricambio (enum per nome, punto)
                "BATT-01",
                "Batteria 4000mAh",
                "COMPATIBILE",
                "30.00",
                "0",
                "DA_VERIFICARE",
                "1",         // Inserimento duplicato -> Errore catturato
                "DISP-01",
                "Duplicato",
                "1",
                "10.00",
                "1",
                "1",
                "2",         // Rifornisci ricambio esistente
                "DISP-01",
                "3",
                "2",         // Rifornisci ricambio inesistente -> Errore catturato
                "INESISTENTE",
                "1",
                "0",         // Torna al menu magazzino
                "4",         // Consultazione inventario popolato
                "0",         // Torna al menu principale
                "0"          // Esci
        )) {
            ctx.getMenuPrincipale().avvia();

            List<Ricambio> inventario = ctx.getMagazzinoService().consultaInventario();
            assertEquals(2, inventario.size());
            Ricambio display = inventario.stream()
                    .filter(r -> "DISP-01".equals(r.getCodiceRicambio()))
                    .findFirst()
                    .orElseThrow();
            assertEquals(5, display.getGiacenza());
            assertEquals(new BigDecimal("75.50"), display.getPrezzoUnitario());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Scelta non valida. Inserire un numero tra 0 e 5."));
        assertTrue(testo.contains("Inventario vuoto."));
        assertTrue(testo.contains("Scelta non valida. Inserire 1, 2 oppure 0."));
        assertTrue(testo.contains("Ricambio inserito a catalogo:"));
        assertTrue(testo.contains("Rifornimento completato per il ricambio DISP-01 (+3)."));
        assertTrue(testo.contains("Errore:"));
        assertTrue(testo.contains("DISP-01 | Display OLED | ORIGINALE | 75,50 EUR | Giacenza: 5 | DISPONIBILE"));
        assertTrue(testo.contains("BATT-01 | Batteria 4000mAh | COMPATIBILE | 30,00 EUR | Giacenza: 0 | DA_VERIFICARE"));
    }

    @Test
    public void dovrebbeGestireVerificaReperibilitaVuotaAnnullataSceltaNonValidaEOk() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "2",   // Menu Magazzino
                "1",   // Verifica reperibilita' -> nessuna scheda
                "0",
                "0"
        )) {
            ctx.getMenuPrincipale().avvia();
        }
        assertTrue(out.toString(StandardCharsets.UTF_8)
                .contains("Nessuna scheda in attesa di verifica magazzino."));

        ByteArrayOutputStream out2 = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out2,
                "2",   // Menu Magazzino
                "1",   // Verifica -> annulla su ID (0)
                "0",
                "1",   // Verifica -> scelta esito non valida
                "1",
                "9",
                "1",   // Verifica -> annulla su esito (0)
                "1",
                "0",
                "1",   // Verifica -> conferma ORDINABILE
                "1",
                "1",
                "0",
                "0"
        )) {
            preparaSchedaInVerifica(ctx, "BATT-02");
            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione aggiornata = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.IN_DIAGNOSI, aggiornata.getStatoCorrente());
        }

        String testo2 = out2.toString(StandardCharsets.UTF_8);
        assertTrue(testo2.contains("Da ordinare: BATT-02"));
        assertTrue(testo2.contains("Scelta non valida."));
        assertTrue(testo2.contains("Scheda #1: ricambi confermati ORDINABILE."));
    }

    @Test
    public void dovrebbeSegnalareRicambioFuoriProduzioneEGestireOrdini() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "2",       // Menu Magazzino
                "2",       // Gestione ordini -> nessuna scheda in attesa
                "9",       // Scelta non valida ordini
                "1",       // Emetti ordine su scheda inesistente -> Errore
                "999",
                "2",       // Registra ricezione su ordine inesistente -> Errore
                "999",
                "0",       // Torna al menu magazzino
                "1",       // Verifica reperibilita' -> segnala FUORI_PRODUZIONE
                "1",
                "2",
                "IC-OLD",
                "0",
                "0"
        )) {
            preparaSchedaInVerifica(ctx, "IC-OLD");
            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione aggiornata = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.NON_RIPARABILE, aggiornata.getStatoCorrente());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Nessuna scheda in attesa ricambi."));
        assertTrue(testo.contains("Scelta non valida. Inserire 1, 2 oppure 0."));
        assertTrue(testo.contains("Errore:"));
        assertTrue(testo.contains("Scheda #1: ricambio IC-OLD segnalato FUORI_PRODUZIONE."));
    }

    @Test
    public void dovrebbeVisualizzareOrdineAssociatoETerminareSuEof() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "2",   // Menu Magazzino
                "2",   // Gestione ordini
                "1",   // Emetti ordine per scheda #1
                "1",
                "2",   // Registra ricezione ordine #1
                "1"    // EOF subito dopo -> uscita pulita
        )) {
            preparaSchedaInVerifica(ctx, "LCD-09");
            ctx.getMagazzinoService().confermaRicambiOrdinabili(1);
            ctx.getPreventivoService().inviaPreventivo(1);
            ctx.getPreventivoService().approvaPreventivo(1);

            ctx.getMenuPrincipale().avvia();

            SchedaRiparazione aggiornata = ctx.getSchedaService().cercaPerId(1);
            assertEquals(StatoScheda.IN_RIPARAZIONE, aggiornata.getStatoCorrente());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("Nessun ordine ancora emesso."));
        assertTrue(testo.contains("Emesso ordine #1 per la scheda #1"));
        assertTrue(testo.contains("Ordine associato: #1 [IN_CORSO]"));
        assertTrue(testo.contains("Ricezione registrata per l'ordine #1."));
    }

    @Test
    public void dovrebbeRifiutareIdNonInVerificaEConsultareSchedeEGestireOverflow() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (App.ContestoApplicazione ctx = creaContesto(
                out,
                "2",             // Menu Magazzino
                "1",             // Verifica reperibilita' -> ID non presente in verifica (999)
                "999",
                "3",             // Gestione catalogo
                "1",             // Inserimento con importo in notazione scientifica -> Errore
                "BAD-1",
                "Test",
                "1",
                "1e20",
                "2",             // Rifornimento con overflow -> Errore senza corrompere DB
                "BATT-OVF",
                "2147483647",
                "0",
                "5",             // Consultazione schede dal menu magazzino (RF-17)
                "1",
                "1",
                "0",
                "0",
                "0"
        )) {
            preparaSchedaInVerifica(ctx, "BATT-OVF");
            ctx.getMagazzinoService().rifornisciRicambio("BATT-OVF", 2);
            ctx.getMenuPrincipale().avvia();
            assertEquals(2, ctx.getMagazzinoService().consultaInventario().get(0).getGiacenza());
        }

        String testo = out.toString(StandardCharsets.UTF_8);
        assertTrue(testo.contains("non e' tra quelle in attesa di verifica magazzino."));
        assertTrue(testo.contains("Inserire un importo numerico valido"));
        assertTrue(testo.contains("La giacenza risultante supera il limite massimo consentito."));
        assertTrue(testo.contains("=== Scheda #1 ==="));
        assertTrue(testo.contains("Storico stati:"));
    }

    private static void preparaSchedaInVerifica(App.ContestoApplicazione ctx, String codiceRicambio) {
        ctx.getMagazzinoService().inserisciRicambio(
                codiceRicambio,
                "Ricambio Test " + codiceRicambio,
                QualitaRicambio.ORIGINALE,
                new BigDecimal("45.00"),
                0,
                Reperibilita.DA_VERIFICARE);
        Cliente cliente = ctx.getClienteService().registraCliente(
                "Luca", "Bianchi", "BNCLCU85B02F205X", "3391122334", "luca@example.it");
        Dispositivo dispositivo = ctx.getClienteService().registraDispositivo(
                cliente, "SN-MAG-1", "Samsung", "Galaxy S23");
        SchedaRiparazione scheda = ctx.getSchedaService().apriScheda(dispositivo, "Non si accende");
        ctx.getSchedaService().avviaDiagnosi(scheda.getIdScheda());
        ctx.getSchedaService().registraDiagnosi(scheda.getIdScheda(), "Componente guasto");
        ctx.getPreventivoService().impostaCostoManodopera(scheda.getIdScheda(), new BigDecimal("30.00"));
        ctx.getPreventivoService().aggiungiRicambio(scheda.getIdScheda(), codiceRicambio);
        ctx.getPreventivoService().richiediVerificaMagazzino(scheda.getIdScheda());
    }
}
