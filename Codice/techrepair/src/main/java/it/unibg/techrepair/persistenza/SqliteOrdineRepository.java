package it.unibg.techrepair.persistenza;

import it.unibg.techrepair.dominio.OrdineAcquisto;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoOrdine;
import it.unibg.techrepair.repository.OrdineRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Implementazione SQLite di {@link OrdineRepository}.
 */
public class SqliteOrdineRepository implements OrdineRepository {

    private final DatabaseManager dbManager;

    /**
     * Crea il repository degli ordini collegato al gestore SQLite.
     *
     * @param dbManager gestore connessioni SQLite
     */
    public SqliteOrdineRepository(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager obbligatorio");
    }

    @Override
    public void salva(OrdineAcquisto ordine) {
        Objects.requireNonNull(ordine, "Ordine obbligatorio");
        SchedaRiparazione scheda = Objects.requireNonNull(ordine.getSchedaAssociata(), "Scheda associata obbligatoria");
        if (scheda.getIdScheda() == null) {
            throw new PersistenzaException("La scheda associata deve essere salvata prima dell'ordine");
        }
        dbManager.eseguiInTransazione(
                "Errore durante il salvataggio dell'ordine",
                (conn, postCommit) -> upsertOrdine(conn, ordine, scheda.getIdScheda(), postCommit));
    }

    @Override
    public OrdineAcquisto trovaPerId(Integer idOrdine) {
        if (idOrdine == null) {
            return null;
        }
        return trovaSingolo(
                "SELECT id_ordine, id_scheda, data_ordine, data_ricezione, stato_ordine FROM ordine_acquisto WHERE id_ordine = ?",
                idOrdine);
    }

    @Override
    public OrdineAcquisto trovaPerScheda(Integer idScheda) {
        if (idScheda == null) {
            return null;
        }
        return trovaSingolo(
                "SELECT id_ordine, id_scheda, data_ordine, data_ricezione, stato_ordine FROM ordine_acquisto WHERE id_scheda = ?",
                idScheda);
    }

    private OrdineAcquisto trovaSingolo(String sql, int paramId) {
        return dbManager.eseguiInLettura("Errore durante il caricamento dell'ordine", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, paramId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    int idOrdine = rs.getInt("id_ordine");
                    int idScheda = rs.getInt("id_scheda");
                    LocalDate dataOrdine = LocalDate.parse(rs.getString("data_ordine"));
                    String rawRicezione = rs.getString("data_ricezione");
                    LocalDate dataRicezione = rawRicezione != null ? LocalDate.parse(rawRicezione) : null;
                    StatoOrdine stato = StatoOrdine.valueOf(rs.getString("stato_ordine"));
                    Set<Ricambio> ricambi = caricaRicambiOrdine(conn, idOrdine);
                    SchedaRiparazione scheda = SqliteSchedaRepository.trovaPerIdSuConnessione(conn, idScheda);
                    return OrdineAcquisto.ricostruisci(idOrdine, scheda, ricambi, dataOrdine, dataRicezione, stato);
                }
            }
        });
    }

    static int upsertOrdine(
            Connection conn,
            OrdineAcquisto ordine,
            int idScheda,
            List<Runnable> postCommitActions) throws SQLException {
        int idOrdine;
        if (ordine.getIdOrdine() == null) {
            String ins = "INSERT INTO ordine_acquisto (id_scheda, data_ordine, data_ricezione, stato_ordine) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idScheda);
                ps.setString(2, ordine.getDataOrdine().toString());
                ps.setString(3, ordine.getDataRicezione() != null ? ordine.getDataRicezione().toString() : null);
                ps.setString(4, ordine.getStatoOrdine().name());
                ps.executeUpdate();
                idOrdine = JdbcHelper.lastGeneratedId(ps);
                postCommitActions.add(() -> ordine.setIdOrdine(idOrdine));
            }
        } else {
            idOrdine = ordine.getIdOrdine();
            String upd = "UPDATE ordine_acquisto SET id_scheda = ?, data_ordine = ?, data_ricezione = ?, stato_ordine = ? WHERE id_ordine = ?";
            try (PreparedStatement ps = conn.prepareStatement(upd)) {
                ps.setInt(1, idScheda);
                ps.setString(2, ordine.getDataOrdine().toString());
                ps.setString(3, ordine.getDataRicezione() != null ? ordine.getDataRicezione().toString() : null);
                ps.setString(4, ordine.getStatoOrdine().name());
                ps.setInt(5, idOrdine);
                int updated = ps.executeUpdate();
                if (updated == 0) {
                    throw new PersistenzaException("Ordine di acquisto non trovato con id " + idOrdine);
                }
            }
        }
        try (PreparedStatement del = conn.prepareStatement("DELETE FROM ordine_ricambio WHERE id_ordine = ?")) {
            del.setInt(1, idOrdine);
            del.executeUpdate();
        }
        String insItem = "INSERT INTO ordine_ricambio (id_ordine, codice_ricambio) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insItem)) {
            for (Ricambio r : ordine.getRicambiOrdinati()) {
                ps.setInt(1, idOrdine);
                ps.setString(2, r.getCodiceRicambio());
                ps.executeUpdate();
            }
        }
        return idOrdine;
    }

    static Set<Ricambio> caricaRicambiOrdine(Connection conn, int idOrdine) throws SQLException {
        String sql = """
                SELECT r.codice_ricambio, r.nome, r.qualita, r.prezzo_centesimi, r.giacenza, r.reperibilita
                FROM ordine_ricambio oir
                JOIN ricambio r ON r.codice_ricambio = oir.codice_ricambio
                WHERE oir.id_ordine = ?
                ORDER BY r.codice_ricambio
                """;
        Set<Ricambio> ricambi = new LinkedHashSet<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idOrdine);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ricambi.add(JdbcHelper.mapRicambio(rs));
                }
            }
        }
        return ricambi;
    }
}
