package it.unibg.techrepair.servizi;

import it.unibg.techrepair.repository.ClienteRepository;
import it.unibg.techrepair.repository.DispositivoRepository;
import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.Validatore;

import java.util.Locale;
import java.util.Objects;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;


/**
 * Use case Accetta Dispositivo e Crea Scheda (anagrafica).
 * Orchestra la ricerca e la registrazione di clienti e dispositivi (sequenceAccettazione, RF-01, RF-18).
 */
public class ClienteService {

    private static final Logger LOGGER = LogManager.getLogger(ClienteService.class);

    private final ClienteRepository clienti;
    private final DispositivoRepository dispositivi;

    /**
     * @param clienti repository dei clienti
     * @param dispositivi repository dei dispositivi
     */
    public ClienteService(ClienteRepository clienti, DispositivoRepository dispositivi) {
        this.clienti = Objects.requireNonNull(clienti, "ClienteRepository obbligatorio");
        this.dispositivi = Objects.requireNonNull(dispositivi, "DispositivoRepository obbligatorio");
    }

    /**
     * Cerca un cliente per codice fiscale (ricerca case-insensitive delegata al repository).
     *
     * @param codiceFiscale codice fiscale di 16 caratteri alfanumerici
     * @return il cliente con i suoi dispositivi e le relative schede, oppure {@code null} se non registrato
     * @throws DatiNonValidiException se il codice fiscale e' assente o non ben formato
     */
    public Cliente cercaPerCodiceFiscale(String codiceFiscale) {
        String cf = codiceFiscale == null ? null : codiceFiscale.trim();
        Validatore.validaCodiceFiscale(cf);
        return clienti.trovaPerCodiceFiscale(cf);
    }

    /**
     * Registra un nuovo cliente dopo la validazione dei dati anagrafici (RF-18).
     *
     * @param nome nome del cliente
     * @param cognome cognome del cliente
     * @param codiceFiscale codice fiscale, univoco
     * @param telefono telefono (solo cifre, con eventuale '+')
     * @param email indirizzo email
     * @return il cliente persistito, con identificativo assegnato
     * @throws DatiNonValidiException se i dati non sono validi o il codice fiscale e' gia' registrato
     */
    public Cliente registraCliente(String nome, String cognome, String codiceFiscale, String telefono, String email) {
        String nomeNorm = trimSeNonNullo(nome);
        String cognomeNorm = trimSeNonNullo(cognome);
        String cfNorm = codiceFiscale == null ? null : codiceFiscale.trim().toUpperCase(Locale.ROOT);
        String telefonoNorm = trimSeNonNullo(telefono);
        String emailNorm = trimSeNonNullo(email);
        Cliente cliente = new Cliente(nomeNorm, cognomeNorm, cfNorm, telefonoNorm, emailNorm);
        if (clienti.trovaPerCodiceFiscale(cfNorm) != null) {
            throw new DatiNonValidiException("Il codice fiscale " + cfNorm + " e' gia' registrato.");
        }
        clienti.salva(cliente);
        LOGGER.info("Registrato cliente {} (id {})", cfNorm, cliente.getIdCliente());
        return cliente;
    }

    /**
     * Registra un nuovo dispositivo del cliente, verificando l'univocita' del seriale.
     *
     * @param cliente proprietario del dispositivo
     * @param seriale seriale univoco
     * @param marca marca
     * @param modello modello
     * @return il dispositivo persistito, collegato al cliente
     * @throws DatiNonValidiException se i dati non sono validi, il cliente e' assente o il seriale e' gia' registrato
     */
    public Dispositivo registraDispositivo(Cliente cliente, String seriale, String marca, String modello) {
        if (cliente == null) {
            throw new DatiNonValidiException("Il proprietario del dispositivo e' obbligatorio.");
        }
        String serialeNorm = trimSeNonNullo(seriale);
        String marcaNorm = trimSeNonNullo(marca);
        String modelloNorm = trimSeNonNullo(modello);
        Validatore.validaObbligatorio(serialeNorm, "seriale");
        Validatore.validaObbligatorio(marcaNorm, "marca");
        Validatore.validaObbligatorio(modelloNorm, "modello");
        if (Boolean.TRUE.equals(dispositivi.esisteSeriale(serialeNorm))) {
            throw new DatiNonValidiException("Il seriale " + serialeNorm + " e' gia' registrato.");
        }
        Dispositivo dispositivo = new Dispositivo(serialeNorm, marcaNorm, modelloNorm, cliente);
        dispositivi.salva(dispositivo);
        LOGGER.info("Registrato dispositivo {} per il cliente {}", serialeNorm, cliente.getCodiceFiscale());
        return dispositivo;
    }

    private static String trimSeNonNullo(String valore) {
        return valore == null ? null : valore.trim();
    }

}
