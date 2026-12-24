package it.unibg.techrepair.cli;

import it.unibg.techrepair.dominio.CambioStato;
import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.OrdineAcquisto;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.Preventivo;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.VoceRicambio;
import it.unibg.techrepair.servizi.SchedaService;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Utility di lettura input e formattazione output condivisa dai menu CLI (RI-01).
 */
final class ConsoleIO {

    private static final Pattern IMPORTO_PATTERN = Pattern.compile("^[+-]?\\d+(?:[.,]\\d+)?$");

    private final Scanner input;
    private final PrintStream output;

    ConsoleIO(Scanner input, PrintStream output) {
        this.input = Objects.requireNonNull(input, "Scanner di input obbligatorio");
        this.output = Objects.requireNonNull(output, "Stream di output obbligatorio");
    }

    PrintStream output() {
        return output;
    }

    /**
     * Stampa il prompt e legge una riga trimmata, oppure {@code null} se lo stream e' terminato.
     */
    String leggiRiga(String prompt) {
        output.print(prompt);
        if (!input.hasNextLine()) {
            return null;
        }
        return input.nextLine().trim();
    }

    /**
     * Legge un intero obbligatorio, sollevando {@link DatiNonValidiException} se non numerico.
     */
    Integer leggiIntero(String prompt) {
        String testo = leggiRiga(prompt);
        if (testo == null) {
            return null;
        }
        try {
            return Integer.valueOf(testo);
        } catch (NumberFormatException e) {
            throw new DatiNonValidiException("Inserire un numero intero valido.");
        }
    }

    /**
     * Legge un importo monetario obbligatorio (accetta '.' o ',' come separatore decimale).
     */
    BigDecimal leggiImporto(String prompt) {
        String testo = leggiRiga(prompt);
        if (testo == null) {
            return null;
        }
        return parseImporto(testo);
    }

    /**
     * Legge un importo monetario opzionale: riga vuota restituisce {@code null}.
     */
    BigDecimal leggiImportoOpzionale(String prompt) {
        String testo = leggiRiga(prompt);
        return parseImportoOpzionale(testo);
    }

    static BigDecimal parseImportoOpzionale(String testo) {
        if (testo == null || testo.isEmpty()) {
            return null;
        }
        return parseImporto(testo);
    }

    /**
     * Legge un elenco di codici ricambio separati da virgola (riga vuota = insieme vuoto).
     */
    Set<String> leggiCodiciOpzionali(String prompt) {
        return parseCodiciOpzionali(leggiRiga(prompt));
    }

    static Set<String> parseCodiciOpzionali(String testo) {
        Set<String> codici = new LinkedHashSet<>();
        if (testo == null || testo.isEmpty()) {
            return codici;
        }
        for (String parte : testo.split(",")) {
            String codice = parte.trim();
            if (!codice.isEmpty()) {
                codici.add(codice);
            }
        }
        return codici;
    }

    /**
     * Legge un valore di un'enumerazione per numero (1..N) o per nome (case-insensitive).
     */
    <E extends Enum<E>> E leggiEnum(String prompt, E[] valori, String descrizione) {
        for (int i = 0; i < valori.length; i++) {
            output.println("  " + (i + 1) + ". " + valori[i].name());
        }
        String testo = leggiRiga(prompt);
        if (testo == null) {
            return null;
        }
        E perIndice = risolviPerIndice(testo, valori);
        if (perIndice != null) {
            return perIndice;
        }
        for (E valore : valori) {
            if (valore.name().equalsIgnoreCase(testo)) {
                return valore;
            }
        }
        throw new DatiNonValidiException("Valore non valido per " + descrizione + ": " + testo);
    }

    void stampaElencoSchede(List<SchedaRiparazione> schede) {
        if (schede.isEmpty()) {
            output.println("Nessuna scheda trovata.");
            return;
        }
        for (SchedaRiparazione scheda : schede) {
            stampaSchedaSintetica(scheda);
        }
    }

    void stampaSchedaSintetica(SchedaRiparazione scheda) {
        Dispositivo d = scheda.getDispositivo();
        Cliente c = d.getProprietario();
        output.println("Scheda #" + scheda.getIdScheda()
                + " | Stato: " + scheda.getStatoCorrente()
                + " | Dispositivo: " + d.getMarca() + " " + d.getModello() + " (" + d.getSeriale() + ")"
                + " | Cliente: " + c.getNome() + " " + c.getCognome() + " (" + c.getCodiceFiscale() + ")");
    }

    void stampaDettaglioScheda(SchedaRiparazione scheda) {
        Dispositivo d = scheda.getDispositivo();
        Cliente c = d.getProprietario();
        output.println("=== Scheda #" + scheda.getIdScheda() + " ===");
        output.println("Stato: " + scheda.getStatoCorrente());
        output.println("Data ingresso: " + scheda.getDataIngresso());
        if (scheda.getDataChiusura() != null) {
            output.println("Data chiusura: " + scheda.getDataChiusura());
        }
        output.println("Cliente: " + c.getNome() + " " + c.getCognome() + " (" + c.getCodiceFiscale() + ")");
        output.println("Dispositivo: " + d.getMarca() + " " + d.getModello() + " - Seriale: " + d.getSeriale());
        output.println("Guasto dichiarato: " + scheda.getGuastoDichiarato());
        if (scheda.getDiagnosiTecnica() != null) {
            output.println("Diagnosi tecnica: " + scheda.getDiagnosiTecnica());
        }
        stampaStoricoStati(scheda.getStoricoStati());
        stampaPreventivo(scheda.getPreventivo());
        stampaOrdine(scheda.getOrdineAcquisto());
        stampaPagamenti(scheda.getPagamenti());
    }

    void stampaInventario(List<Ricambio> inventario) {
        output.println();
        output.println("-- Inventario ricambi --");
        if (inventario.isEmpty()) {
            output.println("Inventario vuoto.");
            return;
        }
        for (Ricambio ricambio : inventario) {
            stampaRicambio(ricambio);
        }
    }

    void cercaSchedaPerId(SchedaService schedaService) {
        Integer idScheda = leggiIntero("ID scheda: ");
        if (idScheda == null) {
            return;
        }
        stampaDettaglioScheda(schedaService.cercaPerId(idScheda));
    }

    void cercaSchedePerCodiceFiscale(SchedaService schedaService) {
        String cf = leggiRiga("Codice fiscale cliente: ");
        if (cf == null) {
            return;
        }
        stampaElencoSchede(schedaService.cercaPerCodiceFiscale(cf));
    }

    void cercaSchedePerSeriale(SchedaService schedaService) {
        String seriale = leggiRiga("Seriale dispositivo: ");
        if (seriale == null) {
            return;
        }
        stampaElencoSchede(schedaService.cercaPerSeriale(seriale));
    }

    void cercaSchedePerStato(SchedaService schedaService) {
        output.println("Stati disponibili:");
        StatoScheda stato = leggiEnum("Stato (numero o nome): ", StatoScheda.values(), "stato scheda");
        if (stato == null) {
            return;
        }
        stampaElencoSchede(schedaService.cercaPerStato(stato));
    }

    void stampaRicambio(Ricambio ricambio) {
        output.println(ricambio.getCodiceRicambio()
                + " | " + ricambio.getNome()
                + " | " + ricambio.getQualita()
                + " | " + formattaImporto(ricambio.getPrezzoUnitario())
                + " | Giacenza: " + ricambio.getGiacenza()
                + " | " + ricambio.getReperibilita());
    }

    static String formattaImporto(BigDecimal importo) {
        if (importo == null) {
            return "0,00 EUR";
        }
        return importo.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " EUR";
    }

    private void stampaStoricoStati(List<CambioStato> storico) {
        if (storico == null || storico.isEmpty()) {
            return;
        }
        output.println("Storico stati:");
        for (CambioStato cambio : storico) {
            output.println("  - " + cambio.getStato() + " (" + cambio.getData() + ")");
        }
    }

    private void stampaPreventivo(Preventivo preventivo) {
        if (preventivo == null) {
            return;
        }
        output.println("Preventivo [" + preventivo.getStatoPreventivo() + "] - Manodopera: "
                + formattaImporto(preventivo.getCostoManodopera())
                + " | Totale: " + formattaImporto(preventivo.calcolaTotale())
                + (preventivo.getDataInvio() != null ? " | Inviato: " + preventivo.getDataInvio() : "")
                + (preventivo.getDataDecisione() != null ? " | Decisione: " + preventivo.getDataDecisione() : ""));
        for (VoceRicambio voce : preventivo.getVociRicambio()) {
            Ricambio r = voce.getRicambio();
            output.println("  - " + r.getCodiceRicambio() + " (" + r.getNome() + "): "
                    + formattaImporto(voce.getPrezzo()) + " [" + voce.getStato()
                    + ", " + r.getReperibilita() + "]");
        }
    }

    private void stampaOrdine(OrdineAcquisto ordine) {
        if (ordine == null) {
            return;
        }
        output.println("Ordine #" + ordine.getIdOrdine() + " [" + ordine.getStatoOrdine()
                + "] - Data ordine: " + ordine.getDataOrdine()
                + (ordine.getDataRicezione() != null ? " | Ricevuto: " + ordine.getDataRicezione() : ""));
    }

    private void stampaPagamenti(List<Pagamento> pagamenti) {
        if (pagamenti.isEmpty()) {
            return;
        }
        output.println("Pagamenti:");
        for (Pagamento p : pagamenti) {
            output.println("  - " + p.getTipo() + ": " + formattaImporto(p.getImporto()) + " (" + p.getData() + ")");
        }
    }

    private static BigDecimal parseImporto(String testo) {
        if (!IMPORTO_PATTERN.matcher(testo).matches()) {
            throw new DatiNonValidiException("Inserire un importo numerico valido (es. 25.00).");
        }
        try {
            return new BigDecimal(testo.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new DatiNonValidiException("Inserire un importo numerico valido (es. 25.00).");
        }
    }

    private static <E extends Enum<E>> E risolviPerIndice(String testo, E[] valori) {
        try {
            int idx = Integer.parseInt(testo);
            if (idx >= 1 && idx <= valori.length) {
                return valori[idx - 1];
            }
            return null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
