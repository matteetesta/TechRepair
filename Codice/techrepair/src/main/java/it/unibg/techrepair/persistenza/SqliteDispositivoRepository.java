package it.unibg.techrepair.persistenza;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.repository.DispositivoRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Objects;

/**
 * Implementazione SQLite di {@link DispositivoRepository}.
 */
public class SqliteDispositivoRepository implements DispositivoRepository {

    private final DatabaseManager dbManager;

    /**
     * Crea il repository collegato al gestore SQLite.
     *
     * @param dbManager gestore connessioni SQLite
     */
    public SqliteDispositivoRepository(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager obbligatorio");
    }

    @Override
    public void salva(Dispositivo dispositivo) {
        Objects.requireNonNull(dispositivo, "Dispositivo obbligatorio");
        Objects.requireNonNull(dispositivo.getProprietario(), "Proprietario obbligatorio");
        dbManager.eseguiInTransazione(
                "Errore durante il salvataggio del dispositivo " + dispositivo.getSeriale(),
                (conn, postCommit) -> JdbcHelper.saveOrUpdateDispositivo(conn, dispositivo, postCommit));
    }

    @Override
    public Dispositivo trovaPerSeriale(String seriale) {
        if (seriale == null) {
            return null;
        }
        String sql = """
                SELECT d.id_dispositivo, d.seriale, d.marca, d.modello,
                       c.id_cliente, c.nome, c.cognome, c.codice_fiscale, c.telefono, c.email
                FROM dispositivo d
                JOIN cliente c ON c.id_cliente = d.id_cliente
                WHERE d.seriale = ?
                """;
        return dbManager.eseguiInLettura("Errore durante la ricerca del dispositivo per seriale", conn -> {
            Dispositivo dispositivo;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, seriale.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    Cliente proprietario = JdbcHelper.mapCliente(rs);
                    dispositivo = JdbcHelper.mapDispositivo(rs, proprietario);
                }
            }
            SqliteSchedaRepository.caricaPerDispositivo(conn, dispositivo);
            return dispositivo;
        });
    }

    @Override
    public Boolean esisteSeriale(String seriale) {
        if (seriale == null) {
            return Boolean.FALSE;
        }
        String sql = "SELECT 1 FROM dispositivo WHERE seriale = ? LIMIT 1";
        return dbManager.eseguiInLettura("Errore durante il controllo di esistenza del seriale", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, seriale.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }
}
