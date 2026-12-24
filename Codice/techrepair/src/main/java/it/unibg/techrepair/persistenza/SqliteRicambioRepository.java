package it.unibg.techrepair.persistenza;

import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.repository.RicambioRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Implementazione SQLite di {@link RicambioRepository}.
 */
public class SqliteRicambioRepository implements RicambioRepository {

    private final DatabaseManager dbManager;

    /**
     * Crea il repository collegato al gestore SQLite.
     *
     * @param dbManager gestore connessioni SQLite
     */
    public SqliteRicambioRepository(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager obbligatorio");
    }

    @Override
    public void salva(Ricambio ricambio) {
        Objects.requireNonNull(ricambio, "Ricambio obbligatorio");
        dbManager.eseguiInTransazione(
                "Errore durante il salvataggio del ricambio " + ricambio.getCodiceRicambio(),
                (conn, postCommit) -> JdbcHelper.upsertRicambio(conn, ricambio));
    }

    @Override
    public Ricambio trovaPerCodice(String codiceRicambio) {
        if (codiceRicambio == null) {
            return null;
        }
        String sql = "SELECT codice_ricambio, nome, qualita, prezzo_centesimi, giacenza, reperibilita "
                + "FROM ricambio WHERE codice_ricambio = ?";
        return dbManager.eseguiInLettura("Errore durante la ricerca del ricambio per codice", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, codiceRicambio.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return JdbcHelper.mapRicambio(rs);
                    }
                    return null;
                }
            }
        });
    }

    @Override
    public List<Ricambio> trovaTutti() {
        String sql = "SELECT codice_ricambio, nome, qualita, prezzo_centesimi, giacenza, reperibilita "
                + "FROM ricambio ORDER BY codice_ricambio";
        return dbManager.eseguiInLettura("Errore durante il caricamento del catalogo ricambi", conn -> {
            List<Ricambio> risultato = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    risultato.add(JdbcHelper.mapRicambio(rs));
                }
            }
            return risultato;
        });
    }
}
