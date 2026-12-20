package it.unibg.techrepair.servizi;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.EventoScheda;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaObserver;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.persistenza.DatabaseManager;
import it.unibg.techrepair.persistenza.SqliteClienteRepository;
import it.unibg.techrepair.persistenza.SqliteDispositivoRepository;
import it.unibg.techrepair.persistenza.SqliteOrdineRepository;
import it.unibg.techrepair.persistenza.SqliteRicambioRepository;
import it.unibg.techrepair.persistenza.SqliteSchedaRepository;
import it.unibg.techrepair.repository.ClienteRepository;
import it.unibg.techrepair.repository.DispositivoRepository;
import it.unibg.techrepair.repository.OrdineRepository;
import it.unibg.techrepair.repository.RicambioRepository;
import it.unibg.techrepair.repository.SchedaRepository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Fixture di integrazione per i test dei servizi: database SQLite {@code :memory:}, repository reali,
 * servizi cablati come in {@code App} e un osservatore che registra le notifiche emesse.
 */
final class AmbienteServizi implements AutoCloseable {

    static final String CF_MARIO = "RSSMRA80A01H501U";
    static final String CF_LUCA = "VRDLCA85B12F205Z";

    final DatabaseManager db;
    final ClienteRepository clienteRepo;
    final DispositivoRepository dispositivoRepo;
    final RicambioRepository ricambioRepo;
    final OrdineRepository ordineRepo;
    final SchedaRepository schedaRepo;
    final RegistroNotifiche notifiche = new RegistroNotifiche();

    final ClienteService clienteService;
    final SchedaService schedaService;
    final PreventivoService preventivoService;
    final MagazzinoService magazzinoService;

    AmbienteServizi() {
        db = new DatabaseManager(":memory:");
        clienteRepo = new SqliteClienteRepository(db);
        dispositivoRepo = new SqliteDispositivoRepository(db);
        ricambioRepo = new SqliteRicambioRepository(db);
        ordineRepo = new SqliteOrdineRepository(db);
        schedaRepo = new SqliteSchedaRepository(db);
        clienteService = new ClienteService(clienteRepo, dispositivoRepo);
        schedaService = new SchedaService(schedaRepo, dispositivoRepo, notifiche);
        preventivoService = new PreventivoService(schedaService, ricambioRepo);
        magazzinoService = new MagazzinoService(ricambioRepo, ordineRepo, schedaService);
    }

    @Override
    public void close() {
        db.close();
    }

    Cliente mario() {
        Cliente esistente = clienteService.cercaPerCodiceFiscale(CF_MARIO);
        if (esistente != null) {
            return esistente;
        }
        return clienteService.registraCliente("Mario", "Rossi", CF_MARIO, "+393331234567", "mario.rossi@example.it");
    }

    Dispositivo dispositivo(String seriale) {
        return clienteService.registraDispositivo(mario(), seriale, "Apple", "iPhone 13");
    }

    /** Registra cliente e dispositivo e apre una scheda in ACCETTATA. */
    Integer apriScheda(String seriale) {
        return schedaService.apriScheda(dispositivo(seriale), "Schermo rotto").getIdScheda();
    }

    /** Apre una scheda e la porta in IN_DIAGNOSI. */
    Integer schedaInDiagnosi(String seriale) {
        Integer id = apriScheda(seriale);
        schedaService.avviaDiagnosi(id);
        return id;
    }

    Ricambio ricambio(String codice, String prezzo, int giacenza, Reperibilita reperibilita) {
        return magazzinoService.inserisciRicambio(
                codice, "Ricambio " + codice, QualitaRicambio.ORIGINALE, new BigDecimal(prezzo), giacenza, reperibilita);
    }

    Ricambio disponibile(String codice, String prezzo, int giacenza) {
        return ricambio(codice, prezzo, giacenza, Reperibilita.DISPONIBILE);
    }

    Ricambio esaurito(String codice, String prezzo) {
        return ricambio(codice, prezzo, 0, Reperibilita.DA_VERIFICARE);
    }

    int giacenza(String codice) {
        return ricambioRepo.trovaPerCodice(codice).getGiacenza();
    }

    Reperibilita reperibilita(String codice) {
        return ricambioRepo.trovaPerCodice(codice).getReperibilita();
    }

    /** Ricarica la scheda direttamente dal repository (senza passare dal servizio). */
    SchedaRiparazione ricarica(Integer idScheda) {
        return schedaRepo.trovaPerId(idScheda);
    }

    static BigDecimal euro(String importo) {
        return new BigDecimal(importo);
    }

    static void assertDataOdierna(LocalDate prima, LocalDate effettiva) {
        LocalDate dopo = LocalDate.now();
        assertNotNull(effettiva);
        assertFalse(effettiva.isBefore(prima), "Data " + effettiva + " precedente a " + prima);
        assertFalse(effettiva.isAfter(dopo), "Data " + effettiva + " successiva a " + dopo);
    }

    /** Osservatore di test: registra gli eventi notificati e l'id della scheda. */
    static final class RegistroNotifiche implements SchedaObserver {

        private final List<EventoScheda> eventi = new ArrayList<>();
        private final List<Integer> schede = new ArrayList<>();

        @Override
        public void aggiorna(SchedaRiparazione scheda, EventoScheda evento) {
            eventi.add(evento);
            schede.add(scheda.getIdScheda());
        }

        List<EventoScheda> eventi() {
            return eventi;
        }

        List<Integer> schede() {
            return schede;
        }
    }
}
