package it.unibg.techrepair.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Stato iniziale della scheda (Specifica sez. 5, righe 2-4).
 */
class AccettataState extends StatoSchedaState {

    /**
     * Default constructor
     */
    AccettataState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.ACCETTATA;
    }

    /**
     * @param scheda
     */
    @Override
    public void avviaDiagnosi(SchedaRiparazione scheda) {
        scheda.cambiaStato(new InDiagnosiState());
    }

    /**
     * Salvataggio della bozza (transizione 3): il costo e' validato, la scheda passa in IN_DIAGNOSI e la bozza e' aggiornata come in IN_DIAGNOSI.
     * @param scheda 
     * @param costo
     */
    @Override
    public void impostaCostoManodopera(SchedaRiparazione scheda, BigDecimal costo) {
        Validatore.validaCostoManodopera(costo);
        InDiagnosiState inDiagnosi = new InDiagnosiState();
        scheda.cambiaStato(inDiagnosi);
        inDiagnosi.impostaCostoManodopera(scheda, costo);
    }

    /**
     * Salvataggio della bozza (transizione 3): la scheda passa in IN_DIAGNOSI e il ricambio e' gestito come in IN_DIAGNOSI (transizioni 6 e 9), quindi un ricambio FUORI_PRODUZIONE porta la scheda a NON_RIPARABILE passando da IN_DIAGNOSI (DA-05).
     * @param scheda 
     * @param ricambio
     */
    @Override
    public void aggiungiRicambio(SchedaRiparazione scheda, Ricambio ricambio) {
        Objects.requireNonNull(ricambio, "Il ricambio e' obbligatorio.");
        InDiagnosiState inDiagnosi = new InDiagnosiState();
        scheda.cambiaStato(inDiagnosi);
        inDiagnosi.aggiungiRicambio(scheda, ricambio);
    }

    /**
     * @param scheda
     */
    @Override
    public void rinuncia(SchedaRiparazione scheda) {
        scheda.cambiaStato(new AnnullataState());
    }


}