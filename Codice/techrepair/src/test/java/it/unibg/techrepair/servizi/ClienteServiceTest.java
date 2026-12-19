package it.unibg.techrepair.servizi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.DatiNonValidiException;
import it.unibg.techrepair.dominio.Dispositivo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test di integrazione di {@link ClienteService} su SQLite {@code :memory:} (sequenceAccettazione, RF-01, RF-18).
 */
public class ClienteServiceTest {

    private AmbienteServizi amb;
    private ClienteService servizio;

    @BeforeEach
    void setUp() {
        amb = new AmbienteServizi();
        servizio = amb.clienteService;
    }

    @AfterEach
    void tearDown() {
        amb.close();
    }

    @Test
    void costruttoreRifiutaRepositoryNulli() {
        assertThrows(NullPointerException.class, () -> new ClienteService(null, amb.dispositivoRepo));
        assertThrows(NullPointerException.class, () -> new ClienteService(amb.clienteRepo, null));
    }

    @Test
    void registraClientePersisteEPermetteLaRicercaPerCodiceFiscale() {
        Cliente registrato = servizio.registraCliente("Mario", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "mario@example.it");

        assertNotNull(registrato.getIdCliente());
        Cliente trovato = servizio.cercaPerCodiceFiscale(AmbienteServizi.CF_MARIO.toLowerCase());
        assertNotNull(trovato, "La ricerca per codice fiscale deve ignorare maiuscole/minuscole");
        assertEquals(registrato.getIdCliente(), trovato.getIdCliente());
        assertEquals("Rossi", trovato.getCognome());
        assertEquals("mario@example.it", trovato.getEmail());
    }

    @Test
    void cercaPerCodiceFiscaleRestituisceNullSeIlClienteNonEsiste() {
        assertNull(servizio.cercaPerCodiceFiscale(AmbienteServizi.CF_LUCA));
    }

    @Test
    void cercaPerCodiceFiscaleRifiutaCodiciMalformati() {
        assertThrows(DatiNonValidiException.class, () -> servizio.cercaPerCodiceFiscale(null));
        assertThrows(DatiNonValidiException.class, () -> servizio.cercaPerCodiceFiscale("  "));
        assertThrows(DatiNonValidiException.class, () -> servizio.cercaPerCodiceFiscale("ABC123"));
    }

    @Test
    void registraClienteRifiutaCodiceFiscaleDuplicato() {
        servizio.registraCliente("Mario", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "mario@example.it");

        DatiNonValidiException e = assertThrows(DatiNonValidiException.class,
                () -> servizio.registraCliente("Marco", "Bianchi", AmbienteServizi.CF_MARIO.toLowerCase(), "3339999999", "marco@example.it"));
        assertTrue(e.getMessage().contains("gia' registrato"));
        assertEquals("Mario", servizio.cercaPerCodiceFiscale(AmbienteServizi.CF_MARIO).getNome());
    }

    @Test
    void registraClienteRifiutaDatiNonValidiSenzaPersistere() {
        assertThrows(DatiNonValidiException.class,
                () -> servizio.registraCliente("", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "mario@example.it"));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.registraCliente("Mario", "Rossi", AmbienteServizi.CF_MARIO, "333-123", "mario@example.it"));
        assertThrows(DatiNonValidiException.class,
                () -> servizio.registraCliente("Mario", "Rossi", AmbienteServizi.CF_MARIO, "3331234567", "mario.example.it"));

        assertNull(servizio.cercaPerCodiceFiscale(AmbienteServizi.CF_MARIO));
    }

    @Test
    void registraDispositivoPersisteECollegaAlCliente() {
        Cliente mario = amb.mario();

        Dispositivo dispositivo = servizio.registraDispositivo(mario, "SN-001", "Samsung", "Galaxy S23");

        assertNotNull(dispositivo.getIdDispositivo());
        assertTrue(mario.getDispositivi().contains(dispositivo));
        assertTrue(amb.dispositivoRepo.esisteSeriale("SN-001"));
        Dispositivo ricaricato = amb.dispositivoRepo.trovaPerSeriale("SN-001");
        assertEquals("Galaxy S23", ricaricato.getModello());
        assertEquals(AmbienteServizi.CF_MARIO, ricaricato.getProprietario().getCodiceFiscale());
        assertEquals(1, servizio.cercaPerCodiceFiscale(AmbienteServizi.CF_MARIO).getDispositivi().size());
    }

    @Test
    void registraDispositivoRifiutaSerialeDuplicato() {
        Cliente mario = amb.mario();
        servizio.registraDispositivo(mario, "SN-001", "Samsung", "Galaxy S23");
        Cliente luca = servizio.registraCliente("Luca", "Verdi", AmbienteServizi.CF_LUCA, "3471112233", "luca@example.it");

        DatiNonValidiException e = assertThrows(DatiNonValidiException.class,
                () -> servizio.registraDispositivo(luca, "SN-001", "Apple", "iPhone 15"));
        assertTrue(e.getMessage().contains("SN-001"));
        assertEquals(AmbienteServizi.CF_MARIO, amb.dispositivoRepo.trovaPerSeriale("SN-001").getProprietario().getCodiceFiscale());
    }

    @Test
    void registraDispositivoRifiutaDatiMancanti() {
        Cliente mario = amb.mario();

        assertThrows(DatiNonValidiException.class, () -> servizio.registraDispositivo(null, "SN-001", "Apple", "iPhone"));
        assertThrows(DatiNonValidiException.class, () -> servizio.registraDispositivo(mario, " ", "Apple", "iPhone"));
        assertThrows(DatiNonValidiException.class, () -> servizio.registraDispositivo(mario, "SN-001", null, "iPhone"));
        assertThrows(DatiNonValidiException.class, () -> servizio.registraDispositivo(mario, "SN-001", "Apple", ""));

        assertFalse(amb.dispositivoRepo.esisteSeriale("SN-001"));
    }
}
