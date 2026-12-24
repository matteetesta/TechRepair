package it.unibg.techrepair.servizi;

import it.unibg.techrepair.repository.RicambioRepository;
import it.unibg.techrepair.repository.OrdineRepository;
import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.dominio.Preventivo;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.OrdineAcquisto;
import it.unibg.techrepair.dominio.Validatore;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.math.BigDecimal;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Use case Gestisci Catalogo Ricambi, verifica reperibilita' (Invia Preventivo) e Ordina Pezzo di Ricambio (lato Responsabile Magazzino).
 *
 * <p>Contratto AD-03: {@code RicambioRepository.salva} e' usato solo per le operazioni pure di catalogo
 * ({@link #inserisciRicambio}, {@link #rifornisciRicambio}). Cambi di reperibilita' decisi in verifica,
 * rilasci e assegnazione dei ricambi ordinati sono persistiti dal salvataggio transazionale della scheda
 * ({@code SchedaService.salva}), che salva anche l'ordine di acquisto.</p>
 */
public class MagazzinoService {

    private static final Logger LOGGER = LogManager.getLogger(MagazzinoService.class);

    private final RicambioRepository ricambi;
    private final OrdineRepository ordini;
    private final SchedaService schedaService;

    /**
     * @param ricambi repository del catalogo ricambi
     * @param ordini repository degli ordini di acquisto
     * @param schedaService servizio delle schede
     */
    public MagazzinoService(RicambioRepository ricambi, OrdineRepository ordini, SchedaService schedaService) {
        this.ricambi = Objects.requireNonNull(ricambi, "RicambioRepository obbligatorio");
        this.ordini = Objects.requireNonNull(ordini, "OrdineRepository obbligatorio");
        this.schedaService = Objects.requireNonNull(schedaService, "SchedaService obbligatorio");
    }

    /**
     * Inserisce un nuovo ricambio a catalogo (RF-19).
     *
     * @return il ricambio persistito
     * @throws DatiNonValidiException se i dati non sono validi o coerenti, o il codice e' gia' a catalogo
     */
    public Ricambio inserisciRicambio(String codiceRicambio, String nome, QualitaRicambio qualita, BigDecimal prezzoUnitario, Integer giacenza, Reperibilita reperibilita) {
        String codiceNormalizzato = codiceRicambio == null ? null : codiceRicambio.trim();
        Ricambio ricambio = new Ricambio(codiceNormalizzato, nome, qualita, prezzoUnitario, giacenza, reperibilita);
        if (ricambi.trovaPerCodice(codiceNormalizzato) != null) {
            throw new DatiNonValidiException("Il ricambio con codice " + codiceNormalizzato + " e' gia' presente a catalogo.");
        }
        ricambi.salva(ricambio);
        LOGGER.info("Inserito a catalogo il ricambio {} (giacenza {})", codiceNormalizzato, giacenza);
        return ricambio;
    }

    /**
     * Rifornimento manuale (RF-19): incrementa la giacenza e riporta la reperibilita' a DISPONIBILE.
     *
     * @param codiceRicambio codice a catalogo
     * @param quantita quantita' da aggiungere, maggiore di zero
     * @throws ElementoNonTrovatoException se il codice non esiste
     * @throws DatiNonValidiException se la quantita' non e' positiva
     */
    public void rifornisciRicambio(String codiceRicambio, Integer quantita) {
        Ricambio ricambio = trovaRicambio(codiceRicambio);
        ricambio.rifornisci(quantita);
        ricambi.salva(ricambio);
        LOGGER.info("Rifornito ricambio {} di {} unita' (giacenza {})", codiceRicambio, quantita, ricambio.getGiacenza());
    }

    /**
     * @return il catalogo completo, ordinato per codice
     */
    public List<Ricambio> consultaInventario() {
        return ricambi.trovaTutti();
    }

    /**
     * @return le schede IN_VERIFICA_MAGAZZINO
     */
    public List<SchedaRiparazione> schedeInVerifica() {
        return schedaService.cercaPerStato(StatoScheda.IN_VERIFICA_MAGAZZINO);
    }

    /**
     * Esito positivo della verifica: i ricambi DA_ORDINARE diventano ORDINABILE e la scheda torna IN_DIAGNOSI.
     *
     * @param idScheda scheda IN_VERIFICA_MAGAZZINO
     */
    public void confermaRicambiOrdinabili(Integer idScheda) {
        schedaService.eseguiSuScheda(idScheda, SchedaRiparazione::confermaRicambiOrdinabili);
        LOGGER.info("Scheda {}: ricambi da ordinare confermati ORDINABILE", idScheda);
    }

    /**
     * Esito negativo della verifica: il ricambio diventa FUORI_PRODUZIONE e la scheda NON_RIPARABILE.
     *
     * @param idScheda scheda IN_VERIFICA_MAGAZZINO
     * @param codiceRicambio codice di un ricambio DA_ORDINARE della scheda
     */
    public void segnalaFuoriProduzione(Integer idScheda, String codiceRicambio) {
        schedaService.eseguiSuScheda(idScheda, scheda -> {
            Ricambio ricambio = trovaRicambio(codiceRicambio);
            scheda.segnalaFuoriProduzione(ricambio);
        });
        LOGGER.info("Scheda {}: ricambio {} segnalato FUORI_PRODUZIONE", idScheda, codiceRicambio);
    }

    /**
     * @return le schede IN_ATTESA_RICAMBI (con o senza ordine gia' emesso)
     */
    public List<SchedaRiparazione> schedeInAttesaRicambi() {
        return schedaService.cercaPerStato(StatoScheda.IN_ATTESA_RICAMBI);
    }

    /**
     * Emette l'ordine di acquisto per i ricambi DA_ORDINARE della scheda e lo salva con la scheda in
     * un'unica transazione (AD-03).
     *
     * @param idScheda scheda IN_ATTESA_RICAMBI senza ordine
     * @return l'ordine IN_CORSO, con identificativo assegnato
     */
    public OrdineAcquisto emettiOrdine(Integer idScheda) {
        OrdineAcquisto ordine = schedaService.eseguiSuSchedaConRisultato(idScheda, scheda -> {
            validaEmissioneOrdine(scheda);
            OrdineAcquisto nuovo = new OrdineAcquisto(scheda, scheda.getPreventivo().getRicambiDaOrdinare(), LocalDate.now());
            scheda.registraOrdine(nuovo);
            return nuovo;
        });
        LOGGER.info("Scheda {}: emesso ordine di acquisto {}", idScheda, ordine.getIdOrdine());
        return ordine;
    }

    private static void validaEmissioneOrdine(SchedaRiparazione scheda) {
        if (scheda.getStatoCorrente() != StatoScheda.IN_ATTESA_RICAMBI) {
            throw new OperazioneNonConsentitaException(scheda.getStatoCorrente(), "emettiOrdine");
        }
        if (scheda.getOrdineAcquisto() != null) {
            throw new OperazioneNonConsentitaException("La scheda ha gia' un ordine di acquisto registrato.");
        }
        Preventivo preventivo = scheda.getPreventivo();
        if (preventivo == null) {
            throw new OperazioneNonConsentitaException("Operazione 'emettiOrdine' non consentita: la scheda non ha un preventivo.");
        }
        for (Ricambio ricambio : preventivo.getRicambiDaOrdinare()) {
            if (ricambio.isFuoriProduzione()) {
                throw new OperazioneNonConsentitaException("Impossibile emettere l'ordine: il ricambio " + ricambio.getCodiceRicambio() + " e' FUORI_PRODUZIONE.");
            }
        }
    }

    /**
     * Aggiorna ordine e scheda (registraRicezioneOrdine) e salva la schedaAssociata con schedaService.salva(...), in un'unica transazione.
     * @param idOrdine ordine IN_CORSO
     * @throws ElementoNonTrovatoException se l'ordine non esiste
     * @throws OperazioneNonConsentitaException se l'ordine e' gia' stato ricevuto
     */
    public void registraRicezioneOrdine(Integer idOrdine) {
        if (idOrdine == null) {
            throw new DatiNonValidiException("L'identificativo dell'ordine e' obbligatorio.");
        }
        OrdineAcquisto ordine = ordini.trovaPerId(idOrdine);
        if (ordine == null || ordine.getSchedaAssociata() == null) {
            throw new ElementoNonTrovatoException("Nessun ordine di acquisto trovato con id " + idOrdine + ".");
        }
        if (Boolean.TRUE.equals(ordine.isRicevuto())) {
            throw new OperazioneNonConsentitaException("L'ordine di acquisto " + idOrdine + " e' gia' stato ricevuto.");
        }
        SchedaRiparazione scheda = schedaService.eseguiSuScheda(
                ordine.getSchedaAssociata().getIdScheda(),
                SchedaRiparazione::registraRicezioneOrdine);
        LOGGER.info("Ordine {} ricevuto: scheda {} in {}", idOrdine, scheda.getIdScheda(), scheda.getStatoCorrente());
    }

    private Ricambio trovaRicambio(String codiceRicambio) {
        Validatore.validaObbligatorio(codiceRicambio, "codiceRicambio");
        Ricambio ricambio = ricambi.trovaPerCodice(codiceRicambio.trim());
        if (ricambio == null) {
            throw new ElementoNonTrovatoException("Nessun ricambio trovato con codice " + codiceRicambio + ".");
        }
        return ricambio;
    }

}
