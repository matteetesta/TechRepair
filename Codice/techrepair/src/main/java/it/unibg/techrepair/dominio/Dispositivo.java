package it.unibg.techrepair.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 *
 */
public class Dispositivo {

    /**
     * Default constructor
     */
    public Dispositivo() {
    }

    /**
     *
     */
    private Integer idDispositivo;

    /**
     *
     */
    private String seriale;

    /**
     *
     */
    private String marca;

    /**
     *
     */
    private String modello;

    /**
     *
     */
    private Cliente proprietario;

    /**
     *
     */
    private List<SchedaRiparazione> storicoSchede = new ArrayList<>();

    /**
     * Invoca proprietario.aggiungiDispositivo(this).
     * @param seriale
     * @param marca
     * @param modello
     * @param proprietario
     */
    public Dispositivo(String seriale, String marca, String modello, Cliente proprietario) {
        Validatore.validaObbligatorio(seriale, "seriale");
        Validatore.validaObbligatorio(marca, "marca");
        Validatore.validaObbligatorio(modello, "modello");
        if (proprietario == null) {
            throw new DatiNonValidiException("Il proprietario del dispositivo e' obbligatorio.");
        }
        this.seriale = seriale.trim();
        this.marca = marca.trim();
        this.modello = modello.trim();
        this.proprietario = proprietario;
        proprietario.aggiungiDispositivo(this);
    }

    /**
     * @return la scheda in stato diverso da CHIUSA, oppure null se non esiste
     */
    public SchedaRiparazione getSchedaAttiva() {
        for (SchedaRiparazione scheda : storicoSchede) {
            if (scheda.isAttiva()) {
                return scheda;
            }
        }
        return null;
    }

    /**
     * @return
     */
    public Boolean haSchedaAttiva() {
        return getSchedaAttiva() != null;
    }

    /**
     * Aggiunge la scheda a storicoSchede. Solleva OperazioneNonConsentitaException("Il dispositivo ha gia' una scheda attiva.") solo se la scheda aggiunta e' attiva (scheda.isAttiva()) e il dispositivo ne ha gia' una attiva: le schede CHIUSE caricate dal database si aggiungono sempre.
     * @param scheda
     */
    void aggiungiScheda(SchedaRiparazione scheda) {
        Objects.requireNonNull(scheda, "La scheda e' obbligatoria.");
        if (storicoSchede.contains(scheda)) {
            return;
        }
        if (scheda.isAttiva() && haSchedaAttiva()) {
            throw new OperazioneNonConsentitaException("Il dispositivo ha gia' una scheda attiva.");
        }
        storicoSchede.add(scheda);
    }

    /**
     * Usato da SchedaRiparazione.ricostruisci (layer persistenza): collega una scheda caricata dal database senza il controllo sulla scheda attiva. Se lo storico contiene gia' una scheda con lo stesso idScheda, la sostituisce (stessa scheda caricata piu' volte).
     * @param scheda
     */
    void collegaScheda(SchedaRiparazione scheda) {
        Objects.requireNonNull(scheda, "La scheda e' obbligatoria.");
        if (storicoSchede.contains(scheda)) {
            return;
        }
        Integer idScheda = scheda.getIdScheda();
        if (idScheda != null) {
            for (int i = 0; i < storicoSchede.size(); i++) {
                if (idScheda.equals(storicoSchede.get(i).getIdScheda())) {
                    storicoSchede.set(i, scheda);
                    return;
                }
            }
        }
        storicoSchede.add(scheda);
    }

    /**
     * Invocato solo da InRiparazioneState; l'univocita' e' verificata dal servizio.
     * @param nuovoSeriale
     */
    void aggiornaSeriale(String nuovoSeriale) {
        Validatore.validaObbligatorio(nuovoSeriale, "seriale");
        this.seriale = nuovoSeriale.trim();
    }

    /**
     * Assegna l'identificativo generato dal database (layer persistenza).
     * @param idDispositivo
     */
    public void setIdDispositivo(Integer idDispositivo) {
        this.idDispositivo = idDispositivo;
    }

    /**
     * @return
     */
    public Integer getIdDispositivo() {
        return idDispositivo;
    }

    /**
     * @return
     */
    public String getSeriale() {
        return seriale;
    }

    /**
     * @return
     */
    public String getMarca() {
        return marca;
    }

    /**
     * @return
     */
    public String getModello() {
        return modello;
    }

    /**
     * @return
     */
    public Cliente getProprietario() {
        return proprietario;
    }

    /**
     * @return vista non modificabile delle schede del dispositivo, in ordine di inserimento
     */
    public List<SchedaRiparazione> getStoricoSchede() {
        return Collections.unmodifiableList(storicoSchede);
    }

}
