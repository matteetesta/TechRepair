package it.unibg.techrepair.dominio;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 *
 */
public class Cliente {

    /**
     * Default constructor
     */
    public Cliente() {
    }

    /**
     *
     */
    private Integer idCliente;

    /**
     *
     */
    private String nome;

    /**
     *
     */
    private String cognome;

    /**
     *
     */
    private String codiceFiscale;

    /**
     *
     */
    private String telefono;

    /**
     *
     */
    private String email;

    /**
     *
     */
    private Set<Dispositivo> dispositivi = new LinkedHashSet<>();

    /**
     * Valida i dati anagrafici con Validatore (RF-18); l'univocita' del codice fiscale e' verificata dal repository.
     * @param nome
     * @param cognome
     * @param codiceFiscale
     * @param telefono
     * @param email
     */
    public Cliente(String nome, String cognome, String codiceFiscale, String telefono, String email) {
        Validatore.validaObbligatorio(nome, "nome");
        Validatore.validaObbligatorio(cognome, "cognome");
        Validatore.validaCodiceFiscale(codiceFiscale);
        Validatore.validaTelefono(telefono);
        Validatore.validaEmail(email);
        this.nome = nome;
        this.cognome = cognome;
        this.codiceFiscale = codiceFiscale;
        this.telefono = telefono;
        this.email = email;
    }

    /**
     * Invocato solo dal costruttore di Dispositivo.
     * @param dispositivo
     */
    void aggiungiDispositivo(Dispositivo dispositivo) {
        dispositivi.add(dispositivo);
    }

    /**
     * Assegna l'identificativo generato dal database (layer persistenza).
     * @param idCliente
     */
    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    /**
     * @return
     */
    public Integer getIdCliente() {
        return idCliente;
    }

    /**
     * @return
     */
    public String getNome() {
        return nome;
    }

    /**
     * @return
     */
    public String getCognome() {
        return cognome;
    }

    /**
     * @return
     */
    public String getCodiceFiscale() {
        return codiceFiscale;
    }

    /**
     * @return
     */
    public String getTelefono() {
        return telefono;
    }

    /**
     * @return
     */
    public String getEmail() {
        return email;
    }

    /**
     * @return vista non modificabile dei dispositivi del cliente
     */
    public Set<Dispositivo> getDispositivi() {
        return Collections.unmodifiableSet(dispositivi);
    }

}
