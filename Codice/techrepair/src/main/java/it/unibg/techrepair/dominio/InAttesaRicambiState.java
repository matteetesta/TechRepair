package it.unibg.techrepair.dominio;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Preventivo approvato con ricambi DA_ORDINARE: ordine di acquisto e arrivo merce (Specifica sez. 5, riga 19).
 */
class InAttesaRicambiState extends StatoSchedaState {

    /**
     * Default constructor
     */
    InAttesaRicambiState() {
    }

    /**
     * @return
     */
    @Override
    public StatoScheda getStato() {
        return StatoScheda.IN_ATTESA_RICAMBI;
    }

    /**
     * Collega alla scheda l'ordine IN_CORSO emesso per lei (transizione 22); una scheda ha al piu' un ordine.
     * @param scheda 
     * @param ordine
     */
    @Override
    public void registraOrdine(SchedaRiparazione scheda, OrdineAcquisto ordine) {
        Objects.requireNonNull(ordine, "L'ordine di acquisto e' obbligatorio.");
        if (scheda.getOrdineAcquisto() != null) {
            throw new OperazioneNonConsentitaException("La scheda ha gia' un ordine di acquisto registrato.");
        }
        if (ordine.getSchedaAssociata() != scheda) {
            throw new OperazioneNonConsentitaException("L'ordine di acquisto e' associato a un'altra scheda.");
        }
        if (ordine.getStatoOrdine() != StatoOrdine.IN_CORSO || ordine.getDataOrdine() == null) {
            throw new OperazioneNonConsentitaException("L'ordine di acquisto deve essere in stato IN_CORSO con data valida.");
        }
        Preventivo preventivo = preventivoObbligatorio(scheda, "registraOrdine");
        if (!ordine.getRicambiOrdinati().equals(preventivo.getRicambiDaOrdinare())) {
            throw new OperazioneNonConsentitaException("I ricambi dell'ordine non corrispondono ai ricambi DA_ORDINARE del preventivo.");
        }
        scheda.impostaOrdine(ordine);
    }

    /**
     * Guardia ordine IN_CORSO (transizione 23): l'ordine diventa RICEVUTO, le voci DA_ORDINARE passano a IMPEGNATO senza toccare la giacenza libera e la scheda va in IN_RIPARAZIONE.
     * @param scheda
     */
    @Override
    public void registraRicezioneOrdine(SchedaRiparazione scheda) {
        OrdineAcquisto ordine = scheda.getOrdineAcquisto();
        if (ordine == null) {
            throw new OperazioneNonConsentitaException("Nessun ordine di acquisto registrato per la scheda.");
        }
        if (ordine.isRicevuto()) {
            throw new OperazioneNonConsentitaException("L'ordine di acquisto e' gia' stato ricevuto.");
        }
        Preventivo preventivo = preventivoObbligatorio(scheda, "registraRicezioneOrdine");
        if (preventivo.getStatoPreventivo() != StatoPreventivo.APPROVATO) {
            throw new OperazioneNonConsentitaException("I ricambi ordinati si assegnano solo a un preventivo APPROVATO (stato attuale: " + preventivo.getStatoPreventivo() + ").");
        }
        ordine.registraRicezione(LocalDate.now());
        preventivo.assegnaRicambiOrdinati();
        scheda.cambiaStato(new InRiparazioneState());
    }


}