package it.unibg.techrepair.persistenza;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * Utility package-private condivise tra i repository SQLite per mapping e salvataggi.
 */
final class JdbcHelper {

    private JdbcHelper() {
    }

    static long toCents(BigDecimal importo) {
        return importo.movePointRight(2).longValueExact();
    }

    static BigDecimal fromCents(long centesimi) {
        return BigDecimal.valueOf(centesimi, 2);
    }

    static Ricambio mapRicambio(ResultSet rs) throws SQLException {
        return new Ricambio(
                rs.getString("codice_ricambio"),
                rs.getString("nome"),
                QualitaRicambio.valueOf(rs.getString("qualita")),
                fromCents(rs.getLong("prezzo_centesimi")),
                rs.getInt("giacenza"),
                Reperibilita.valueOf(rs.getString("reperibilita")));
    }

    static void upsertRicambio(Connection conn, Ricambio ricambio) throws SQLException {
        String sql = """
                INSERT INTO ricambio (codice_ricambio, nome, qualita, prezzo_centesimi, giacenza, reperibilita)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(codice_ricambio) DO UPDATE SET
                    nome = excluded.nome,
                    qualita = excluded.qualita,
                    prezzo_centesimi = excluded.prezzo_centesimi,
                    giacenza = excluded.giacenza,
                    reperibilita = excluded.reperibilita
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ricambio.getCodiceRicambio());
            ps.setString(2, ricambio.getNome());
            ps.setString(3, ricambio.getQualita().name());
            ps.setLong(4, toCents(ricambio.getPrezzoUnitario()));
            ps.setInt(5, ricambio.getGiacenza());
            ps.setString(6, ricambio.getReperibilita().name());
            ps.executeUpdate();
        }
    }

    /**
     * Inserisce il ricambio solo se non ancora presente a catalogo, senza sovrascrivere giacenze/reperibilita' correnti.
     */
    static void insertRicambioIfAbsent(Connection conn, Ricambio ricambio) throws SQLException {
        String sql = """
                INSERT INTO ricambio (codice_ricambio, nome, qualita, prezzo_centesimi, giacenza, reperibilita)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(codice_ricambio) DO NOTHING
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ricambio.getCodiceRicambio());
            ps.setString(2, ricambio.getNome());
            ps.setString(3, ricambio.getQualita().name());
            ps.setLong(4, toCents(ricambio.getPrezzoUnitario()));
            ps.setInt(5, ricambio.getGiacenza());
            ps.setString(6, ricambio.getReperibilita().name());
            ps.executeUpdate();
        }
    }

    static Cliente mapCliente(ResultSet rs) throws SQLException {
        Cliente cliente = new Cliente(
                rs.getString("nome"),
                rs.getString("cognome"),
                rs.getString("codice_fiscale"),
                rs.getString("telefono"),
                rs.getString("email"));
        cliente.setIdCliente(rs.getInt("id_cliente"));
        return cliente;
    }

    static Dispositivo mapDispositivo(ResultSet rs, Cliente proprietario) throws SQLException {
        Dispositivo dispositivo = new Dispositivo(
                rs.getString("seriale"),
                rs.getString("marca"),
                rs.getString("modello"),
                proprietario);
        dispositivo.setIdDispositivo(rs.getInt("id_dispositivo"));
        return dispositivo;
    }

    static int saveOrUpdateCliente(
            Connection conn,
            Cliente cliente,
            List<Runnable> postCommitActions) throws SQLException {
        if (cliente.getIdCliente() == null) {
            String ins = "INSERT INTO cliente (nome, cognome, codice_fiscale, telefono, email) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, cliente.getNome());
                ps.setString(2, cliente.getCognome());
                ps.setString(3, cliente.getCodiceFiscale());
                ps.setString(4, cliente.getTelefono());
                ps.setString(5, cliente.getEmail());
                ps.executeUpdate();
                int generatedId = lastGeneratedId(ps);
                postCommitActions.add(() -> cliente.setIdCliente(generatedId));
                return generatedId;
            }
        }
        String upd = "UPDATE cliente SET nome = ?, cognome = ?, codice_fiscale = ?, telefono = ?, email = ? WHERE id_cliente = ?";
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            ps.setString(1, cliente.getNome());
            ps.setString(2, cliente.getCognome());
            ps.setString(3, cliente.getCodiceFiscale());
            ps.setString(4, cliente.getTelefono());
            ps.setString(5, cliente.getEmail());
            ps.setInt(6, cliente.getIdCliente());
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new PersistenzaException("Cliente non trovato con id " + cliente.getIdCliente());
            }
        }
        return cliente.getIdCliente();
    }

    /**
     * Risolve un cliente gia' censito (per codice fiscale case-insensitive) senza sovrascriverlo,
     * oppure lo inserisce se nuovo.
     */
    static int assicuraClientePersistito(
            Connection conn,
            Cliente cliente,
            List<Runnable> postCommitActions) throws SQLException {
        if (cliente.getIdCliente() != null) {
            return cliente.getIdCliente();
        }
        try (PreparedStatement find = conn.prepareStatement(
                "SELECT id_cliente FROM cliente WHERE codice_fiscale = ? COLLATE NOCASE")) {
            find.setString(1, cliente.getCodiceFiscale().trim());
            try (ResultSet rs = find.executeQuery()) {
                if (rs.next()) {
                    int existingId = rs.getInt("id_cliente");
                    postCommitActions.add(() -> cliente.setIdCliente(existingId));
                    return existingId;
                }
            }
        }
        return saveOrUpdateCliente(conn, cliente, postCommitActions);
    }

    static int saveOrUpdateDispositivo(
            Connection conn,
            Dispositivo dispositivo,
            List<Runnable> postCommitActions) throws SQLException {
        Cliente proprietario = dispositivo.getProprietario();
        int idCliente = assicuraClientePersistito(conn, proprietario, postCommitActions);
        return saveOrUpdateDispositivoConCliente(conn, dispositivo, idCliente, postCommitActions);
    }

    private static int saveOrUpdateDispositivoConCliente(
            Connection conn,
            Dispositivo dispositivo,
            int idCliente,
            List<Runnable> postCommitActions) throws SQLException {
        if (dispositivo.getIdDispositivo() == null) {
            String ins = "INSERT INTO dispositivo (seriale, marca, modello, id_cliente) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, dispositivo.getSeriale());
                ps.setString(2, dispositivo.getMarca());
                ps.setString(3, dispositivo.getModello());
                ps.setInt(4, idCliente);
                ps.executeUpdate();
                int generatedId = lastGeneratedId(ps);
                postCommitActions.add(() -> dispositivo.setIdDispositivo(generatedId));
                return generatedId;
            }
        }
        String upd = "UPDATE dispositivo SET seriale = ?, marca = ?, modello = ?, id_cliente = ? WHERE id_dispositivo = ?";
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            ps.setString(1, dispositivo.getSeriale());
            ps.setString(2, dispositivo.getMarca());
            ps.setString(3, dispositivo.getModello());
            ps.setInt(4, idCliente);
            ps.setInt(5, dispositivo.getIdDispositivo());
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new PersistenzaException("Dispositivo non trovato con id " + dispositivo.getIdDispositivo());
            }
        }
        return dispositivo.getIdDispositivo();
    }

    /**
     * Se il dispositivo ha gia' un ID, aggiorna i suoi campi (incluso seriale per aggiornaSeriale).
     * Se l'ID e' null e il seriale esiste gia', verifica che il proprietario coincida senza sovrascriverlo,
     * rifiutando il conflitto se appartiene a un cliente diverso.
     */
    static int assicuraDispositivoPersistito(
            Connection conn,
            Dispositivo dispositivo,
            List<Runnable> postCommitActions) throws SQLException {
        Cliente proprietario = dispositivo.getProprietario();
        int idCliente = assicuraClientePersistito(conn, proprietario, postCommitActions);

        if (dispositivo.getIdDispositivo() == null) {
            String findSql = "SELECT id_dispositivo, id_cliente FROM dispositivo WHERE seriale = ?";
            try (PreparedStatement find = conn.prepareStatement(findSql)) {
                find.setString(1, dispositivo.getSeriale());
                try (ResultSet rs = find.executeQuery()) {
                    if (rs.next()) {
                        int existingDispId = rs.getInt("id_dispositivo");
                        int existingOwnerId = rs.getInt("id_cliente");
                        if (existingOwnerId != idCliente) {
                            throw new PersistenzaException(
                                    "Il seriale " + dispositivo.getSeriale()
                                            + " appartiene gia' a un altro cliente");
                        }
                        postCommitActions.add(() -> dispositivo.setIdDispositivo(existingDispId));
                        return existingDispId;
                    }
                }
            }
        }
        return saveOrUpdateDispositivoConCliente(conn, dispositivo, idCliente, postCommitActions);
    }

    static int lastGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
        try (Statement st = ps.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("Impossibile recuperare l'identificativo generato");
    }
}
