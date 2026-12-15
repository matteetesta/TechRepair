package it.unibg.techrepair.dominio;

import it.unibg.techrepair.saldo.CalcoloSaldoStrategy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 
 */
public class SchedaRiparazione {

    /**
     * Default constructor
     */
    public SchedaRiparazione() {
    }

    /**
     * 
     */
    private Integer idScheda;

    /**
     * 
     */
    private LocalDate dataIngresso;

    /**
     * 
     */
    private LocalDate dataChiusura;

    /**
     * 
     */
    private String guastoDichiarato;

    /**
     * 
     */
    private String diagnosiTecnica;

    /**
     * 
     */
    private StatoScheda statoCorrente;

    /**
     * 
     */
    private Dispositivo dispositivo;

    /**
     * 
     */
    private List<Pagamento> pagamenti = new ArrayList<>();

    /**
     * 
     */
    private List<CambioStato> storicoStati = new ArrayList<>();

    /**
     * 
     */
    private Preventivo preventivo;

    /**
     * 
     */
    private OrdineAcquisto ordineAcquisto;

    /**
     * 
     */
    private StatoSchedaState stato;

    /**
     * 
     */
    private Set<SchedaObserver> osservatori = new LinkedHashSet<>();

    /**
     * Crea la scheda in ACCETTATA, invoca dispositivo.aggiungiScheda(this) e registra il Pagamento DIAGNOSI_INIZIALE di 10,00 EUR.
     * @param dispositivo 
     * @param guastoDichiarato 
     * @param dataIngresso
     */
    public SchedaRiparazione(Dispositivo dispositivo, String guastoDichiarato, LocalDate dataIngresso) {
        if (dispositivo == null) {
            throw new DatiNonValidiException("Il dispositivo della scheda e' obbligatorio.");
        }
        Validatore.validaObbligatorio(guastoDichiarato, "guastoDichiarato");
        this.dataIngresso = Objects.requireNonNull(dataIngresso, "La data di ingresso e' obbligatoria.");
        this.dispositivo = dispositivo;
        this.guastoDichiarato = guastoDichiarato;
        cambiaStato(new AccettataState());
        dispositivo.aggiungiScheda(this);
        aggiungiPagamento(CalcoloSaldoStrategy.COSTO_DIAGNOSI, TipoPagamento.DIAGNOSI_INIZIALE, dataIngresso);
    }

    /**
     * Delega allo stato corrente: stato.avviaDiagnosi(this, ...).
     */
    public void avviaDiagnosi() {
        statoAttuale().avviaDiagnosi(this);
    }

    /**
     * Delega allo stato corrente: stato.registraDiagnosi(this, ...).
     * @param diagnosi
     */
    public void registraDiagnosi(String diagnosi) {
        statoAttuale().registraDiagnosi(this, diagnosi);
    }

    /**
     * Delega allo stato corrente: stato.impostaCostoManodopera(this, ...).
     * @param costo
     */
    public void impostaCostoManodopera(BigDecimal costo) {
        statoAttuale().impostaCostoManodopera(this, costo);
    }

    /**
     * Delega allo stato corrente: stato.aggiungiRicambio(this, ...).
     * @param ricambio
     */
    public void aggiungiRicambio(Ricambio ricambio) {
        statoAttuale().aggiungiRicambio(this, ricambio);
    }

    /**
     * Delega allo stato corrente: stato.rimuoviRicambio(this, ...).
     * @param ricambio
     */
    public void rimuoviRicambio(Ricambio ricambio) {
        statoAttuale().rimuoviRicambio(this, ricambio);
    }

    /**
     * Delega allo stato corrente: stato.richiediVerificaMagazzino(this, ...).
     */
    public void richiediVerificaMagazzino() {
        statoAttuale().richiediVerificaMagazzino(this);
    }

    /**
     * Delega allo stato corrente: stato.confermaRicambiOrdinabili(this, ...).
     */
    public void confermaRicambiOrdinabili() {
        statoAttuale().confermaRicambiOrdinabili(this);
    }

    /**
     * Delega allo stato corrente: stato.segnalaFuoriProduzione(this, ...).
     * @param ricambio
     */
    public void segnalaFuoriProduzione(Ricambio ricambio) {
        statoAttuale().segnalaFuoriProduzione(this, ricambio);
    }

    /**
     * Delega allo stato corrente: stato.inviaPreventivo(this, ...).
     */
    public void inviaPreventivo() {
        statoAttuale().inviaPreventivo(this);
    }

    /**
     * Delega allo stato corrente. Al termine della modifica il preventivo deve rispettare Preventivo.isInviabile() (manodopera > 0 senza ricambi).
     * @param aggiunte 
     * @param rimozioni 
     * @param costoManodopera
     */
    public void modificaPreventivo(Set<Ricambio> aggiunte, Set<Ricambio> rimozioni, BigDecimal costoManodopera) {
        statoAttuale().modificaPreventivo(this, aggiunte, rimozioni, costoManodopera);
    }

    /**
     * Delega allo stato corrente: stato.approvaPreventivo(this, ...).
     */
    public void approvaPreventivo() {
        statoAttuale().approvaPreventivo(this);
    }

    /**
     * Delega allo stato corrente: stato.rifiutaPreventivo(this, ...).
     */
    public void rifiutaPreventivo() {
        statoAttuale().rifiutaPreventivo(this);
    }

    /**
     * Delega allo stato corrente: stato.rinuncia(this, ...).
     */
    public void rinuncia() {
        statoAttuale().rinuncia(this);
    }

    /**
     * Delega allo stato corrente: stato.registraOrdine(this, ...).
     * @param ordine
     */
    public void registraOrdine(OrdineAcquisto ordine) {
        statoAttuale().registraOrdine(this, ordine);
    }

    /**
     * Delega allo stato corrente: stato.registraRicezioneOrdine(this, ...).
     */
    public void registraRicezioneOrdine() {
        statoAttuale().registraRicezioneOrdine(this);
    }

    /**
     * Delega allo stato corrente: stato.aggiornaSeriale(this, ...).
     * @param nuovoSeriale
     */
    public void aggiornaSeriale(String nuovoSeriale) {
        statoAttuale().aggiornaSeriale(this, nuovoSeriale);
    }

    /**
     * Delega allo stato corrente: stato.chiudiRiparazione(this, ...).
     */
    public void chiudiRiparazione() {
        statoAttuale().chiudiRiparazione(this);
    }

    /**
     * Delega allo stato corrente: stato.consegna(this, ...).
     * @return
     */
    public Pagamento consegna() {
        return statoAttuale().consegna(this);
    }

    /**
     * @return true se la scheda e' in uno stato diverso da CHIUSA
     */
    public Boolean isAttiva() {
        return statoCorrente != null && statoCorrente != StatoScheda.CHIUSA;
    }

    /**
     * @param osservatore
     */
    public void aggiungiOsservatore(SchedaObserver osservatore) {
        osservatori.add(Objects.requireNonNull(osservatore, "L'osservatore e' obbligatorio."));
    }

    /**
     * @param osservatore
     */
    public void rimuoviOsservatore(SchedaObserver osservatore) {
        osservatori.remove(osservatore);
    }

    /**
     * Aggiorna stato e statoCorrente e aggiunge un CambioStato con data e ora correnti.
     * Esegue poi l'azione di ingresso del nuovo stato (Documento 4, sez. 2.3), anche quando si rientra nello stesso stato.
     * @param nuovoStato
     */
    void cambiaStato(StatoSchedaState nuovoStato) {
        Objects.requireNonNull(nuovoStato, "Il nuovo stato e' obbligatorio.");
        this.stato = nuovoStato;
        this.statoCorrente = nuovoStato.getStato();
        this.storicoStati.add(new CambioStato(statoCorrente, LocalDateTime.now()));
        nuovoStato.azioneIngresso(this);
    }

    /**
     * @param evento
     */
    void notificaOsservatori(EventoScheda evento) {
        for (SchedaObserver osservatore : new ArrayList<>(osservatori)) {
            osservatore.aggiorna(this, evento);
        }
    }

    /**
     * Restituisce il preventivo, creandolo in BOZZA se assente.
     * @return
     */
    Preventivo ottieniPreventivo() {
        if (preventivo == null) {
            preventivo = new Preventivo();
        }
        return preventivo;
    }

    /**
     * Rilascia (+1) i ricambi IMPEGNATO del preventivo, se presente.
     */
    void rilasciaRicambiImpegnati() {
        if (preventivo != null) {
            preventivo.rilasciaRicambiImpegnati();
        }
    }

    /**
     * @param importo 
     * @param tipo 
     * @return
     */
    Pagamento registraPagamento(BigDecimal importo, TipoPagamento tipo) {
        return aggiungiPagamento(importo, tipo, LocalDate.now());
    }

    /**
     * @param diagnosi
     */
    void impostaDiagnosi(String diagnosi) {
        Validatore.validaObbligatorio(diagnosi, "diagnosiTecnica");
        this.diagnosiTecnica = diagnosi;
    }

    /**
     * @param ordine
     */
    void impostaOrdine(OrdineAcquisto ordine) {
        this.ordineAcquisto = ordine;
    }

    /**
     * Azione di ingresso dello stato CHIUSA.
     * @param data
     */
    void impostaDataChiusura(LocalDate data) {
        this.dataChiusura = data;
    }

    /**
     * @param importo 
     * @param tipo 
     * @param data 
     * @return
     */
    private Pagamento aggiungiPagamento(BigDecimal importo, TipoPagamento tipo, LocalDate data) {
        Pagamento pagamento = new Pagamento(importo, tipo, data);
        pagamenti.add(pagamento);
        return pagamento;
    }

    /**
     * Restituisce stato, ricostruendolo con StatoSchedaState.daStato(statoCorrente) se nullo.
     * @return
     */
    private StatoSchedaState statoAttuale() {
        if (stato == null) {
            stato = StatoSchedaState.daStato(statoCorrente);
        }
        return stato;
    }

    /**
     * Assegna l'identificativo generato dal database (layer persistenza).
     * @param idScheda
     */
    public void setIdScheda(Integer idScheda) {
        this.idScheda = idScheda;
    }

    /**
     * @return
     */
    public Integer getIdScheda() {
        return idScheda;
    }

    /**
     * @return
     */
    public LocalDate getDataIngresso() {
        return dataIngresso;
    }

    /**
     * @return
     */
    public LocalDate getDataChiusura() {
        return dataChiusura;
    }

    /**
     * @return
     */
    public String getGuastoDichiarato() {
        return guastoDichiarato;
    }

    /**
     * @return
     */
    public String getDiagnosiTecnica() {
        return diagnosiTecnica;
    }

    /**
     * @return
     */
    public StatoScheda getStatoCorrente() {
        return statoCorrente;
    }

    /**
     * @return
     */
    public Dispositivo getDispositivo() {
        return dispositivo;
    }

    /**
     * @return vista non modificabile dei pagamenti, in ordine di registrazione
     */
    public List<Pagamento> getPagamenti() {
        return Collections.unmodifiableList(pagamenti);
    }

    /**
     * @return vista non modificabile dello storico degli stati, in ordine cronologico
     */
    public List<CambioStato> getStoricoStati() {
        return Collections.unmodifiableList(storicoStati);
    }

    /**
     * @return il preventivo, oppure null se non ancora creato
     */
    public Preventivo getPreventivo() {
        return preventivo;
    }

    /**
     * @return l'ordine di acquisto, oppure null se non emesso
     */
    public OrdineAcquisto getOrdineAcquisto() {
        return ordineAcquisto;
    }

    /**
     * Factory per il layer persistenza: ricostruisce una scheda salvata senza registrare pagamenti, cambi di stato o notifiche e senza il controllo sulla scheda attiva.
     * Non passa dal costruttore di creazione, non esegue azioni di ingresso e non modifica le giacenze; l'oggetto stato e' ricostruito da statoCorrente alla prima operazione (statoAttuale). Completa i collegamenti bidirezionali: la scheda entra nello storicoSchede del dispositivo (sostituendo un'eventuale istanza con lo stesso idScheda) e, se presente, l'ordine di acquisto punta a questa scheda. Gli osservatori non sono salvati: vanno riagganciati con aggiungiOsservatore.
     * @param idScheda 
     * @param dispositivo 
     * @param dataIngresso 
     * @param dataChiusura 
     * @param guastoDichiarato 
     * @param diagnosiTecnica 
     * @param statoCorrente 
     * @param storicoStati 
     * @param pagamenti 
     * @param preventivo 
     * @param ordineAcquisto 
     * @return
     */
    public static SchedaRiparazione ricostruisci(Integer idScheda, Dispositivo dispositivo, LocalDate dataIngresso, LocalDate dataChiusura, String guastoDichiarato, String diagnosiTecnica, StatoScheda statoCorrente, List<CambioStato> storicoStati, List<Pagamento> pagamenti, Preventivo preventivo, OrdineAcquisto ordineAcquisto) {
        SchedaRiparazione scheda = new SchedaRiparazione();
        scheda.idScheda = idScheda;
        scheda.dispositivo = Objects.requireNonNull(dispositivo, "Il dispositivo della scheda e' obbligatorio.");
        scheda.dataIngresso = dataIngresso;
        scheda.dataChiusura = dataChiusura;
        scheda.guastoDichiarato = guastoDichiarato;
        scheda.diagnosiTecnica = diagnosiTecnica;
        scheda.statoCorrente = Objects.requireNonNull(statoCorrente, "Lo stato corrente della scheda e' obbligatorio.");
        scheda.stato = null;
        scheda.storicoStati = storicoStati == null ? new ArrayList<>() : new ArrayList<>(storicoStati);
        scheda.pagamenti = pagamenti == null ? new ArrayList<>() : new ArrayList<>(pagamenti);
        scheda.preventivo = preventivo;
        scheda.ordineAcquisto = ordineAcquisto;
        if (ordineAcquisto != null) {
            ordineAcquisto.associaScheda(scheda);
        }
        dispositivo.collegaScheda(scheda);
        return scheda;
    }

}