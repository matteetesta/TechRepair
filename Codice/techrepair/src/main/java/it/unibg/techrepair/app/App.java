package it.unibg.techrepair.app;

import it.unibg.techrepair.cli.MenuPrincipale;
import it.unibg.techrepair.notifica.NotificaClienteObserver;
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
import it.unibg.techrepair.servizi.ClienteService;
import it.unibg.techrepair.servizi.MagazzinoService;
import it.unibg.techrepair.servizi.PreventivoService;
import it.unibg.techrepair.servizi.SchedaService;

import java.io.PrintStream;
import java.util.Objects;
import java.util.Scanner;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Punto di ingresso e assemblaggio dei componenti dell'applicazione Tech Repair (DA-04).
 */
public class App {

    public static final String DEFAULT_DB_PATH = DatabaseManager.DEFAULT_DB_PATH;

    private static final Logger LOGGER = LogManager.getLogger(App.class);

    public static void main(String[] args) {
        LOGGER.info("Avvio applicazione Tech Repair");
        try (ContestoApplicazione contesto = creaApplicazione()) {
            contesto.getMenuPrincipale().avvia();
        } catch (RuntimeException e) {
            LOGGER.error("Errore fatale durante l'esecuzione di Tech Repair", e);
            throw e;
        }
    }

    /**
     * Assembla l'intera applicazione su database SQLite relativo predefinito e console standard.
     *
     * @return contesto applicativo chiudibile con risorse SQLite e componenti cablati
     */
    public static ContestoApplicazione creaApplicazione() {
        return creaApplicazione(DEFAULT_DB_PATH);
    }

    /**
     * Assembla l'intera applicazione su un percorso SQLite indicato e console standard.
     *
     * @param dbPath percorso relativo del file SQLite oppure {@code :memory:}
     * @return contesto applicativo chiudibile con risorse SQLite e componenti cablati
     */
    public static ContestoApplicazione creaApplicazione(String dbPath) {
        DatabaseManager dbManager = new DatabaseManager(dbPath);
        try {
            return assemblaContesto(dbManager, null, null);
        } catch (RuntimeException | Error e) {
            chiudiSilenziosamente(dbManager, e);
            throw e;
        }
    }

    /**
     * Assembla l'intera applicazione su database SQLite relativo predefinito.
     *
     * @param input sorgente di input testuale
     * @param output stream di output verso console
     * @return contesto applicativo chiudibile con risorse SQLite e componenti cablati
     */
    public static ContestoApplicazione creaApplicazione(Scanner input, PrintStream output) {
        return creaApplicazione(DEFAULT_DB_PATH, input, output);
    }

    /**
     * Assembla database SQLite, repository, osservatore notifiche, servizi e menu CLI.
     *
     * @param dbPath percorso relativo del file SQLite oppure {@code :memory:}
     * @param input sorgente di input testuale
     * @param output stream di output verso console
     * @return contesto applicativo chiudibile con risorse SQLite e componenti cablati
     */
    public static ContestoApplicazione creaApplicazione(String dbPath, Scanner input, PrintStream output) {
        Objects.requireNonNull(input, "Scanner di input obbligatorio");
        Objects.requireNonNull(output, "PrintStream di output obbligatorio");

        DatabaseManager dbManager = new DatabaseManager(dbPath);
        try {
            return assemblaContesto(dbManager, input, output);
        } catch (RuntimeException | Error e) {
            chiudiSilenziosamente(dbManager, e);
            throw e;
        }
    }

    private static void chiudiSilenziosamente(DatabaseManager dbManager, Throwable errorePrimario) {
        try {
            dbManager.close();
        } catch (RuntimeException closeEx) {
            errorePrimario.addSuppressed(closeEx);
        }
    }

    private static ContestoApplicazione assemblaContesto(DatabaseManager dbManager, Scanner input, PrintStream output) {
        ClienteRepository clienteRepo = new SqliteClienteRepository(dbManager);
        DispositivoRepository dispositivoRepo = new SqliteDispositivoRepository(dbManager);
        RicambioRepository ricambioRepo = new SqliteRicambioRepository(dbManager);
        OrdineRepository ordineRepo = new SqliteOrdineRepository(dbManager);
        SchedaRepository schedaRepo = new SqliteSchedaRepository(dbManager);

        NotificaClienteObserver osservatore = new NotificaClienteObserver();

        ClienteService clienteService = new ClienteService(clienteRepo, dispositivoRepo);
        SchedaService schedaService = new SchedaService(schedaRepo, dispositivoRepo, osservatore);
        PreventivoService preventivoService = new PreventivoService(schedaService, ricambioRepo);
        MagazzinoService magazzinoService = new MagazzinoService(ricambioRepo, ordineRepo, schedaService);

        MenuPrincipale menuPrincipale = (input != null && output != null)
                ? creaMenuPrincipale(input, output, clienteService, schedaService, preventivoService, magazzinoService)
                : new MenuPrincipale(clienteService, schedaService, preventivoService, magazzinoService);

        return new ContestoApplicazione(
                dbManager,
                clienteService,
                schedaService,
                preventivoService,
                magazzinoService,
                menuPrincipale);
    }

    /**
     * Assembla il menu principale della console a partire dai servizi applicativi.
     *
     * @param input sorgente di input testuale
     * @param output stream di output verso console
     * @param clienteService servizio gestione clienti e dispositivi
     * @param schedaService servizio gestione schede di riparazione
     * @param preventivoService servizio gestione preventivi
     * @param magazzinoService servizio gestione magazzino e ordini
     * @return menu principale pronto per l'avvio
     */
    public static MenuPrincipale creaMenuPrincipale(
            Scanner input,
            PrintStream output,
            ClienteService clienteService,
            SchedaService schedaService,
            PreventivoService preventivoService,
            MagazzinoService magazzinoService) {
        return new MenuPrincipale(
                input,
                output,
                clienteService,
                schedaService,
                preventivoService,
                magazzinoService);
    }

    /**
     * Contenitore chiudibile dei componenti assemblati di Tech Repair.
     */
    public static final class ContestoApplicazione implements AutoCloseable {

        private final DatabaseManager databaseManager;
        private final ClienteService clienteService;
        private final SchedaService schedaService;
        private final PreventivoService preventivoService;
        private final MagazzinoService magazzinoService;
        private final MenuPrincipale menuPrincipale;

        ContestoApplicazione(
                DatabaseManager databaseManager,
                ClienteService clienteService,
                SchedaService schedaService,
                PreventivoService preventivoService,
                MagazzinoService magazzinoService,
                MenuPrincipale menuPrincipale) {
            this.databaseManager = databaseManager;
            this.clienteService = clienteService;
            this.schedaService = schedaService;
            this.preventivoService = preventivoService;
            this.magazzinoService = magazzinoService;
            this.menuPrincipale = menuPrincipale;
        }

        public DatabaseManager getDatabaseManager() {
            return databaseManager;
        }

        public ClienteService getClienteService() {
            return clienteService;
        }

        public SchedaService getSchedaService() {
            return schedaService;
        }

        public PreventivoService getPreventivoService() {
            return preventivoService;
        }

        public MagazzinoService getMagazzinoService() {
            return magazzinoService;
        }

        public MenuPrincipale getMenuPrincipale() {
            return menuPrincipale;
        }

        @Override
        public void close() {
            databaseManager.close();
        }
    }
}
