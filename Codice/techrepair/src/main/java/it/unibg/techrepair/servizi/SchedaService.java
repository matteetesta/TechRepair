package it.unibg.techrepair.servizi;

import it.unibg.techrepair.repository.SchedaRepository;
import it.unibg.techrepair.dominio.SchedaObserver;
import it.unibg.techrepair.repository.DispositivoRepository;
import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.OperazioneNonConsentitaException;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.TipoPagamento;
import it.unibg.techrepair.dominio.Validatore;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Ciclo di vita della scheda lato Tecnico: accettazione, diagnosi, riparazione, consegna e consultazione.
 *
 * <p>Ogni operazione carica la scheda dal repository, delega l'evento al dominio (pattern State) e
 * salva l'aggregato con {@link SchedaRepository#salva(SchedaRiparazione)}, che persiste in un'unica
 * transazione anche i delta di magazzino (AD-03). L'osservatore delle notifiche viene agganciato a ogni
 * scheda creata o caricata, perche' gli osservatori non sono persistiti.</p>
 */
public class SchedaService {

    private static final Logger LOGGER = LogManager.getLogger(SchedaService.class);

    /**
     * Default constructor
     */
    public SchedaService() {
    }

    /**
     *
     */
    private SchedaRepository schede;

    /**
     *
     */
    private SchedaObserver osservatore;

    /**
     *
     */
    private DispositivoRepository dispositivi;



    /**
     * @param schede repository delle schede
     * @param dispositivi repository dei dispositivi
     * @param osservatore osservatore delle notifiche al cliente
     */
    public SchedaService(SchedaRepository schede, DispositivoRepository dispositivi, SchedaObserver osservatore) {
        this.schede = Objects.requireNonNull(schede, "SchedaRepository obbligatorio");
        this.dispositivi = Objects.requireNonNull(dispositivi, "DispositivoRepository obbligatorio");
        this.osservatore = Objects.requireNonNull(osservatore, "SchedaObserver obbligatorio");
    }

    /**
     * Apre una nuova scheda in ACCETTATA con l'anticipo DIAGNOSI_INIZIALE di 10,00 EUR (transizione 1, RF-02).
     *
     * @param dispositivo dispositivo registrato da riparare
     * @param guastoDichiarato guasto dichiarato dal cliente
     * @return la scheda salvata, con identificativo assegnato e osservatore agganciato
     * @throws DatiNonValidiException se dispositivo o guasto mancano
     * @throws OperazioneNonConsentitaException se il dispositivo ha gia' una scheda attiva
     */
    public SchedaRiparazione apriScheda(Dispositivo dispositivo, String guastoDichiarato) {
        if (dispositivo == null) {
            throw new DatiNonValidiException("Il dispositivo della scheda e' obbligatorio.");
        }
        Validatore.validaObbligatorio(guastoDichiarato, "guastoDichiarato");
        if (Boolean.TRUE.equals(dispositivo.haSchedaAttiva()) || haSchedaAttivaSalvata(dispositivo)) {
            throw new OperazioneNonConsentitaException("Il dispositivo ha gia' una scheda attiva.");
        }
        SchedaRiparazione scheda = new SchedaRiparazione(dispositivo, guastoDichiarato, LocalDate.now());
        scheda.aggiungiOsservatore(osservatore);
        schede.salva(scheda);
        LOGGER.info("Aperta scheda {} per il dispositivo {}", scheda.getIdScheda(), dispositivo.getSeriale());
        return scheda;
    }

    /**
     * @param idScheda identificativo della scheda
     * @return testo della ricevuta di ingresso con scheda, cliente, dispositivo, guasto e anticipo
     * @throws ElementoNonTrovatoException se la scheda non esiste
     */
    public String generaRicevutaIngresso(Integer idScheda) {
        SchedaRiparazione scheda = cercaPerId(idScheda);
        Dispositivo dispositivo = scheda.getDispositivo();
        Cliente cliente = dispositivo.getProprietario();
        BigDecimal anticipo = BigDecimal.ZERO.setScale(2);
        for (Pagamento pagamento : scheda.getPagamenti()) {
            if (pagamento.getTipo() == TipoPagamento.DIAGNOSI_INIZIALE) {
                anticipo = pagamento.getImporto();
                break;
            }
        }
        String separatore = System.lineSeparator();
        StringBuilder ricevuta = new StringBuilder();
        ricevuta.append("=== TECH REPAIR - RICEVUTA DI INGRESSO ===").append(separatore)
                .append("Scheda n.: ").append(scheda.getIdScheda()).append(separatore)
                .append("Data ingresso: ").append(scheda.getDataIngresso()).append(separatore)
                .append("Cliente: ").append(cliente.getNome()).append(' ').append(cliente.getCognome()).append(separatore)
                .append("Codice fiscale: ").append(cliente.getCodiceFiscale()).append(separatore)
                .append("Telefono: ").append(cliente.getTelefono()).append(separatore)
                .append("Email: ").append(cliente.getEmail()).append(separatore)
                .append("Dispositivo: ").append(dispositivo.getMarca()).append(' ').append(dispositivo.getModello()).append(separatore)
                .append("Seriale: ").append(dispositivo.getSeriale()).append(separatore)
                .append("Guasto dichiarato: ").append(scheda.getGuastoDichiarato()).append(separatore)
                .append("Anticipo diagnosi versato: ").append(formattaImporto(anticipo)).append(" EUR").append(separatore)
                .append("Stato: ").append(scheda.getStatoCorrente());
        return ricevuta.toString();
    }

    /**
     * @param idScheda scheda in ACCETTATA da prendere in carico
     */
    public void avviaDiagnosi(Integer idScheda) {
        SchedaRiparazione scheda = cercaPerId(idScheda);
        scheda.avviaDiagnosi();
        salva(scheda);
    }

    /**
     * @param idScheda scheda in IN_DIAGNOSI
     * @param diagnosi diagnosi tecnica, non vuota
     */
    public void registraDiagnosi(Integer idScheda, String diagnosi) {
        SchedaRiparazione scheda = cercaPerId(idScheda);
        scheda.registraDiagnosi(diagnosi);
        salva(scheda);
    }

    /**
     * Rinuncia del cliente (ACCETTATA, IN_DIAGNOSI, IN_VERIFICA_MAGAZZINO): la scheda passa in ANNULLATA e
     * i ricambi IMPEGNATO vengono rilasciati dal salvataggio transazionale della scheda.
     *
     * @param idScheda scheda da annullare
     */
    public void registraRinuncia(Integer idScheda) {
        SchedaRiparazione scheda = cercaPerId(idScheda);
        scheda.rinuncia();
        salva(scheda);
    }

    /**
     * Aggiorna il seriale del dispositivo dopo la sostituzione della scheda madre (scheda IN_RIPARAZIONE).
     *
     * @param idScheda scheda IN_RIPARAZIONE
     * @param nuovoSeriale nuovo seriale, non gia' registrato
     * @throws DatiNonValidiException se il seriale e' vuoto o gia' registrato
     */
    public void aggiornaSeriale(Integer idScheda, String nuovoSeriale) {
        SchedaRiparazione scheda = cercaPerId(idScheda);
        Validatore.validaObbligatorio(nuovoSeriale, "seriale");
        if (scheda.getStatoCorrente() != StatoScheda.IN_RIPARAZIONE) {
            throw new OperazioneNonConsentitaException(scheda.getStatoCorrente(), "aggiornaSeriale");
        }
        if (Boolean.TRUE.equals(dispositivi.esisteSeriale(nuovoSeriale))) {
            throw new DatiNonValidiException("Il seriale " + nuovoSeriale + " e' gia' registrato.");
        }
        Dispositivo dispositivo = scheda.getDispositivo();
        String vecchioSeriale = dispositivo.getSeriale();
        scheda.aggiornaSeriale(nuovoSeriale);
        dispositivi.salva(dispositivo);
        LOGGER.info("Scheda {}: seriale aggiornato da {} a {}", idScheda, vecchioSeriale, nuovoSeriale);
    }

    /**
     * @param idScheda scheda IN_RIPARAZIONE da portare in RIPARATA (notifica RIPARAZIONE_COMPLETATA)
     */
    public void chiudiRiparazione(Integer idScheda) {
        SchedaRiparazione scheda = cercaPerId(idScheda);
        scheda.chiudiRiparazione();
        salva(scheda);
    }

    /**
     * Riconsegna il dispositivo: registra saldo o rimborso (Strategy) e chiude la scheda.
     *
     * @param idScheda scheda in RIPARATA, ANNULLATA o NON_RIPARABILE
     * @return il pagamento registrato (SALDO_FINALE o RIMBORSO)
     */
    public Pagamento consegnaDispositivo(Integer idScheda) {
        SchedaRiparazione scheda = cercaPerId(idScheda);
        Pagamento pagamento = scheda.consegna();
        salva(scheda);
        LOGGER.info("Scheda {} chiusa con pagamento {} di {} EUR", idScheda, pagamento.getTipo(), pagamento.getImporto());
        return pagamento;
    }

    /**
     * @param idScheda identificativo della scheda
     * @return la scheda caricata, con osservatore agganciato
     * @throws DatiNonValidiException se l'identificativo e' assente
     * @throws ElementoNonTrovatoException se la scheda non esiste
     */
    public SchedaRiparazione cercaPerId(Integer idScheda) {
        if (idScheda == null) {
            throw new DatiNonValidiException("L'identificativo della scheda e' obbligatorio.");
        }
        SchedaRiparazione scheda = schede.trovaPerId(idScheda);
        if (scheda == null) {
            throw new ElementoNonTrovatoException("Nessuna scheda trovata con id " + idScheda + ".");
        }
        scheda.aggiungiOsservatore(osservatore);
        return scheda;
    }

    /**
     * @param codiceFiscale codice fiscale del cliente
     * @return le schede dei dispositivi del cliente, in ordine di identificativo (lista vuota se nessuna)
     */
    public List<SchedaRiparazione> cercaPerCodiceFiscale(String codiceFiscale) {
        Validatore.validaObbligatorio(codiceFiscale, "codiceFiscale");
        return agganciaOsservatore(schede.trovaPerCodiceFiscale(codiceFiscale.trim()));
    }

    /**
     * @param seriale seriale del dispositivo
     * @return le schede del dispositivo, in ordine di identificativo (lista vuota se nessuna)
     */
    public List<SchedaRiparazione> cercaPerSeriale(String seriale) {
        Validatore.validaObbligatorio(seriale, "seriale");
        return agganciaOsservatore(schede.trovaPerSeriale(seriale));
    }

    /**
     * @param stato stato corrente cercato
     * @return le schede nello stato indicato, in ordine di identificativo (lista vuota se nessuna)
     */
    public List<SchedaRiparazione> cercaPerStato(StatoScheda stato) {
        if (stato == null) {
            throw new DatiNonValidiException("Lo stato della scheda e' obbligatorio.");
        }
        return agganciaOsservatore(schede.trovaPerStato(stato));
    }

    /**
     * Salva l'intero aggregato della scheda in un'unica transazione (AD-03), inclusi ordine di acquisto e
     * delta atomici di giacenza/reperibilita' dei ricambi: i servizi non devono salvare separatamente i ricambi.
     *
     * @param scheda scheda da salvare
     */
    void salva(SchedaRiparazione scheda) {
        Objects.requireNonNull(scheda, "La scheda da salvare e' obbligatoria.");
        scheda.aggiungiOsservatore(osservatore);
        schede.salva(scheda);
        LOGGER.debug("Scheda {} salvata in stato {}", scheda.getIdScheda(), scheda.getStatoCorrente());
    }

    private List<SchedaRiparazione> agganciaOsservatore(List<SchedaRiparazione> trovate) {
        for (SchedaRiparazione scheda : trovate) {
            scheda.aggiungiOsservatore(osservatore);
        }
        return trovate;
    }

    /**
     * Controllo difensivo sul database: un'istanza di dispositivo non aggiornata potrebbe non avere in
     * memoria la scheda attiva gia' salvata.
     */
    private boolean haSchedaAttivaSalvata(Dispositivo dispositivo) {
        if (dispositivo.getIdDispositivo() == null || dispositivo.getSeriale() == null) {
            return false;
        }
        for (SchedaRiparazione salvata : schede.trovaPerSeriale(dispositivo.getSeriale())) {
            if (Boolean.TRUE.equals(salvata.isAttiva())) {
                return true;
            }
        }
        return false;
    }

    private static String formattaImporto(BigDecimal importo) {
        return importo.setScale(2).toPlainString().replace('.', ',');
    }

}
