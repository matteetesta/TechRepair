package it.unibg.techrepair.servizi;

import it.unibg.techrepair.repository.RicambioRepository;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.Validatore;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.math.BigDecimal;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Use case Invia Preventivo (lato Tecnico).
 *
 * <p>Contratto AD-03: impegni (-1) e rilasci (+1) dei ricambi originati dal preventivo sono applicati
 * dal dominio sull'aggregato in memoria e resi persistenti come delta SQL atomici da
 * {@code SchedaService.salva(scheda)}. Questo servizio quindi non invoca mai {@code RicambioRepository.salva}:
 * usa il repository dei ricambi solo in lettura, per risolvere i codici.</p>
 */
public class PreventivoService {

    private static final Logger LOGGER = LogManager.getLogger(PreventivoService.class);

    /**
     * Default constructor
     */
    public PreventivoService() {
    }

    /**
     *
     */
    private SchedaService schedaService;

    /**
     *
     */
    private RicambioRepository ricambi;

    /**
     * @param schedaService servizio delle schede (caricamento e salvataggio transazionale)
     * @param ricambi repository del catalogo ricambi, usato in sola lettura
     */
    public PreventivoService(SchedaService schedaService, RicambioRepository ricambi) {
        this.schedaService = Objects.requireNonNull(schedaService, "SchedaService obbligatorio");
        this.ricambi = Objects.requireNonNull(ricambi, "RicambioRepository obbligatorio");
    }

    /**
     * Imposta la manodopera, creando il preventivo in BOZZA se assente (da ACCETTATA porta in IN_DIAGNOSI).
     *
     * @param idScheda scheda in ACCETTATA o IN_DIAGNOSI
     * @param costo costo di manodopera, maggiore o uguale a 0,00 con al piu' 2 decimali
     */
    public void impostaCostoManodopera(Integer idScheda, BigDecimal costo) {
        SchedaRiparazione scheda = schedaService.cercaPerId(idScheda);
        scheda.impostaCostoManodopera(costo);
        schedaService.salva(scheda);
    }

    /**
     * Aggiunge un ricambio al preventivo: voce IMPEGNATO (giacenza -1) se disponibile, DA_ORDINARE se esaurito;
     * un ricambio FUORI_PRODUZIONE porta la scheda in NON_RIPARABILE.
     *
     * @param idScheda scheda in ACCETTATA o IN_DIAGNOSI
     * @param codiceRicambio codice del ricambio a catalogo
     */
    public void aggiungiRicambio(Integer idScheda, String codiceRicambio) {
        SchedaRiparazione scheda = schedaService.cercaPerId(idScheda);
        Ricambio ricambio = trovaRicambio(codiceRicambio);
        scheda.aggiungiRicambio(ricambio);
        schedaService.salva(scheda);
        LOGGER.info("Scheda {}: aggiunto ricambio {} (stato scheda {})", idScheda, codiceRicambio, scheda.getStatoCorrente());
    }

    /**
     * Rimuove un ricambio dal preventivo, rilasciandolo (+1) se la voce era IMPEGNATO.
     *
     * @param idScheda scheda in IN_DIAGNOSI
     * @param codiceRicambio codice del ricambio da togliere
     */
    public void rimuoviRicambio(Integer idScheda, String codiceRicambio) {
        SchedaRiparazione scheda = schedaService.cercaPerId(idScheda);
        Ricambio ricambio = trovaRicambio(codiceRicambio);
        scheda.rimuoviRicambio(ricambio);
        schedaService.salva(scheda);
        LOGGER.info("Scheda {}: rimosso ricambio {}", idScheda, codiceRicambio);
    }

    /**
     * @param idScheda scheda in IN_DIAGNOSI con almeno una voce DA_ORDINARE
     */
    public void richiediVerificaMagazzino(Integer idScheda) {
        SchedaRiparazione scheda = schedaService.cercaPerId(idScheda);
        scheda.richiediVerificaMagazzino();
        schedaService.salva(scheda);
    }

    /**
     * @param idScheda scheda in IN_DIAGNOSI con preventivo inviabile (notifica PREVENTIVO_INVIATO)
     */
    public void inviaPreventivo(Integer idScheda) {
        SchedaRiparazione scheda = schedaService.cercaPerId(idScheda);
        scheda.inviaPreventivo();
        schedaService.salva(scheda);
    }

    /**
     * Modifica un preventivo gia' inviato: rimozioni (con rilascio), nuova manodopera e aggiunte. Lo stato
     * finale (reinvio, verifica magazzino o NON_RIPARABILE) e' deciso dal dominio.
     *
     * @param idScheda scheda in IN_ATTESA_APPROVAZIONE
     * @param codiciDaAggiungere codici dei ricambi da aggiungere ({@code null} = nessuno)
     * @param codiciDaRimuovere codici dei ricambi da rimuovere ({@code null} = nessuno)
     * @param costoManodopera nuovo costo di manodopera ({@code null} = invariato)
     */
    public void modificaPreventivo(Integer idScheda, Set<String> codiciDaAggiungere, Set<String> codiciDaRimuovere, BigDecimal costoManodopera) {
        SchedaRiparazione scheda = schedaService.cercaPerId(idScheda);
        Set<Ricambio> aggiunte = risolviRicambi(codiciDaAggiungere);
        Set<Ricambio> rimozioni = risolviRicambi(codiciDaRimuovere);
        scheda.modificaPreventivo(aggiunte, rimozioni, costoManodopera);
        schedaService.salva(scheda);
        LOGGER.info("Scheda {}: preventivo modificato (stato scheda {})", idScheda, scheda.getStatoCorrente());
    }

    /**
     * @param idScheda scheda in IN_ATTESA_APPROVAZIONE (passa a IN_ATTESA_RICAMBI o IN_RIPARAZIONE)
     */
    public void approvaPreventivo(Integer idScheda) {
        SchedaRiparazione scheda = schedaService.cercaPerId(idScheda);
        scheda.approvaPreventivo();
        schedaService.salva(scheda);
    }

    /**
     * @param idScheda scheda in IN_ATTESA_APPROVAZIONE (passa ad ANNULLATA rilasciando i ricambi impegnati)
     */
    public void rifiutaPreventivo(Integer idScheda) {
        SchedaRiparazione scheda = schedaService.cercaPerId(idScheda);
        scheda.rifiutaPreventivo();
        schedaService.salva(scheda);
    }

    /**
     * @param codiceRicambio codice del ricambio
     * @return il ricambio a catalogo
     * @throws it.unibg.techrepair.dominio.DatiNonValidiException se il codice e' vuoto
     * @throws ElementoNonTrovatoException se il codice non esiste a catalogo
     */
    private Ricambio trovaRicambio(String codiceRicambio) {
        Validatore.validaObbligatorio(codiceRicambio, "codiceRicambio");
        Ricambio ricambio = ricambi.trovaPerCodice(codiceRicambio.trim());
        if (ricambio == null) {
            throw new ElementoNonTrovatoException("Nessun ricambio trovato con codice " + codiceRicambio + ".");
        }
        return ricambio;
    }

    private Set<Ricambio> risolviRicambi(Set<String> codici) {
        Set<Ricambio> risultato = new LinkedHashSet<>();
        if (codici != null) {
            for (String codice : codici) {
                risultato.add(trovaRicambio(codice));
            }
        }
        return risultato;
    }

}
