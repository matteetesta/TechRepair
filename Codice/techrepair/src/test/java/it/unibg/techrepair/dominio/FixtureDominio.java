package it.unibg.techrepair.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Oggetti di dominio pronti per i test (dati validi secondo RF-18).
 */
final class FixtureDominio {

    static final String CODICE_FISCALE = "RSSMRA80A01H501U";

    private FixtureDominio() {
    }

    static Cliente cliente() {
        return new Cliente("Mario", "Rossi", CODICE_FISCALE, "+393331234567", "mario.rossi@example.it");
    }

    static Dispositivo dispositivo() {
        return new Dispositivo("SN-0001", "Apple", "iPhone 13", cliente());
    }

    static Ricambio disponibile(String codice, String prezzo, int giacenza) {
        return new Ricambio(codice, "Ricambio " + codice, QualitaRicambio.ORIGINALE, new BigDecimal(prezzo), giacenza, Reperibilita.DISPONIBILE);
    }

    static Ricambio esaurito(String codice, String prezzo) {
        return new Ricambio(codice, "Ricambio " + codice, QualitaRicambio.COMPATIBILE, new BigDecimal(prezzo), 0, Reperibilita.DA_VERIFICARE);
    }

    static Ricambio fuoriProduzione(String codice, String prezzo) {
        return new Ricambio(codice, "Ricambio " + codice, QualitaRicambio.ORIGINALE, new BigDecimal(prezzo), 0, Reperibilita.FUORI_PRODUZIONE);
    }

    static SchedaRiparazione nuovaScheda() {
        return new SchedaRiparazione(dispositivo(), "Schermo rotto", LocalDate.now());
    }

    static SchedaRiparazione nuovaScheda(SchedaObserver osservatore) {
        SchedaRiparazione scheda = nuovaScheda();
        scheda.aggiungiOsservatore(osservatore);
        return scheda;
    }

    static List<StatoScheda> statiAttraversati(SchedaRiparazione scheda) {
        return scheda.getStoricoStati().stream().map(CambioStato::getStato).toList();
    }

    static BigDecimal euro(String importo) {
        return new BigDecimal(importo);
    }
}
