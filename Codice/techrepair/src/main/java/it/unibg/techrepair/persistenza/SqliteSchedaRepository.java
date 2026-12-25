package it.unibg.techrepair.persistenza;

import it.unibg.techrepair.dominio.CambioStato;
import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.OrdineAcquisto;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.Preventivo;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoOrdine;
import it.unibg.techrepair.dominio.StatoPreventivo;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.StatoVoce;
import it.unibg.techrepair.dominio.TipoPagamento;
import it.unibg.techrepair.dominio.VoceRicambio;
import it.unibg.techrepair.repository.SchedaRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Implementazione SQLite di {@link SchedaRepository}.
 * Persiste in un'unica transazione JDBC l'intero aggregato della scheda (AD-03):
 * scheda, storico stati, pagamenti, preventivo, voci ricambio, ordine di acquisto
 * e delta atomici di giacenza/reperibilita' dei ricambi coinvolti.
 *
 * <p>Contratto AD-03 per i servizi applicativi: gli impegni, i rilasci e i cambi di
 * reperibilita' originati da una scheda vengono persistiti atomicamente da {@link #salva(SchedaRiparazione)}
 * tramite delta SQL (senza sovrascrivere eventuali rifornimenti concorrenti sul catalogo),
 * pertanto i servizi non devono invocare separatamente {@code RicambioRepository.salva}
 * per le stesse variazioni legate al preventivo.</p>
 */
public class SqliteSchedaRepository implements SchedaRepository {

    private static final String BASE_SELECT = """
            SELECT s.id_scheda, s.data_ingresso, s.data_chiusura, s.guasto_dichiarato,
                   s.diagnosi_tecnica, s.stato_corrente,
                   d.id_dispositivo, d.seriale, d.marca, d.modello,
                   c.id_cliente, c.nome, c.cognome, c.codice_fiscale, c.telefono, c.email
            FROM scheda_riparazione s
            JOIN dispositivo d ON d.id_dispositivo = s.id_dispositivo
            JOIN cliente c ON c.id_cliente = d.id_cliente
            """;

    private final DatabaseManager dbManager;

    /**
     * Crea il repository collegato al gestore SQLite.
     *
     * @param dbManager gestore connessioni SQLite
     */
    public SqliteSchedaRepository(DatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "DatabaseManager obbligatorio");
    }

    @Override
    public void salva(SchedaRiparazione scheda) {
        Objects.requireNonNull(scheda, "Scheda obbligatoria");
        Dispositivo dispositivo = Objects.requireNonNull(scheda.getDispositivo(), "Dispositivo della scheda obbligatorio");
        Objects.requireNonNull(dispositivo.getProprietario(), "Proprietario del dispositivo obbligatorio");

        dbManager.eseguiInTransazione("Errore durante il salvataggio transazionale della scheda", (conn, postCommit) -> {
            // 1. Cliente e Dispositivo (auto-collegamento sicuro se nuovi; aggiornamento seriale se esistenti)
            int idDispositivo = JdbcHelper.assicuraDispositivoPersistito(conn, dispositivo, postCommit);

            // 2. Snapshot dello stato precedente su DB per calcolare i delta atomici di magazzino
            List<StatoScheda> storicoPrecedente = scheda.getIdScheda() == null
                    ? List.of()
                    : caricaStatiStoricoSalvati(conn, scheda.getIdScheda());
            Map<String, StatoVoce> vociPrecedenti = scheda.getIdScheda() == null
                    ? Map.of()
                    : caricaVociSalvate(conn, scheda.getIdScheda());

            // 3. SchedaRiparazione
            int idScheda = upsertScheda(conn, scheda, idDispositivo, postCommit);

            // 4. Storico stati e pagamenti
            salvaStoricoStati(conn, scheda, idScheda);
            salvaPagamenti(conn, scheda, idScheda, postCommit);

            // 5. Preventivo, voci ricambio e delta atomici di magazzino
            salvaPreventivoERicambi(conn, scheda, idScheda, storicoPrecedente, vociPrecedenti, postCommit);

            // 6. Ordine d'acquisto (se emesso)
            if (scheda.getOrdineAcquisto() != null) {
                for (Ricambio r : scheda.getOrdineAcquisto().getRicambiOrdinati()) {
                    JdbcHelper.insertRicambioIfAbsent(conn, r);
                }
                SqliteOrdineRepository.upsertOrdine(conn, scheda.getOrdineAcquisto(), idScheda, postCommit);
            }
        });
    }

    @Override
    public SchedaRiparazione trovaPerId(Integer idScheda) {
        if (idScheda == null) {
            return null;
        }
        return dbManager.eseguiInLettura(
                "Errore durante il caricamento della scheda " + idScheda,
                conn -> trovaPerIdSuConnessione(conn, idScheda));
    }

    static SchedaRiparazione trovaPerIdSuConnessione(Connection conn, int idScheda) throws SQLException {
        String sql = """
                SELECT d.id_dispositivo, d.seriale, d.marca, d.modello,
                       c.id_cliente, c.nome, c.cognome, c.codice_fiscale, c.telefono, c.email
                FROM scheda_riparazione s
                JOIN dispositivo d ON d.id_dispositivo = s.id_dispositivo
                JOIN cliente c ON c.id_cliente = d.id_cliente
                WHERE s.id_scheda = ?
                """;
        Dispositivo dispositivo;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idScheda);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Cliente cliente = JdbcHelper.mapCliente(rs);
                dispositivo = JdbcHelper.mapDispositivo(rs, cliente);
            }
        }
        List<SchedaRiparazione> storico = caricaPerDispositivo(conn, dispositivo);
        for (SchedaRiparazione s : storico) {
            if (Integer.valueOf(idScheda).equals(s.getIdScheda())) {
                return s;
            }
        }
        return null;
    }

    @Override
    public List<SchedaRiparazione> trovaPerStato(StatoScheda stato) {
        if (stato == null) {
            return List.of();
        }
        return dbManager.eseguiInLettura("Errore durante la ricerca delle schede per stato", conn -> {
            List<SchedaRiparazione> trovate = trovaListaSuConnessione(
                    conn,
                    BASE_SELECT + " WHERE s.stato_corrente = ? ORDER BY s.id_scheda",
                    stato.name());
            completaStoricoDispositivi(conn, trovate);
            return trovate;
        });
    }

    @Override
    public List<SchedaRiparazione> trovaPerCodiceFiscale(String codiceFiscale) {
        if (codiceFiscale == null) {
            return List.of();
        }
        return trovaLista(
                BASE_SELECT + " WHERE c.codice_fiscale = ? COLLATE NOCASE ORDER BY s.id_scheda",
                codiceFiscale.trim());
    }

    @Override
    public List<SchedaRiparazione> trovaPerSeriale(String seriale) {
        if (seriale == null) {
            return List.of();
        }
        return trovaLista(BASE_SELECT + " WHERE d.seriale = ? ORDER BY s.id_scheda", seriale.trim());
    }

    private static void completaStoricoDispositivi(Connection conn, List<SchedaRiparazione> schede) throws SQLException {
        Set<Integer> dispositiviCompletati = new LinkedHashSet<>();
        for (SchedaRiparazione scheda : schede) {
            Dispositivo dispositivo = scheda.getDispositivo();
            if (dispositivo.getIdDispositivo() != null && dispositiviCompletati.add(dispositivo.getIdDispositivo())) {
                caricaPerDispositivo(conn, dispositivo);
            }
        }
    }

    static List<SchedaRiparazione> caricaPerDispositivo(Connection conn, Dispositivo dispositivo) throws SQLException {
        String sql = """
                SELECT id_scheda, data_ingresso, data_chiusura, guasto_dichiarato,
                       diagnosi_tecnica, stato_corrente
                FROM scheda_riparazione
                WHERE id_dispositivo = ?
                ORDER BY id_scheda
                """;
        List<SchedaRiparazione> risultato = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, dispositivo.getIdDispositivo());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    risultato.add(ricostruisciScheda(conn, rs, dispositivo));
                }
            }
        }
        return risultato;
    }

    private List<SchedaRiparazione> trovaLista(String sql, String param) {
        return dbManager.eseguiInLettura(
                "Errore durante la ricerca delle schede",
                conn -> trovaListaSuConnessione(conn, sql, param));
    }

    private static List<SchedaRiparazione> trovaListaSuConnessione(Connection conn, String sql, String param)
            throws SQLException {
        List<SchedaRiparazione> risultato = new ArrayList<>();
        Map<Integer, Cliente> clientiCache = new LinkedHashMap<>();
        Map<Integer, Dispositivo> dispositiviCache = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    risultato.add(idrataSchedaDaResultSet(conn, rs, clientiCache, dispositiviCache));
                }
            }
        }
        return risultato;
    }

    private static SchedaRiparazione idrataSchedaDaResultSet(
            Connection conn,
            ResultSet rs,
            Map<Integer, Cliente> clientiCache,
            Map<Integer, Dispositivo> dispositiviCache) throws SQLException {
        int idCliente = rs.getInt("id_cliente");
        Cliente cliente = clientiCache.get(idCliente);
        if (cliente == null) {
            cliente = JdbcHelper.mapCliente(rs);
            clientiCache.put(idCliente, cliente);
        }
        int idDispositivo = rs.getInt("id_dispositivo");
        Dispositivo dispositivo = dispositiviCache.get(idDispositivo);
        if (dispositivo == null) {
            dispositivo = JdbcHelper.mapDispositivo(rs, cliente);
            dispositiviCache.put(idDispositivo, dispositivo);
        }
        return ricostruisciScheda(conn, rs, dispositivo);
    }

    private static SchedaRiparazione ricostruisciScheda(
            Connection conn,
            ResultSet rs,
            Dispositivo dispositivo) throws SQLException {
        int idScheda = rs.getInt("id_scheda");
        LocalDate dataIngresso = LocalDate.parse(rs.getString("data_ingresso"));
        String rawChiusura = rs.getString("data_chiusura");
        LocalDate dataChiusura = rawChiusura != null ? LocalDate.parse(rawChiusura) : null;
        String guasto = rs.getString("guasto_dichiarato");
        String diagnosi = rs.getString("diagnosi_tecnica");
        StatoScheda statoCorrente = StatoScheda.valueOf(rs.getString("stato_corrente"));

        List<CambioStato> storicoStati = caricaStoricoStati(conn, idScheda);
        List<Pagamento> pagamenti = caricaPagamenti(conn, idScheda);
        Preventivo preventivo = caricaPreventivo(conn, idScheda);
        OrdineAcquisto ordine = caricaOrdineSenzaScheda(conn, idScheda);

        return SchedaRiparazione.ricostruisci(
                idScheda,
                dispositivo,
                dataIngresso,
                dataChiusura,
                guasto,
                diagnosi,
                statoCorrente,
                storicoStati,
                pagamenti,
                preventivo,
                ordine);
    }

    private static int upsertScheda(
            Connection conn,
            SchedaRiparazione scheda,
            int idDispositivo,
            List<Runnable> postCommitActions) throws SQLException {
        if (scheda.getIdScheda() == null) {
            String ins = """
                    INSERT INTO scheda_riparazione
                    (id_dispositivo, data_ingresso, data_chiusura, guasto_dichiarato, diagnosi_tecnica, stato_corrente)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idDispositivo);
                ps.setString(2, scheda.getDataIngresso().toString());
                ps.setString(3, scheda.getDataChiusura() != null ? scheda.getDataChiusura().toString() : null);
                ps.setString(4, scheda.getGuastoDichiarato());
                ps.setString(5, scheda.getDiagnosiTecnica());
                ps.setString(6, scheda.getStatoCorrente().name());
                ps.executeUpdate();
                int generatedId = JdbcHelper.lastGeneratedId(ps);
                postCommitActions.add(() -> scheda.setIdScheda(generatedId));
                return generatedId;
            }
        }
        int idScheda = scheda.getIdScheda();
        String upd = """
                UPDATE scheda_riparazione
                SET id_dispositivo = ?, data_ingresso = ?, data_chiusura = ?,
                    guasto_dichiarato = ?, diagnosi_tecnica = ?, stato_corrente = ?
                WHERE id_scheda = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            ps.setInt(1, idDispositivo);
            ps.setString(2, scheda.getDataIngresso().toString());
            ps.setString(3, scheda.getDataChiusura() != null ? scheda.getDataChiusura().toString() : null);
            ps.setString(4, scheda.getGuastoDichiarato());
            ps.setString(5, scheda.getDiagnosiTecnica());
            ps.setString(6, scheda.getStatoCorrente().name());
            ps.setInt(7, idScheda);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new PersistenzaException("Scheda non trovata con id " + idScheda);
            }
        }
        return idScheda;
    }

    private static void salvaStoricoStati(Connection conn, SchedaRiparazione scheda, int idScheda) throws SQLException {
        try (PreparedStatement del = conn.prepareStatement("DELETE FROM cambio_stato WHERE id_scheda = ?")) {
            del.setInt(1, idScheda);
            del.executeUpdate();
        }
        String ins = "INSERT INTO cambio_stato (id_scheda, stato, data_cambio) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(ins)) {
            for (CambioStato cambio : scheda.getStoricoStati()) {
                ps.setInt(1, idScheda);
                ps.setString(2, cambio.getStato().name());
                ps.setString(3, cambio.getData().toString());
                ps.executeUpdate();
            }
        }
    }

    private static void salvaPagamenti(
            Connection conn,
            SchedaRiparazione scheda,
            int idScheda,
            List<Runnable> postCommitActions) throws SQLException {
        String ins = "INSERT INTO pagamento (id_scheda, importo_centesimi, tipo, data_pagamento) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
            for (Pagamento p : scheda.getPagamenti()) {
                if (p.getIdPagamento() != null) {
                    continue;
                }
                ps.setInt(1, idScheda);
                ps.setLong(2, JdbcHelper.toCents(p.getImporto()));
                ps.setString(3, p.getTipo().name());
                ps.setString(4, p.getData().toString());
                ps.executeUpdate();
                int generatedId = JdbcHelper.lastGeneratedId(ps);
                postCommitActions.add(() -> p.setIdPagamento(generatedId));
            }
        }
    }

    private static List<StatoScheda> caricaStatiStoricoSalvati(Connection conn, int idScheda) throws SQLException {
        String sql = "SELECT stato FROM cambio_stato WHERE id_scheda = ? ORDER BY id_cambio";
        List<StatoScheda> stati = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idScheda);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stati.add(StatoScheda.valueOf(rs.getString("stato")));
                }
            }
        }
        return stati;
    }

    private static Map<String, StatoVoce> caricaVociSalvate(Connection conn, int idScheda) throws SQLException {
        String sql = """
                SELECT vr.codice_ricambio, vr.stato
                FROM voce_ricambio vr
                JOIN preventivo p ON p.id_preventivo = vr.id_preventivo
                WHERE p.id_scheda = ?
                """;
        Map<String, StatoVoce> voci = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idScheda);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    voci.put(rs.getString("codice_ricambio"), StatoVoce.valueOf(rs.getString("stato")));
                }
            }
        }
        return voci;
    }

    private static void salvaPreventivoERicambi(
            Connection conn,
            SchedaRiparazione scheda,
            int idScheda,
            List<StatoScheda> storicoPrecedente,
            Map<String, StatoVoce> vociPrecedenti,
            List<Runnable> postCommitActions) throws SQLException {
        Preventivo preventivo = scheda.getPreventivo();
        Set<String> vecchiImpegnati = estraiCodiciImpegnati(vociPrecedenti);

        if (preventivo == null) {
            if (!vecchiImpegnati.isEmpty()) {
                rilasciaRicambi(conn, vecchiImpegnati);
            }
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM preventivo WHERE id_scheda = ?")) {
                del.setInt(1, idScheda);
                del.executeUpdate();
            }
            return;
        }

        int idPreventivo;
        if (preventivo.getIdPreventivo() == null) {
            String ins = """
                    INSERT INTO preventivo
                    (id_scheda, stato_preventivo, data_invio, data_decisione, costo_manodopera_centesimi)
                    VALUES (?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idScheda);
                ps.setString(2, preventivo.getStatoPreventivo().name());
                ps.setString(3, preventivo.getDataInvio() != null ? preventivo.getDataInvio().toString() : null);
                ps.setString(4, preventivo.getDataDecisione() != null ? preventivo.getDataDecisione().toString() : null);
                ps.setLong(5, JdbcHelper.toCents(preventivo.getCostoManodopera()));
                ps.executeUpdate();
                idPreventivo = JdbcHelper.lastGeneratedId(ps);
                postCommitActions.add(() -> preventivo.setIdPreventivo(idPreventivo));
            }
        } else {
            idPreventivo = preventivo.getIdPreventivo();
            String upd = """
                    UPDATE preventivo
                    SET stato_preventivo = ?, data_invio = ?, data_decisione = ?, costo_manodopera_centesimi = ?
                    WHERE id_preventivo = ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(upd)) {
                ps.setString(1, preventivo.getStatoPreventivo().name());
                ps.setString(2, preventivo.getDataInvio() != null ? preventivo.getDataInvio().toString() : null);
                ps.setString(3, preventivo.getDataDecisione() != null ? preventivo.getDataDecisione().toString() : null);
                ps.setLong(4, JdbcHelper.toCents(preventivo.getCostoManodopera()));
                ps.setInt(5, idPreventivo);
                int updated = ps.executeUpdate();
                if (updated == 0) {
                    throw new PersistenzaException("Preventivo non trovato con id " + idPreventivo);
                }
            }
        }

        applicaDeltaMagazzino(
                conn,
                scheda.getStoricoStati(),
                storicoPrecedente,
                vociPrecedenti,
                preventivo,
                scheda.getOrdineAcquisto());

        try (PreparedStatement del = conn.prepareStatement("DELETE FROM voce_ricambio WHERE id_preventivo = ?")) {
            del.setInt(1, idPreventivo);
            del.executeUpdate();
        }
        String insVoce = "INSERT INTO voce_ricambio (id_preventivo, codice_ricambio, stato) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insVoce)) {
            for (VoceRicambio voce : preventivo.getVociRicambio()) {
                ps.setInt(1, idPreventivo);
                ps.setString(2, voce.getRicambio().getCodiceRicambio());
                ps.setString(3, voce.getStato().name());
                ps.executeUpdate();
            }
        }
    }

    private static void applicaDeltaMagazzino(
            Connection conn,
            List<CambioStato> storicoAttuale,
            List<StatoScheda> storicoPrecedente,
            Map<String, StatoVoce> vociPrecedenti,
            Preventivo preventivo,
            OrdineAcquisto ordineAcquisto) throws SQLException {
        boolean giaRilasciataSuDb = contieneStatoRilascioGlobale(storicoPrecedente);
        boolean rilasciataInMemoria = contieneStatoRilascioGlobaleDaCambi(storicoAttuale);
        Set<String> codiciDaOrdineRicevuto = estraiCodiciDaOrdineRicevuto(ordineAcquisto);
        Set<String> ricambiGiaPresentiSuDb = assicuraRicambiSuDb(conn, preventivo);

        if (rilasciataInMemoria && !giaRilasciataSuDb) {
            Set<String> daRilasciare = estraiCodiciImpegnati(vociPrecedenti);
            if (!daRilasciare.isEmpty()) {
                rilasciaRicambi(conn, daRilasciare);
            }
        } else if (!giaRilasciataSuDb) {
            applicaImpegniERilasci(conn, preventivo, vociPrecedenti, codiciDaOrdineRicevuto, ricambiGiaPresentiSuDb);
        }

        // Aggiorna reperibilita' (ORDINABILE / FUORI_PRODUZIONE) solo in uscita da IN_VERIFICA_MAGAZZINO
        // verso IN_DIAGNOSI o NON_RIPARABILE (non su rinuncia -> ANNULLATA), senza mai sovrascrivere FUORI_PRODUZIONE
        StatoScheda esitoVerifica = statoUscitaDaVerificaMagazzino(storicoPrecedente, storicoAttuale);
        if (esitoVerifica != null) {
            aggiornaReperibilitaDopoVerifica(conn, preventivo, esitoVerifica);
        }
    }

    private static Set<String> estraiCodiciDaOrdineRicevuto(OrdineAcquisto ordineAcquisto) {
        Set<String> codici = new LinkedHashSet<>();
        if (ordineAcquisto != null && Boolean.TRUE.equals(ordineAcquisto.isRicevuto())) {
            for (Ricambio r : ordineAcquisto.getRicambiOrdinati()) {
                codici.add(r.getCodiceRicambio());
            }
        }
        return codici;
    }

    private static Set<String> assicuraRicambiSuDb(Connection conn, Preventivo preventivo) throws SQLException {
        Set<String> presenti = new LinkedHashSet<>();
        for (VoceRicambio voce : preventivo.getVociRicambio()) {
            Ricambio r = voce.getRicambio();
            if (esisteRicambio(conn, r.getCodiceRicambio())) {
                presenti.add(r.getCodiceRicambio());
            } else {
                JdbcHelper.insertRicambioIfAbsent(conn, r);
            }
        }
        return presenti;
    }

    private static void applicaImpegniERilasci(
            Connection conn,
            Preventivo preventivo,
            Map<String, StatoVoce> vociPrecedenti,
            Set<String> codiciDaOrdineRicevuto,
            Set<String> ricambiGiaPresentiSuDb) throws SQLException {
        Set<String> vecchiImpegnati = estraiCodiciImpegnati(vociPrecedenti);
        Set<String> nuoviImpegnati = new LinkedHashSet<>();
        for (VoceRicambio voce : preventivo.getVociRicambio()) {
            String codice = voce.getRicambio().getCodiceRicambio();
            if (voce.isImpegnato()) {
                nuoviImpegnati.add(codice);
            }
            // Nuova voce IMPEGNATO da giacenza libera (non gia' IMPEGNATO su DB e non arrivata da ordine ricevuto)
            if (isNuovoImpegnoDaGiacenza(voce, codice, vecchiImpegnati, codiciDaOrdineRicevuto, ricambiGiaPresentiSuDb)) {
                impegnaRicambioAtomico(conn, codice);
            }
        }

        Set<String> rimossi = new LinkedHashSet<>();
        for (String vecchioImpegnato : vecchiImpegnati) {
            if (!nuoviImpegnati.contains(vecchioImpegnato)) {
                rimossi.add(vecchioImpegnato);
            }
        }
        if (!rimossi.isEmpty()) {
            rilasciaRicambi(conn, rimossi);
        }
    }

    private static boolean isNuovoImpegnoDaGiacenza(
            VoceRicambio voce,
            String codice,
            Set<String> vecchiImpegnati,
            Set<String> codiciDaOrdineRicevuto,
            Set<String> ricambiGiaPresentiSuDb) {
        return voce.isImpegnato()
                && !vecchiImpegnati.contains(codice)
                && !codiciDaOrdineRicevuto.contains(codice)
                && ricambiGiaPresentiSuDb.contains(codice);
    }

    private static void aggiornaReperibilitaDopoVerifica(
            Connection conn,
            Preventivo preventivo,
            StatoScheda esitoVerifica) throws SQLException {
        String updOrdinabile = "UPDATE ricambio SET reperibilita = 'ORDINABILE' "
                + "WHERE codice_ricambio = ? AND giacenza = 0 AND reperibilita <> 'FUORI_PRODUZIONE'";
        String updFuoriProd = "UPDATE ricambio SET reperibilita = 'FUORI_PRODUZIONE' "
                + "WHERE codice_ricambio = ? AND giacenza = 0";
        String sql = esitoVerifica == StatoScheda.NON_RIPARABILE ? updFuoriProd : updOrdinabile;
        Reperibilita target = esitoVerifica == StatoScheda.NON_RIPARABILE
                ? Reperibilita.FUORI_PRODUZIONE
                : Reperibilita.ORDINABILE;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (VoceRicambio voce : preventivo.getVociRicambio()) {
                if (voce.getStato() == StatoVoce.DA_ORDINARE && voce.getRicambio().getReperibilita() == target) {
                    ps.setString(1, voce.getRicambio().getCodiceRicambio());
                    ps.executeUpdate();
                }
            }
        }
    }

    private static boolean isStatoRilascioGlobale(StatoScheda stato) {
        return stato == StatoScheda.ANNULLATA || stato == StatoScheda.NON_RIPARABILE;
    }

    private static boolean contieneStatoRilascioGlobale(List<StatoScheda> stati) {
        for (StatoScheda s : stati) {
            if (isStatoRilascioGlobale(s)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contieneStatoRilascioGlobaleDaCambi(List<CambioStato> cambi) {
        for (CambioStato c : cambi) {
            if (isStatoRilascioGlobale(c.getStato())) {
                return true;
            }
        }
        return false;
    }

    private static StatoScheda statoUscitaDaVerificaMagazzino(
            List<StatoScheda> storicoPrecedente,
            List<CambioStato> storicoAttuale) {
        int startIndex = Math.max(0, storicoPrecedente.size() - 1);
        for (int i = startIndex; i < storicoAttuale.size() - 1; i++) {
            if (storicoAttuale.get(i).getStato() == StatoScheda.IN_VERIFICA_MAGAZZINO) {
                StatoScheda successivo = storicoAttuale.get(i + 1).getStato();
                if (successivo == StatoScheda.IN_DIAGNOSI || successivo == StatoScheda.NON_RIPARABILE) {
                    return successivo;
                }
            }
        }
        return null;
    }

    private static Set<String> estraiCodiciImpegnati(Map<String, StatoVoce> voci) {
        Set<String> impegnati = new LinkedHashSet<>();
        for (Map.Entry<String, StatoVoce> entry : voci.entrySet()) {
            if (entry.getValue() == StatoVoce.IMPEGNATO) {
                impegnati.add(entry.getKey());
            }
        }
        return impegnati;
    }

    private static boolean esisteRicambio(Connection conn, String codiceRicambio) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM ricambio WHERE codice_ricambio = ? LIMIT 1")) {
            ps.setString(1, codiceRicambio);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void impegnaRicambioAtomico(Connection conn, String codiceRicambio) throws SQLException {
        String upd = """
                UPDATE ricambio
                SET giacenza = giacenza - 1,
                    reperibilita = CASE WHEN giacenza - 1 <= 0 THEN 'DA_VERIFICARE' ELSE 'DISPONIBILE' END
                WHERE codice_ricambio = ? AND giacenza > 0
                """;
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            ps.setString(1, codiceRicambio);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new PersistenzaException(
                        "Giacenza insufficiente su database per impegnare il ricambio " + codiceRicambio);
            }
        }
    }

    private static void rilasciaRicambi(Connection conn, Set<String> codici) throws SQLException {
        String upd = "UPDATE ricambio SET giacenza = giacenza + 1, reperibilita = 'DISPONIBILE' WHERE codice_ricambio = ?";
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            for (String codice : codici) {
                ps.setString(1, codice);
                ps.executeUpdate();
            }
        }
    }

    private static List<CambioStato> caricaStoricoStati(Connection conn, int idScheda) throws SQLException {
        String sql = "SELECT stato, data_cambio FROM cambio_stato WHERE id_scheda = ? ORDER BY id_cambio";
        List<CambioStato> storico = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idScheda);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    storico.add(new CambioStato(
                            StatoScheda.valueOf(rs.getString("stato")),
                            LocalDateTime.parse(rs.getString("data_cambio"))));
                }
            }
        }
        return storico;
    }

    private static List<Pagamento> caricaPagamenti(Connection conn, int idScheda) throws SQLException {
        String sql = "SELECT id_pagamento, importo_centesimi, tipo, data_pagamento FROM pagamento WHERE id_scheda = ? ORDER BY id_pagamento";
        List<Pagamento> pagamenti = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idScheda);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pagamento p = new Pagamento(
                            JdbcHelper.fromCents(rs.getLong("importo_centesimi")),
                            TipoPagamento.valueOf(rs.getString("tipo")),
                            LocalDate.parse(rs.getString("data_pagamento")));
                    p.setIdPagamento(rs.getInt("id_pagamento"));
                    pagamenti.add(p);
                }
            }
        }
        return pagamenti;
    }

    private static Preventivo caricaPreventivo(Connection conn, int idScheda) throws SQLException {
        String sql = """
                SELECT id_preventivo, stato_preventivo, data_invio, data_decisione, costo_manodopera_centesimi
                FROM preventivo
                WHERE id_scheda = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idScheda);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                int idPreventivo = rs.getInt("id_preventivo");
                StatoPreventivo stato = StatoPreventivo.valueOf(rs.getString("stato_preventivo"));
                String rawInvio = rs.getString("data_invio");
                LocalDate dataInvio = rawInvio != null ? LocalDate.parse(rawInvio) : null;
                String rawDecisione = rs.getString("data_decisione");
                LocalDate dataDecisione = rawDecisione != null ? LocalDate.parse(rawDecisione) : null;
                BigDecimal costoManodopera = JdbcHelper.fromCents(rs.getLong("costo_manodopera_centesimi"));
                List<VoceRicambio> voci = caricaVociPreventivo(conn, idPreventivo);
                return Preventivo.ricostruisci(idPreventivo, stato, dataInvio, dataDecisione, costoManodopera, voci);
            }
        }
    }

    private static List<VoceRicambio> caricaVociPreventivo(Connection conn, int idPreventivo) throws SQLException {
        String sql = """
                SELECT vr.stato AS voce_stato,
                       r.codice_ricambio, r.nome, r.qualita, r.prezzo_centesimi, r.giacenza, r.reperibilita
                FROM voce_ricambio vr
                JOIN ricambio r ON r.codice_ricambio = vr.codice_ricambio
                WHERE vr.id_preventivo = ?
                ORDER BY vr.rowid
                """;
        List<VoceRicambio> voci = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPreventivo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Ricambio ricambio = JdbcHelper.mapRicambio(rs);
                    StatoVoce statoVoce = StatoVoce.valueOf(rs.getString("voce_stato"));
                    voci.add(new VoceRicambio(ricambio, statoVoce));
                }
            }
        }
        return voci;
    }

    private static OrdineAcquisto caricaOrdineSenzaScheda(Connection conn, int idScheda) throws SQLException {
        String sql = "SELECT id_ordine, data_ordine, data_ricezione, stato_ordine FROM ordine_acquisto WHERE id_scheda = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idScheda);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                int idOrdine = rs.getInt("id_ordine");
                LocalDate dataOrdine = LocalDate.parse(rs.getString("data_ordine"));
                String rawRicezione = rs.getString("data_ricezione");
                LocalDate dataRicezione = rawRicezione != null ? LocalDate.parse(rawRicezione) : null;
                StatoOrdine stato = StatoOrdine.valueOf(rs.getString("stato_ordine"));
                Set<Ricambio> ricambi = SqliteOrdineRepository.caricaRicambiOrdine(conn, idOrdine);
                return OrdineAcquisto.ricostruisci(idOrdine, null, ricambi, dataOrdine, dataRicezione, stato);
            }
        }
    }
}
