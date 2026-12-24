package it.unibg.techrepair.dominio;

import java.util.Collections;
import java.util.Set;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Preventivo inviato in attesa della decisione del cliente (Specifica sez. 5, righe 13-18).
 */
class InAttesaApprovazioneState extends StatoSchedaState {

    /**
     * Default constructor
     */
    InAttesaApprovazioneState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.IN_ATTESA_APPROVAZIONE;
    }

    /**
     * Modifica su richiesta del cliente (transizioni 14-17). Tutti gli input sono validati prima di qualsiasi effetto; poi le voci rimosse sono tolte (rilascio +1 dei soli IMPEGNATO), la manodopera aggiornata (se costoManodopera non e' null) e il preventivo riportato in BOZZA. Esito:
     * almeno un nuovo ricambio FUORI_PRODUZIONE: NON_RIPARABILE (rilascio degli impegnati e notifica, transizione 17);
     * almeno un nuovo ricambio esaurito (DA_ORDINARE), oppure una voce DA_ORDINARE mantenuta non piu' ORDINABILE: IN_VERIFICA_MAGAZZINO (transizione 16);
     * altrimenti nuovi ricambi impegnati (-1) e rientro in IN_ATTESA_APPROVAZIONE con nuovo invio e nuova notifica (transizione 15).
     * @param scheda 
     * @param aggiunte 
     * @param rimozioni 
     * @param costoManodopera
     */
    @Override
    public void modificaPreventivo(SchedaRiparazione scheda, Set<Ricambio> aggiunte, Set<Ricambio> rimozioni, BigDecimal costoManodopera) {
        Preventivo preventivo = preventivoObbligatorio(scheda, "modificaPreventivo");
        Set<Ricambio> daAggiungere = aggiunte == null ? Collections.emptySet() : aggiunte;
        Set<Ricambio> daRimuovere = rimozioni == null ? Collections.emptySet() : rimozioni;
        boolean fuoriProduzione = validaModifica(preventivo, daAggiungere, daRimuovere, costoManodopera);

        if (fuoriProduzione) {
            scheda.cambiaStato(new NonRiparabileState());
            return;
        }

        preventivo.riportaInBozza();
        for (Ricambio ricambio : daRimuovere) {
            preventivo.rimuoviVoce(ricambio);
        }
        if (costoManodopera != null) {
            preventivo.impostaCostoManodopera(costoManodopera);
        }

        boolean nuovoEsaurito = false;
        for (Ricambio ricambio : daAggiungere) {
            if (!preventivo.aggiungiVoce(ricambio).isImpegnato()) {
                nuovoEsaurito = true;
            }
        }
        if (nuovoEsaurito || !preventivo.isInviabile()) {
            scheda.cambiaStato(new InVerificaMagazzinoState());
        } else {
            scheda.cambiaStato(new InAttesaApprovazioneState());
        }
    }

    /**
     * Controlla la modifica senza effetti: costo valido, ricambi da rimuovere presenti, ricambi da aggiungere non gia' presenti e, se non c'e' un ricambio FUORI_PRODUZIONE, manodopera > 0 quando il preventivo risultante non ha ricambi.
     * @param preventivo 
     * @param daAggiungere 
     * @param daRimuovere 
     * @param costoManodopera 
     * @return true se almeno un ricambio da aggiungere e' FUORI_PRODUZIONE
     */
    private boolean validaModifica(Preventivo preventivo, Set<Ricambio> daAggiungere, Set<Ricambio> daRimuovere, BigDecimal costoManodopera) {
        if (costoManodopera != null) {
            Validatore.validaCostoManodopera(costoManodopera);
        }
        validaRimozioni(preventivo, daRimuovere);
        boolean fuoriProduzione = validaAggiunteEVerificaFuoriProduzione(preventivo, daAggiungere, daRimuovere);
        if (!fuoriProduzione) {
            validaPreventivoNonVuoto(preventivo, daAggiungere, daRimuovere, costoManodopera);
        }
        return fuoriProduzione;
    }

    private static void validaRimozioni(Preventivo preventivo, Set<Ricambio> daRimuovere) {
        for (Ricambio ricambio : daRimuovere) {
            if (ricambio == null) {
                throw new DatiNonValidiException("I ricambi da rimuovere non possono contenere valori nulli.");
            }
            if (!preventivo.contiene(ricambio)) {
                throw new DatiNonValidiException("Il ricambio " + ricambio.getCodiceRicambio() + " non e' presente nel preventivo.");
            }
        }
    }

    private static boolean validaAggiunteEVerificaFuoriProduzione(Preventivo preventivo, Set<Ricambio> daAggiungere, Set<Ricambio> daRimuovere) {
        boolean fuoriProduzione = false;
        for (Ricambio ricambio : daAggiungere) {
            if (ricambio == null) {
                throw new DatiNonValidiException("I ricambi da aggiungere non possono contenere valori nulli.");
            }
            if (daRimuovere.contains(ricambio)) {
                throw new DatiNonValidiException("Il ricambio " + ricambio.getCodiceRicambio() + " non puo' essere contemporaneamente aggiunto e rimosso.");
            }
            if (preventivo.contiene(ricambio)) {
                throw new DatiNonValidiException("Il ricambio " + ricambio.getCodiceRicambio() + " e' gia' presente nel preventivo.");
            }
            fuoriProduzione = fuoriProduzione || ricambio.isFuoriProduzione();
        }
        return fuoriProduzione;
    }

    private static void validaPreventivoNonVuoto(Preventivo preventivo, Set<Ricambio> daAggiungere, Set<Ricambio> daRimuovere, BigDecimal costoManodopera) {
        int vociFinali = preventivo.getVociRicambio().size() - daRimuovere.size() + daAggiungere.size();
        BigDecimal costoFinale = costoManodopera != null ? costoManodopera : preventivo.getCostoManodopera();
        if (vociFinali == 0 && costoFinale.signum() <= 0) {
            throw new DatiNonValidiException("Un preventivo senza ricambi deve avere un costo di manodopera maggiore di 0,00 EUR.");
        }
    }

    /**
     * Il preventivo diventa APPROVATO (bloccato); la scheda passa in IN_ATTESA_RICAMBI se ci sono voci DA_ORDINARE, altrimenti in IN_RIPARAZIONE (transizioni 19-21).
     * @param scheda
     */
    @Override
    public void approvaPreventivo(SchedaRiparazione scheda) {
        Preventivo preventivo = preventivoObbligatorio(scheda, "approvaPreventivo");
        for (Ricambio ricambio : preventivo.getRicambiDaOrdinare()) {
            if (ricambio.isFuoriProduzione()) {
                throw new OperazioneNonConsentitaException("Il ricambio " + ricambio.getCodiceRicambio() + " e' FUORI_PRODUZIONE: impossibile approvare il preventivo.");
            }
        }
        preventivo.approva(LocalDate.now());
        if (preventivo.haVociDaOrdinare()) {
            scheda.cambiaStato(new InAttesaRicambiState());
        } else {
            scheda.cambiaStato(new InRiparazioneState());
        }
    }

    /**
     * Il preventivo diventa RIFIUTATO e la scheda ANNULLATA (transizione 18): l'azione di ingresso rilascia solo le voci IMPEGNATO, mai le DA_ORDINARE.
     * @param scheda
     */
    @Override
    public void rifiutaPreventivo(SchedaRiparazione scheda) {
        preventivoObbligatorio(scheda, "rifiutaPreventivo").rifiuta(LocalDate.now());
        scheda.cambiaStato(new AnnullataState());
    }

    /**
     * Azione di ingresso: preventivo.invia(oggi) e notifica PREVENTIVO_INVIATO (anche al rientro dopo una modifica).
     * @param scheda
     */
    @Override
    void azioneIngresso(SchedaRiparazione scheda) {
        scheda.getPreventivo().invia(LocalDate.now());
        scheda.notificaOsservatori(EventoScheda.PREVENTIVO_INVIATO);
    }

}