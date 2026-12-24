package it.unibg.techrepair.dominio;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;

/**
 * Verifica della reperibilita' dei ricambi esauriti da parte del Responsabile Magazzino (Specifica sez. 5, righe 10-12).
 */
class InVerificaMagazzinoState extends StatoSchedaState {

    /**
     * Default constructor
     */
    InVerificaMagazzinoState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.IN_VERIFICA_MAGAZZINO;
    }

    /**
     * I ricambi DA_ORDINARE della scheda sono segnati ORDINABILE e la scheda torna in IN_DIAGNOSI, pronta per l'invio (transizione 8).
     * @param scheda
     */
    @Override
    public void confermaRicambiOrdinabili(SchedaRiparazione scheda) {
        Preventivo preventivo = scheda.getPreventivo();
        if (preventivo != null) {
            Set<Ricambio> daOrdinare = preventivo.getRicambiDaOrdinare();
            verificaNessunFuoriProduzione(daOrdinare);
            for (Ricambio ricambio : daOrdinare) {
                ricambio.segnaOrdinabile();
            }
        }
        scheda.cambiaStato(new InDiagnosiState());
    }

    private static void verificaNessunFuoriProduzione(Set<Ricambio> daOrdinare) {
        for (Ricambio ricambio : daOrdinare) {
            if (ricambio.isFuoriProduzione()) {
                throw new OperazioneNonConsentitaException("Il ricambio " + ricambio.getCodiceRicambio() + " e' gia' segnalato FUORI_PRODUZIONE e non puo' essere confermato ORDINABILE.");
            }
        }
    }

    /**
     * Il ricambio, che deve essere tra i DA_ORDINARE della scheda, e' segnato FUORI_PRODUZIONE e la scheda passa a NON_RIPARABILE (transizione 12), con rilascio degli impegnati e notifica come azione di ingresso.
     * @param scheda 
     * @param ricambio
     */
    @Override
    public void segnalaFuoriProduzione(SchedaRiparazione scheda, Ricambio ricambio) {
        Objects.requireNonNull(ricambio, "Il ricambio e' obbligatorio.");
        Preventivo preventivo = scheda.getPreventivo();
        Set<Ricambio> daOrdinare = preventivo == null ? Collections.emptySet() : preventivo.getRicambiDaOrdinare();
        if (!daOrdinare.contains(ricambio)) {
            throw new OperazioneNonConsentitaException("Il ricambio " + ricambio.getCodiceRicambio() + " non e' tra i ricambi DA_ORDINARE della scheda in verifica.");
        }
        Ricambio voceCorrispondente = trovaCorrispondente(daOrdinare, ricambio);
        if (ricambio.isDisponibile() || (voceCorrispondente != null && voceCorrispondente.isDisponibile())) {
            throw new OperazioneNonConsentitaException("Il ricambio " + ricambio.getCodiceRicambio() + " ha giacenza positiva: non puo' essere segnato FUORI_PRODUZIONE.");
        }
        ricambio.segnaFuoriProduzione();
        if (voceCorrispondente != null && voceCorrispondente != ricambio) {
            voceCorrispondente.segnaFuoriProduzione();
        }
        scheda.cambiaStato(new NonRiparabileState());
    }

    private static Ricambio trovaCorrispondente(Set<Ricambio> daOrdinare, Ricambio target) {
        for (Ricambio voce : daOrdinare) {
            if (voce.equals(target)) {
                return voce;
            }
        }
        return null;
    }

    /**
     * @param scheda
     */
    @Override
    public void rinuncia(SchedaRiparazione scheda) {
        scheda.cambiaStato(new AnnullataState());
    }


}