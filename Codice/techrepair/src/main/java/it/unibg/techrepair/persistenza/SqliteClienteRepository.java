package it.unibg.techrepair.persistenza;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.repository.ClienteRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Implementazione SQLite di {@link ClienteRepository}.
 */
public class SqliteClienteRepository implements ClienteRepository {

    private final DatabaseManager dbManager;

    /**
     * Crea il repository collegato al gestore SQLite.
     *
     * @param dbManager gestore connessioni SQLite
     */
    public SqliteClienteRepository(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager obbligatorio");
    }

    @Override
    public void salva(Cliente cliente) {
        Objects.requireNonNull(cliente, "Cliente obbligatorio");
        dbManager.eseguiInTransazione(
                "Errore durante il salvataggio del cliente " + cliente.getCodiceFiscale(),
                (conn, postCommit) -> JdbcHelper.saveOrUpdateCliente(conn, cliente, postCommit));
    }

    @Override
    public Cliente trovaPerCodiceFiscale(String codiceFiscale) {
        if (codiceFiscale == null) {
            return null;
        }
        String sql = "SELECT id_cliente, nome, cognome, codice_fiscale, telefono, email "
                + "FROM cliente WHERE codice_fiscale = ? COLLATE NOCASE";
        return dbManager.eseguiInLettura("Errore durante la ricerca del cliente per codice fiscale", conn -> {
            Cliente cliente;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, codiceFiscale.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    cliente = JdbcHelper.mapCliente(rs);
                }
            }
            caricaDispositiviESchede(conn, cliente);
            return cliente;
        });
    }

    private static void caricaDispositiviESchede(Connection conn, Cliente cliente) throws SQLException {
        String sql = """
                SELECT id_dispositivo, seriale, marca, modello
                FROM dispositivo
                WHERE id_cliente = ?
                ORDER BY id_dispositivo
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cliente.getIdCliente());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Dispositivo dispositivo = JdbcHelper.mapDispositivo(rs, cliente);
                    SqliteSchedaRepository.caricaPerDispositivo(conn, dispositivo);
                }
            }
        }
    }
}
