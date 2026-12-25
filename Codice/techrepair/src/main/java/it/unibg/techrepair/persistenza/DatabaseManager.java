package it.unibg.techrepair.persistenza;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Gestisce la connessione al database embedded SQLite, le transazioni e l'inizializzazione dello schema (AD-03, RD-01).
 * Accetta esclusivamente percorsi relativi o {@code :memory:} (RQ-06, RV-02).
 */
public final class DatabaseManager implements AutoCloseable {

    /** Percorso relativo predefinito del database locale. */
    public static final String DEFAULT_DB_PATH = "data/techrepair.db";

    private final String jdbcUrl;
    private final boolean inMemory;
    private Connection sharedConnection;
    private List<Runnable> activePostCommitActions;

    /**
     * Operazione SQL in sola lettura eseguita sulla connessione gestita.
     *
     * @param <T> tipo del risultato
     */
    @FunctionalInterface
    interface SqlReadWork<T> {
        T execute(Connection conn) throws SQLException;
    }

    /**
     * Operazione SQL transazionale con supporto per azioni post-commit (es. assegnazione ID generati).
     */
    @FunctionalInterface
    interface SqlTransactionWork {
        void execute(Connection conn, List<Runnable> postCommitActions) throws SQLException;
    }

    /**
     * Crea il gestore sul percorso relativo predefinito {@value #DEFAULT_DB_PATH}.
     */
    public DatabaseManager() {
        this(DEFAULT_DB_PATH);
    }

    /**
     * Crea il gestore su un percorso relativo o {@code :memory:}.
     *
     * @param relativePathOrMemory percorso relativo del file SQLite oppure {@code :memory:}
     */
    public DatabaseManager(String relativePathOrMemory) {
        validaPercorsoNonVuoto(relativePathOrMemory);
        if (":memory:".equals(relativePathOrMemory)) {
            this.jdbcUrl = "jdbc:sqlite::memory:";
            this.inMemory = true;
        } else {
            Path path = validaEPuliziaPercorsoRelativo(relativePathOrMemory);
            creaCartellaPadre(path.getParent());
            this.jdbcUrl = "jdbc:sqlite:" + path.toString().replace('\\', '/');
            this.inMemory = false;
        }
        inizializzaConnessioneESchema();
    }

    private static void validaPercorsoNonVuoto(String percorso) {
        Objects.requireNonNull(percorso, "Percorso database obbligatorio");
        if (percorso.isBlank() || !percorso.equals(percorso.trim())) {
            throw new IllegalArgumentException("Il percorso del database non puo' essere vuoto o avere spazi esterni");
        }
    }

    private static Path validaEPuliziaPercorsoRelativo(String percorso) {
        if (haPrefissoNonRelativoOUri(percorso)) {
            throw new IllegalArgumentException("Il percorso del database deve essere relativo: " + percorso);
        }
        Path path = Paths.get(percorso);
        Path normalized = path.normalize();
        if (path.isAbsolute() || path.getRoot() != null || normalized.startsWith("..") || normalized.toString().isEmpty()) {
            throw new IllegalArgumentException(
                    "Il percorso del database deve essere relativo e interno alla directory di lavoro: " + percorso);
        }
        validaNessunSymlinkEsterno(normalized);
        return normalized;
    }

    private static boolean haPrefissoNonRelativoOUri(String percorso) {
        return percorso.startsWith("/")
                || percorso.startsWith("\\")
                || percorso.startsWith(":")
                || percorso.startsWith("file:")
                || percorso.contains("?")
                || percorso.contains("#")
                || percorso.matches("^[A-Za-z]:.*");
    }

    private static void validaNessunSymlinkEsterno(Path normalized) {
        try {
            Path baseReale = Paths.get("").toAbsolutePath().toRealPath();
            Path candidato = baseReale.resolve(normalized);
            Path esistente = trovaAntenatoEsistente(candidato);
            if (esistente != null && !esistente.toRealPath().startsWith(baseReale)) {
                throw new IllegalArgumentException(
                        "Il percorso del database esce dalla directory di lavoro tramite link simbolico: " + normalized);
            }
        } catch (IOException e) {
            throw new PersistenzaException("Impossibile verificare il percorso del database: " + normalized, e);
        }
    }

    private static Path trovaAntenatoEsistente(Path path) {
        Path corrente = path;
        while (corrente != null && !Files.exists(corrente)) {
            corrente = corrente.getParent();
        }
        return corrente;
    }

    private static void creaCartellaPadre(Path parent) {
        if (parent == null) {
            return;
        }
        try {
            Files.createDirectories(parent);
        } catch (IOException e) {
            throw new PersistenzaException("Impossibile creare la cartella del database: " + parent, e);
        }
    }

    /**
     * Restituisce una connessione attiva con vincoli di chiave esterna abilitati.
     *
     * @return connessione JDBC
     * @throws SQLException in caso di errore di apertura
     */
    public synchronized Connection getConnection() throws SQLException {
        return openOrReuseConnection();
    }

    /**
     * Esegue un'operazione di lettura sincronizzata sulla connessione condivisa.
     */
    synchronized <T> T eseguiInLettura(String contestoErrore, SqlReadWork<T> work) {
        try {
            Connection conn = openOrReuseConnection();
            return work.execute(conn);
        } catch (SQLException e) {
            throw new PersistenzaException(contestoErrore, e);
        }
    }

    /**
     * Esegue un'operazione atomica in una singola transazione JDBC sincronizzata.
     * Le {@code postCommitActions} (es. impostazione degli ID generati sugli oggetti di dominio)
     * vengono eseguite esclusivamente dopo il {@code commit()} riuscito.
     */
    synchronized void eseguiInTransazione(String contestoErrore, SqlTransactionWork work) {
        try {
            Connection conn = openOrReuseConnection();
            boolean ownTransaction = conn.getAutoCommit();
            List<Runnable> targetActions = iniziaTransazione(conn, ownTransaction);
            int actionsBefore = targetActions.size();
            Savepoint savepoint = ownTransaction ? null : conn.setSavepoint();
            boolean committed = false;
            Throwable primaryFailure = null;
            try {
                try {
                    work.execute(conn, targetActions);
                    if (ownTransaction) {
                        conn.commit();
                        committed = true;
                    } else {
                        rilasciaSavepoint(conn, savepoint);
                    }
                } catch (SQLException | RuntimeException | Error e) {
                    primaryFailure = e;
                    gestisciFallimentoTransazione(conn, ownTransaction, savepoint, targetActions, actionsBefore, e);
                    throw e;
                } finally {
                    ripristinaAutoCommit(conn, ownTransaction, primaryFailure);
                }
            } catch (SQLException | RuntimeException | Error e) {
                primaryFailure = e;
                throw e;
            } finally {
                if (committed) {
                    eseguiAzioniPostCommitPreservandoErrore(primaryFailure);
                }
            }
        } catch (SQLException e) {
            throw new PersistenzaException(contestoErrore, e);
        }
    }

    private void eseguiAzioniPostCommitPreservandoErrore(Throwable errorePrecedente) {
        try {
            eseguiAzioniPostCommit();
        } catch (RuntimeException callbackEx) {
            if (errorePrecedente != null) {
                errorePrecedente.addSuppressed(callbackEx);
            } else {
                throw callbackEx;
            }
        }
    }

    private List<Runnable> iniziaTransazione(Connection conn, boolean ownTransaction) throws SQLException {
        if (ownTransaction) {
            conn.setAutoCommit(false);
            activePostCommitActions = new ArrayList<>();
        }
        return activePostCommitActions != null ? activePostCommitActions : new ArrayList<>();
    }

    private static void rilasciaSavepoint(Connection conn, Savepoint savepoint) throws SQLException {
        if (savepoint != null) {
            conn.releaseSavepoint(savepoint);
        }
    }

    private void gestisciFallimentoTransazione(
            Connection conn,
            boolean ownTransaction,
            Savepoint savepoint,
            List<Runnable> targetActions,
            int actionsBefore,
            Throwable errore) {
        if (ownTransaction) {
            activePostCommitActions = null;
            try {
                conn.rollback();
            } catch (SQLException rollbackEx) {
                errore.addSuppressed(rollbackEx);
            }
            return;
        }
        troncaAzioni(targetActions, actionsBefore);
        if (savepoint != null) {
            try {
                conn.rollback(savepoint);
            } catch (SQLException rollbackEx) {
                errore.addSuppressed(rollbackEx);
            }
        }
    }

    private static void troncaAzioni(List<Runnable> actions, int size) {
        while (actions.size() > size) {
            actions.remove(actions.size() - 1);
        }
    }

    private static void ripristinaAutoCommit(Connection conn, boolean ownTransaction, Throwable primaryFailure)
            throws SQLException {
        if (!ownTransaction) {
            return;
        }
        try {
            conn.setAutoCommit(true);
        } catch (SQLException autoCommitEx) {
            if (primaryFailure != null) {
                primaryFailure.addSuppressed(autoCommitEx);
            } else {
                throw autoCommitEx;
            }
        }
    }

    private void eseguiAzioniPostCommit() {
        List<Runnable> toRun = activePostCommitActions;
        activePostCommitActions = null;
        if (toRun == null) {
            return;
        }
        RuntimeException primaEccezione = null;
        for (Runnable action : toRun) {
            try {
                action.run();
            } catch (RuntimeException e) {
                if (primaEccezione == null) {
                    primaEccezione = e;
                } else {
                    primaEccezione.addSuppressed(e);
                }
            }
        }
        if (primaEccezione != null) {
            throw primaEccezione;
        }
    }

    private void inizializzaConnessioneESchema() {
        try {
            openOrReuseConnection();
        } catch (SQLException e) {
            throw new PersistenzaException("Errore durante l'inizializzazione dello schema SQLite", e);
        }
    }

    private Connection openOrReuseConnection() throws SQLException {
        if (sharedConnection == null || sharedConnection.isClosed()) {
            Connection conn = DriverManager.getConnection(jdbcUrl);
            try {
                try (Statement st = conn.createStatement()) {
                    st.execute("PRAGMA foreign_keys = ON");
                    st.execute("PRAGMA busy_timeout = 5000");
                }
                creaSchema(conn);
                sharedConnection = conn;
            } catch (SQLException e) {
                try {
                    conn.close();
                } catch (SQLException closeEx) {
                    e.addSuppressed(closeEx);
                }
                throw e;
            }
        }
        return sharedConnection;
    }

    private void creaSchema(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS cliente (
                        id_cliente INTEGER PRIMARY KEY AUTOINCREMENT,
                        nome TEXT NOT NULL,
                        cognome TEXT NOT NULL,
                        codice_fiscale TEXT NOT NULL UNIQUE COLLATE NOCASE,
                        telefono TEXT NOT NULL,
                        email TEXT NOT NULL
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS dispositivo (
                        id_dispositivo INTEGER PRIMARY KEY AUTOINCREMENT,
                        seriale TEXT NOT NULL UNIQUE,
                        marca TEXT NOT NULL,
                        modello TEXT NOT NULL,
                        id_cliente INTEGER NOT NULL REFERENCES cliente(id_cliente)
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS ricambio (
                        codice_ricambio TEXT PRIMARY KEY,
                        nome TEXT NOT NULL,
                        qualita TEXT NOT NULL CHECK (qualita IN ('ORIGINALE', 'COMPATIBILE')),
                        prezzo_centesimi INTEGER NOT NULL CHECK (prezzo_centesimi > 0),
                        giacenza INTEGER NOT NULL CHECK (giacenza >= 0),
                        reperibilita TEXT NOT NULL CHECK (reperibilita IN ('DISPONIBILE', 'DA_VERIFICARE', 'ORDINABILE', 'FUORI_PRODUZIONE')),
                        CHECK ((giacenza > 0 AND reperibilita = 'DISPONIBILE') OR (giacenza = 0 AND reperibilita <> 'DISPONIBILE'))
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS scheda_riparazione (
                        id_scheda INTEGER PRIMARY KEY AUTOINCREMENT,
                        id_dispositivo INTEGER NOT NULL REFERENCES dispositivo(id_dispositivo),
                        data_ingresso TEXT NOT NULL,
                        data_chiusura TEXT,
                        guasto_dichiarato TEXT NOT NULL,
                        diagnosi_tecnica TEXT,
                        stato_corrente TEXT NOT NULL CHECK (stato_corrente IN (
                            'ACCETTATA', 'IN_DIAGNOSI', 'IN_VERIFICA_MAGAZZINO',
                            'IN_ATTESA_APPROVAZIONE', 'IN_ATTESA_RICAMBI', 'IN_RIPARAZIONE',
                            'RIPARATA', 'ANNULLATA', 'NON_RIPARABILE', 'CHIUSA'))
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS cambio_stato (
                        id_cambio INTEGER PRIMARY KEY AUTOINCREMENT,
                        id_scheda INTEGER NOT NULL REFERENCES scheda_riparazione(id_scheda) ON DELETE CASCADE,
                        stato TEXT NOT NULL CHECK (stato IN (
                            'ACCETTATA', 'IN_DIAGNOSI', 'IN_VERIFICA_MAGAZZINO',
                            'IN_ATTESA_APPROVAZIONE', 'IN_ATTESA_RICAMBI', 'IN_RIPARAZIONE',
                            'RIPARATA', 'ANNULLATA', 'NON_RIPARABILE', 'CHIUSA')),
                        data_cambio TEXT NOT NULL
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS pagamento (
                        id_pagamento INTEGER PRIMARY KEY AUTOINCREMENT,
                        id_scheda INTEGER NOT NULL REFERENCES scheda_riparazione(id_scheda) ON DELETE CASCADE,
                        importo_centesimi INTEGER NOT NULL,
                        tipo TEXT NOT NULL CHECK (tipo IN ('DIAGNOSI_INIZIALE', 'SALDO_FINALE', 'RIMBORSO')),
                        data_pagamento TEXT NOT NULL
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS preventivo (
                        id_preventivo INTEGER PRIMARY KEY AUTOINCREMENT,
                        id_scheda INTEGER NOT NULL UNIQUE REFERENCES scheda_riparazione(id_scheda) ON DELETE CASCADE,
                        stato_preventivo TEXT NOT NULL CHECK (stato_preventivo IN ('BOZZA', 'INVIATO', 'APPROVATO', 'RIFIUTATO')),
                        data_invio TEXT,
                        data_decisione TEXT,
                        costo_manodopera_centesimi INTEGER NOT NULL CHECK (costo_manodopera_centesimi >= 0)
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS voce_ricambio (
                        id_preventivo INTEGER NOT NULL REFERENCES preventivo(id_preventivo) ON DELETE CASCADE,
                        codice_ricambio TEXT NOT NULL REFERENCES ricambio(codice_ricambio),
                        stato TEXT NOT NULL CHECK (stato IN ('IMPEGNATO', 'DA_ORDINARE')),
                        PRIMARY KEY (id_preventivo, codice_ricambio)
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS ordine_acquisto (
                        id_ordine INTEGER PRIMARY KEY AUTOINCREMENT,
                        id_scheda INTEGER NOT NULL UNIQUE REFERENCES scheda_riparazione(id_scheda) ON DELETE CASCADE,
                        data_ordine TEXT NOT NULL,
                        data_ricezione TEXT,
                        stato_ordine TEXT NOT NULL CHECK (stato_ordine IN ('IN_CORSO', 'RICEVUTO'))
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS ordine_ricambio (
                        id_ordine INTEGER NOT NULL REFERENCES ordine_acquisto(id_ordine) ON DELETE CASCADE,
                        codice_ricambio TEXT NOT NULL REFERENCES ricambio(codice_ricambio),
                        PRIMARY KEY (id_ordine, codice_ricambio)
                    )""");
            creaIndici(st);
        }
    }

    private static void creaIndici(Statement st) throws SQLException {
        st.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS idx_scheda_attiva_unica
                ON scheda_riparazione(id_dispositivo)
                WHERE stato_corrente <> 'CHIUSA'""");
        st.execute("CREATE INDEX IF NOT EXISTS idx_dispositivo_cliente ON dispositivo(id_cliente)");
        st.execute("CREATE INDEX IF NOT EXISTS idx_scheda_dispositivo ON scheda_riparazione(id_dispositivo)");
        st.execute("CREATE INDEX IF NOT EXISTS idx_scheda_stato ON scheda_riparazione(stato_corrente)");
        st.execute("CREATE INDEX IF NOT EXISTS idx_cambio_scheda ON cambio_stato(id_scheda)");
        st.execute("CREATE INDEX IF NOT EXISTS idx_pagamento_scheda ON pagamento(id_scheda)");
    }

    boolean isInMemory() {
        return inMemory;
    }

    @Override
    public synchronized void close() {
        if (sharedConnection != null) {
            try {
                if (!sharedConnection.isClosed()) {
                    sharedConnection.close();
                }
            } catch (SQLException e) {
                throw new PersistenzaException("Errore durante la chiusura della connessione SQLite", e);
            } finally {
                sharedConnection = null;
                activePostCommitActions = null;
            }
        }
    }
}
