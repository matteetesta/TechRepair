package it.unibg.techrepair.persistenza;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibg.techrepair.dominio.Cliente;
import it.unibg.techrepair.dominio.Dispositivo;
import it.unibg.techrepair.dominio.OrdineAcquisto;
import it.unibg.techrepair.dominio.Pagamento;
import it.unibg.techrepair.dominio.Preventivo;
import it.unibg.techrepair.dominio.QualitaRicambio;
import it.unibg.techrepair.dominio.Reperibilita;
import it.unibg.techrepair.dominio.Ricambio;
import it.unibg.techrepair.dominio.SchedaRiparazione;
import it.unibg.techrepair.dominio.StatoOrdine;
import it.unibg.techrepair.dominio.StatoPreventivo;
import it.unibg.techrepair.dominio.StatoScheda;
import it.unibg.techrepair.dominio.StatoVoce;
import it.unibg.techrepair.dominio.TipoPagamento;
import it.unibg.techrepair.dominio.VoceRicambio;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * Test di integrazione SQLite per schema, vincoli, repository e transazioni atomiche (Issue #51, AD-03, RV-02).
 */
public class SqlitePersistenzaTest {

    private static final String CF_MARIO = "RSSMRA80A01H501U";
    private static final String CF_LUCA = "VRDLCA85B12F205Z";

    @Test
    public void databaseManagerShouldRejectInvalidPathsReopenMemoryAndInitializeSchema() throws Exception {
        String absolutePath = Paths.get("techrepair-abs.db").toAbsolutePath().toString();
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager(absolutePath));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager(""));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager("   "));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager("/tmp/techrepair.db"));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager("\\techrepair.db"));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager("C:techrepair.db"));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager("../fuori.db"));
        assertThrows(IllegalArgumentException.class, () -> new DatabaseManager(" data/spazi.db"));

        DatabaseManager db = new DatabaseManager(":memory:");
        try {
            Connection conn = db.getConnection();
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("PRAGMA foreign_keys")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1), "PRAGMA foreign_keys deve essere attivo");
            }

            List<String> tabelleAttese = List.of(
                    "cliente", "dispositivo", "ricambio", "scheda_riparazione",
                    "cambio_stato", "pagamento", "preventivo", "voce_ricambio",
                    "ordine_acquisto", "ordine_ricambio");
            for (String tabella : tabelleAttese) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?")) {
                    ps.setString(1, tabella);
                    try (ResultSet rs = ps.executeQuery()) {
                        assertTrue(rs.next(), "Tabella mancante nello schema SQLite: " + tabella);
                    }
                }
            }

            // Verifica che la riapertura dopo close() su :memory: reinizializzi schema e foreign keys
            db.close();
            SqliteClienteRepository repo = new SqliteClienteRepository(db);
            Cliente c = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            repo.salva(c);
            assertNotNull(repo.trovaPerCodiceFiscale(CF_MARIO));
        } finally {
            db.close();
        }
    }

    @Test
    public void databaseManagerShouldCreateParentDirectoriesForRelativeFilePath() throws Exception {
        Path targetRoot = Paths.get("target");
        boolean targetExistedBefore = Files.exists(targetRoot);
        String uniqueDir = "target/test-sqlite-" + UUID.randomUUID();
        String relDbPath = uniqueDir + "/techrepair.db";
        Path dbFile = Paths.get(relDbPath);
        Path dir = Paths.get(uniqueDir);

        try {
            try (DatabaseManager db = new DatabaseManager(relDbPath)) {
                SqliteClienteRepository repo = new SqliteClienteRepository(db);
                Cliente cliente = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
                repo.salva(cliente);
                assertNotNull(cliente.getIdCliente());
            }
            assertTrue(Files.exists(dbFile), "Il file SQLite relativo deve essere creato su disco");

            // Verifica persistenza tra riaperture del DB
            try (DatabaseManager dbReopened = new DatabaseManager(relDbPath)) {
                SqliteClienteRepository repo = new SqliteClienteRepository(dbReopened);
                Cliente caricato = repo.trovaPerCodiceFiscale(CF_MARIO);
                assertNotNull(caricato);
                assertEquals("Mario", caricato.getNome());
                assertEquals("Rossi", caricato.getCognome());
            }
        } finally {
            Files.deleteIfExists(dbFile);
            Files.deleteIfExists(dir);
            if (!targetExistedBefore && Files.isDirectory(targetRoot)) {
                try (var entries = Files.list(targetRoot)) {
                    if (entries.findAny().isEmpty()) {
                        Files.deleteIfExists(targetRoot);
                    }
                }
            }
        }
    }

    @Test
    public void clienteAndDispositivoRepositoriesShouldPersistReloadAndEnforceUniqueConstraints() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteClienteRepository clienteRepo = new SqliteClienteRepository(db);
            SqliteDispositivoRepository dispositivoRepo = new SqliteDispositivoRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            Cliente mario = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            clienteRepo.salva(mario);
            assertNotNull(mario.getIdCliente());

            // Inserimento di un secondo Cliente con stesso CF deve fallire
            Cliente duplicato = new Cliente("Marco", "Rossi", CF_MARIO, "3330000000", "altro@example.com");
            assertThrows(PersistenzaException.class, () -> clienteRepo.salva(duplicato));

            // Dispositivo + verifica esisteSeriale + unique seriale
            Dispositivo disp = new Dispositivo("SN-1001", "Apple", "iPhone 14", mario);
            assertFalse(dispositivoRepo.esisteSeriale("SN-1001"));
            dispositivoRepo.salva(disp);
            assertNotNull(disp.getIdDispositivo());
            assertTrue(dispositivoRepo.esisteSeriale("SN-1001"));

            Dispositivo dispDuplicato = new Dispositivo("SN-1001", "Samsung", "S23", mario);
            assertThrows(PersistenzaException.class, () -> dispositivoRepo.salva(dispDuplicato));

            // Scheda attiva deve rendere haSchedaAttiva() == true anche dopo reload da DB
            SchedaRiparazione scheda = new SchedaRiparazione(disp, "Schermo rotto", LocalDate.of(2026, 12, 10));
            schedaRepo.salva(scheda);

            Dispositivo dispRicaricato = dispositivoRepo.trovaPerSeriale("SN-1001");
            assertNotNull(dispRicaricato);
            assertEquals("Apple", dispRicaricato.getMarca());
            assertTrue(dispRicaricato.haSchedaAttiva(), "Il dispositivo ricaricato deve risultare con scheda attiva");

            Cliente clienteRicaricato = clienteRepo.trovaPerCodiceFiscale(CF_MARIO.toLowerCase());
            assertNotNull(clienteRicaricato);
            assertEquals(1, clienteRicaricato.getDispositivi().size());
            assertTrue(clienteRicaricato.getDispositivi().iterator().next().haSchedaAttiva());
        }
    }

    @Test
    public void ricambioRepositoryShouldSaveFindAndListOrderedWithExactCents() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteRicambioRepository repo = new SqliteRicambioRepository(db);

            Ricambio r1 = new Ricambio("RIC-B", "Batteria", QualitaRicambio.ORIGINALE,
                    new BigDecimal("49.95"), 3, Reperibilita.DISPONIBILE);
            Ricambio r2 = new Ricambio("RIC-A", "Display OLED", QualitaRicambio.COMPATIBILE,
                    new BigDecimal("119.50"), 0, Reperibilita.ORDINABILE);

            repo.salva(r1);
            repo.salva(r2);

            Ricambio trovato = repo.trovaPerCodice("RIC-B");
            assertNotNull(trovato);
            assertEquals(new BigDecimal("49.95"), trovato.getPrezzoUnitario());
            assertEquals(3, trovato.getGiacenza());
            assertEquals(Reperibilita.DISPONIBILE, trovato.getReperibilita());

            List<Ricambio> tutti = repo.trovaTutti();
            assertEquals(2, tutti.size());
            assertEquals("RIC-A", tutti.get(0).getCodiceRicambio());
            assertEquals("RIC-B", tutti.get(1).getCodiceRicambio());

            // Aggiornamento rifornimento
            r2.rifornisci(5);
            repo.salva(r2);
            Ricambio r2Agg = repo.trovaPerCodice("RIC-A");
            assertEquals(5, r2Agg.getGiacenza());
            assertEquals(Reperibilita.DISPONIBILE, r2Agg.getReperibilita());
        }
    }

    @Test
    public void schedaRepositoryShouldPersistFullLifecycleReleaseRemovedImpegnatoAndUpdateSeriale() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteRicambioRepository ricambioRepo = new SqliteRicambioRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);
            SqliteOrdineRepository ordineRepo = new SqliteOrdineRepository(db);
            SqliteDispositivoRepository dispositivoRepo = new SqliteDispositivoRepository(db);

            // Catalogo iniziale: un ricambio disponibile (giacenza 1 -> impegnandolo scende a 0 DA_VERIFICARE)
            // e un ricambio esaurito da ordinare (giacenza 0 DA_VERIFICARE)
            Ricambio batteria = new Ricambio("BAT-01", "Batteria Originale", QualitaRicambio.ORIGINALE,
                    new BigDecimal("45.00"), 1, Reperibilita.DISPONIBILE);
            Ricambio display = new Ricambio("DSP-01", "Display OLED", QualitaRicambio.ORIGINALE,
                    new BigDecimal("120.00"), 0, Reperibilita.DA_VERIFICARE);
            ricambioRepo.salva(batteria);
            ricambioRepo.salva(display);

            // 1. Creazione scheda (Cliente + Dispositivo non ancora salvati -> auto-upsert in transazione)
            Cliente cliente = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            Dispositivo disp = new Dispositivo("SN-OLD-001", "Apple", "iPhone 15", cliente);
            SchedaRiparazione scheda = new SchedaRiparazione(disp, "Non si accende", LocalDate.of(2026, 12, 1));
            schedaRepo.salva(scheda);
            Integer idScheda = scheda.getIdScheda();
            assertNotNull(idScheda);
            assertNotNull(cliente.getIdCliente());
            assertNotNull(disp.getIdDispositivo());

            // 2. Avvia diagnosi, imposta manodopera e aggiungi ricambio disponibile (IMPEGNATO -> giacenza 0)
            SchedaRiparazione s1 = schedaRepo.trovaPerId(idScheda);
            assertNotNull(s1);
            assertEquals(StatoScheda.ACCETTATA, s1.getStatoCorrente());
            assertEquals(1, s1.getPagamenti().size());
            assertEquals(new BigDecimal("10.00"), s1.getPagamenti().get(0).getImporto());

            s1.avviaDiagnosi();
            s1.registraDiagnosi("Batteria e display danneggiati");
            s1.impostaCostoManodopera(new BigDecimal("50.00"));
            s1.aggiungiRicambio(ricambioRepo.trovaPerCodice("BAT-01"));
            schedaRepo.salva(s1);

            // Verifica su DB: BAT-01 ha giacenza 0 e reperibilita DA_VERIFICARE
            Ricambio batDopoImpegno = ricambioRepo.trovaPerCodice("BAT-01");
            assertEquals(0, batDopoImpegno.getGiacenza());
            assertEquals(Reperibilita.DA_VERIFICARE, batDopoImpegno.getReperibilita());

            // 3. Rimozione di BAT-01 (IMPEGNATO) dal preventivo + aggiunta di DSP-01 (esaurito)
            SchedaRiparazione s2 = schedaRepo.trovaPerId(idScheda);
            s2.rimuoviRicambio(ricambioRepo.trovaPerCodice("BAT-01"));
            s2.aggiungiRicambio(ricambioRepo.trovaPerCodice("DSP-01"));
            s2.richiediVerificaMagazzino();
            schedaRepo.salva(s2);

            // VERIFICA CRUCIALE: BAT-01 rimosso deve essere tornato a giacenza 1 DISPONIBILE su SQLite!
            Ricambio batDopoRimozione = ricambioRepo.trovaPerCodice("BAT-01");
            assertEquals(1, batDopoRimozione.getGiacenza(),
                    "La rimozione di un ricambio IMPEGNATO dal preventivo deve rilasciare +1 in magazzino");
            assertEquals(Reperibilita.DISPONIBILE, batDopoRimozione.getReperibilita());

            // 4. Verifica magazzino -> conferma ordinabile -> invio -> approvazione -> IN_ATTESA_RICAMBI
            SchedaRiparazione s3 = schedaRepo.trovaPerId(idScheda);
            assertEquals(StatoScheda.IN_VERIFICA_MAGAZZINO, s3.getStatoCorrente());
            s3.confermaRicambiOrdinabili();
            s3.inviaPreventivo();
            s3.approvaPreventivo();
            schedaRepo.salva(s3);

            SchedaRiparazione s4 = schedaRepo.trovaPerId(idScheda);
            assertEquals(StatoScheda.IN_ATTESA_RICAMBI, s4.getStatoCorrente());
            assertEquals(StatoPreventivo.APPROVATO, s4.getPreventivo().getStatoPreventivo());
            assertEquals(1, s4.getPreventivo().getVociRicambio().size());
            VoceRicambio voceDsp = s4.getPreventivo().getVociRicambio().get(0);
            assertEquals("DSP-01", voceDsp.getRicambio().getCodiceRicambio());
            assertEquals(StatoVoce.DA_ORDINARE, voceDsp.getStato());

            // 5. Emissione ordine di acquisto + ricerca tramite OrdineRepository
            OrdineAcquisto ordine = new OrdineAcquisto(
                    s4,
                    Set.of(voceDsp.getRicambio()),
                    LocalDate.of(2026, 12, 2));
            s4.registraOrdine(ordine);
            schedaRepo.salva(s4);
            assertNotNull(ordine.getIdOrdine());

            OrdineAcquisto ordinePerId = ordineRepo.trovaPerId(ordine.getIdOrdine());
            assertNotNull(ordinePerId);
            assertEquals(StatoOrdine.IN_CORSO, ordinePerId.getStatoOrdine());
            assertEquals(idScheda, ordinePerId.getSchedaAssociata().getIdScheda());
            assertEquals(1, ordinePerId.getRicambiOrdinati().size());

            OrdineAcquisto ordinePerScheda = ordineRepo.trovaPerScheda(idScheda);
            assertNotNull(ordinePerScheda);
            assertEquals(ordine.getIdOrdine(), ordinePerScheda.getIdOrdine());

            // 6. Ricezione ordine -> IN_RIPARAZIONE -> aggiornaSeriale -> RIPARATA -> CHIUSA
            SchedaRiparazione s5 = schedaRepo.trovaPerId(idScheda);
            s5.registraRicezioneOrdine();
            s5.aggiornaSeriale("SN-NEW-999");
            s5.chiudiRiparazione();
            Pagamento saldoFinale = s5.consegna();
            LocalDate dataChiusuraAttesa = s5.getDataChiusura();
            LocalDate dataRicezioneAttesa = s5.getOrdineAcquisto().getDataRicezione();
            schedaRepo.salva(s5);

            // Verifica saldo: (50.00 manodopera + 120.00 display) - 10.00 diagnosi = 160.00 EUR
            assertEquals(new BigDecimal("160.00"), saldoFinale.getImporto());
            assertEquals(TipoPagamento.SALDO_FINALE, saldoFinale.getTipo());

            // Ricaricamento finale da DB e verifica integrità completa
            SchedaRiparazione finale = schedaRepo.trovaPerId(idScheda);
            assertNotNull(finale);
            assertEquals(StatoScheda.CHIUSA, finale.getStatoCorrente());
            assertEquals(dataChiusuraAttesa, finale.getDataChiusura());
            assertEquals("SN-NEW-999", finale.getDispositivo().getSeriale());
            assertFalse(dispositivoRepo.esisteSeriale("SN-OLD-001"));
            assertTrue(dispositivoRepo.esisteSeriale("SN-NEW-999"));
            assertEquals(2, finale.getPagamenti().size());
            assertEquals(new BigDecimal("160.00"), finale.getPagamenti().get(1).getImporto());
            assertNotNull(finale.getOrdineAcquisto());
            assertEquals(StatoOrdine.RICEVUTO, finale.getOrdineAcquisto().getStatoOrdine());
            assertEquals(dataRicezioneAttesa, finale.getOrdineAcquisto().getDataRicezione());
            assertTrue(finale.getStoricoStati().size() >= 7);

            // Verifica ricerche trovaPerStato, trovaPerCodiceFiscale, trovaPerSeriale
            assertEquals(1, schedaRepo.trovaPerStato(StatoScheda.CHIUSA).size());
            assertEquals(0, schedaRepo.trovaPerStato(StatoScheda.IN_RIPARAZIONE).size());
            assertEquals(1, schedaRepo.trovaPerCodiceFiscale(CF_MARIO).size());
            assertEquals(1, schedaRepo.trovaPerSeriale("SN-NEW-999").size());
            assertEquals(0, schedaRepo.trovaPerSeriale("SN-OLD-001").size());
        }
    }

    @Test
    public void schedaRepositorySalvaShouldRollbackAtomicallyOnSqlFailure() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteClienteRepository clienteRepo = new SqliteClienteRepository(db);
            SqliteDispositivoRepository dispositivoRepo = new SqliteDispositivoRepository(db);
            SqliteRicambioRepository ricambioRepo = new SqliteRicambioRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            Cliente c1 = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            Cliente c2 = new Cliente("Luca", "Verdi", CF_LUCA, "3339876543", "luca@example.com");
            clienteRepo.salva(c1);
            clienteRepo.salva(c2);

            Dispositivo d1 = new Dispositivo("SN-AAA", "Apple", "iPhone 13", c1);
            Dispositivo d2 = new Dispositivo("SN-BBB", "Samsung", "S24", c2);
            dispositivoRepo.salva(d1);
            dispositivoRepo.salva(d2);

            Ricambio batteria = new Ricambio("BAT-RB", "Batteria", QualitaRicambio.ORIGINALE,
                    new BigDecimal("40.00"), 2, Reperibilita.DISPONIBILE);
            ricambioRepo.salva(batteria);

            SchedaRiparazione scheda = new SchedaRiparazione(d1, "Guasto audio", LocalDate.of(2026, 12, 1));
            scheda.avviaDiagnosi();
            scheda.registraDiagnosi("Serve batteria");
            scheda.impostaCostoManodopera(new BigDecimal("30.00"));
            scheda.aggiungiRicambio(batteria);
            scheda.inviaPreventivo();
            scheda.approvaPreventivo();
            schedaRepo.salva(scheda);

            // Stato salvato: IN_RIPARAZIONE, seriale SN-AAA, BAT-RB giacenza 1
            assertEquals(1, ricambioRepo.trovaPerCodice("BAT-RB").getGiacenza());

            // Ora proviamo a salvare la scheda impostando il seriale uguale a quello di d2 ("SN-BBB")
            // per forzare una violazione UNIQUE in transazione e verificare il rollback atomico (AD-03)
            SchedaRiparazione caricata = schedaRepo.trovaPerId(scheda.getIdScheda());
            caricata.aggiornaSeriale("SN-BBB");
            caricata.chiudiRiparazione();

            assertThrows(PersistenzaException.class, () -> schedaRepo.salva(caricata));

            // Nessuna modifica parziale deve essere stata committata su DB
            SchedaRiparazione dopoRollback = schedaRepo.trovaPerId(scheda.getIdScheda());
            assertEquals(StatoScheda.IN_RIPARAZIONE, dopoRollback.getStatoCorrente());
            assertEquals("SN-AAA", dopoRollback.getDispositivo().getSeriale());
            assertEquals(1, ricambioRepo.trovaPerCodice("BAT-RB").getGiacenza());
        }
    }

    @Test
    public void ordineRepositorySalvaShouldUpdateExistingOrderAndPersistItems() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteRicambioRepository ricambioRepo = new SqliteRicambioRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);
            SqliteOrdineRepository ordineRepo = new SqliteOrdineRepository(db);

            Ricambio r = new Ricambio("LCD-99", "Pannello LCD", QualitaRicambio.COMPATIBILE,
                    new BigDecimal("85.00"), 0, Reperibilita.ORDINABILE);
            ricambioRepo.salva(r);

            Cliente c = new Cliente("Luca", "Verdi", CF_LUCA, "3339876543", "luca@example.com");
            Dispositivo d = new Dispositivo("SN-ORD-1", "Dell", "XPS 13", c);
            SchedaRiparazione s = new SchedaRiparazione(d, "Schermo nero", LocalDate.of(2026, 12, 1));
            s.avviaDiagnosi();
            s.registraDiagnosi("LCD rotto");
            s.impostaCostoManodopera(new BigDecimal("40.00"));
            s.aggiungiRicambio(r);
            s.inviaPreventivo();
            s.approvaPreventivo();
            schedaRepo.salva(s);

            OrdineAcquisto ordine = new OrdineAcquisto(s, Set.of(r), LocalDate.of(2026, 12, 2));
            ordineRepo.salva(ordine);
            assertNotNull(ordine.getIdOrdine());

            ordine.registraRicezione(LocalDate.of(2026, 12, 4));
            ordineRepo.salva(ordine);

            OrdineAcquisto ricaricato = ordineRepo.trovaPerId(ordine.getIdOrdine());
            assertNotNull(ricaricato);
            assertEquals(StatoOrdine.RICEVUTO, ricaricato.getStatoOrdine());
            assertEquals(LocalDate.of(2026, 12, 4), ricaricato.getDataRicezione());
            assertNull(ordineRepo.trovaPerId(999999));
            assertNull(ordineRepo.trovaPerScheda(999999));
        }
    }

    @Test
    public void codiceFiscaleLookupAndUniquenessShouldBeCaseInsensitive() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteClienteRepository clienteRepo = new SqliteClienteRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            String cfLower = CF_MARIO.toLowerCase();
            Cliente mario = new Cliente("Mario", "Rossi", cfLower, "3331234567", "mario@example.com");
            clienteRepo.salva(mario);

            assertNotNull(clienteRepo.trovaPerCodiceFiscale(CF_MARIO));
            assertNotNull(clienteRepo.trovaPerCodiceFiscale(cfLower));

            // Duplicato con case diverso deve fallire per UNIQUE COLLATE NOCASE
            Cliente dupUpper = new Cliente("Altro", "Utente", CF_MARIO, "3330000000", "altro@example.com");
            assertThrows(PersistenzaException.class, () -> clienteRepo.salva(dupUpper));

            Dispositivo disp = new Dispositivo("SN-CASE-1", "Apple", "iPhone", mario);
            SchedaRiparazione scheda = new SchedaRiparazione(disp, "Audio muto", LocalDate.of(2026, 12, 1));
            schedaRepo.salva(scheda);

            assertEquals(1, schedaRepo.trovaPerCodiceFiscale(CF_MARIO).size());
            assertEquals(1, schedaRepo.trovaPerCodiceFiscale(cfLower).size());
        }
    }

    @Test
    public void salvaSchedaShouldNotOverwriteConcurrentRifornimentoAndShouldReleaseOnAnnullataOnlyOnce() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteRicambioRepository ricambioRepo = new SqliteRicambioRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            Ricambio batteria = new Ricambio("BAT-LU", "Batteria", QualitaRicambio.ORIGINALE,
                    new BigDecimal("40.00"), 1, Reperibilita.DISPONIBILE);
            ricambioRepo.salva(batteria);

            Cliente c = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            Dispositivo d = new Dispositivo("SN-LU-1", "Apple", "iPhone 15", c);
            SchedaRiparazione s = new SchedaRiparazione(d, "Batteria scarica", LocalDate.of(2026, 12, 1));
            s.avviaDiagnosi();
            s.registraDiagnosi("Sostituire batteria");
            s.impostaCostoManodopera(new BigDecimal("30.00"));
            s.aggiungiRicambio(ricambioRepo.trovaPerCodice("BAT-LU"));
            s.inviaPreventivo();
            s.approvaPreventivo();
            schedaRepo.salva(s);

            // Giacenza su DB dopo impegno: 0
            assertEquals(0, ricambioRepo.trovaPerCodice("BAT-LU").getGiacenza());

            // Rifornimento concorrente a catalogo (+10 pezzi) mentre la scheda in memoria ha ancora copia vecchia
            Ricambio daCatalogo = ricambioRepo.trovaPerCodice("BAT-LU");
            daCatalogo.rifornisci(10);
            ricambioRepo.salva(daCatalogo);
            assertEquals(10, ricambioRepo.trovaPerCodice("BAT-LU").getGiacenza());

            // Chiusura della scheda (che in memoria ha ancora la copia vecchia con giacenza 0): nessun Lost Update!
            s.chiudiRiparazione();
            s.consegna();
            schedaRepo.salva(s);
            assertEquals(10, ricambioRepo.trovaPerCodice("BAT-LU").getGiacenza(),
                    "Il salvataggio della scheda non deve sovrascrivere rifornimenti gia' presenti sul catalogo");

            // Test rilascio +1 all'ingresso in ANNULLATA e nessun doppio rilascio alla consegna (ANNULLATA -> CHIUSA)
            Dispositivo d2 = new Dispositivo("SN-ANN-1", "Samsung", "S24", c);
            SchedaRiparazione s2 = new SchedaRiparazione(d2, "Non carica", LocalDate.of(2026, 12, 2));
            s2.avviaDiagnosi();
            s2.registraDiagnosi("Serve batteria");
            s2.impostaCostoManodopera(new BigDecimal("25.00"));
            s2.aggiungiRicambio(ricambioRepo.trovaPerCodice("BAT-LU"));
            schedaRepo.salva(s2);
            assertEquals(9, ricambioRepo.trovaPerCodice("BAT-LU").getGiacenza());

            SchedaRiparazione s2Caricata = schedaRepo.trovaPerId(s2.getIdScheda());
            s2Caricata.rinuncia();
            schedaRepo.salva(s2Caricata);
            assertEquals(StatoScheda.ANNULLATA, schedaRepo.trovaPerId(s2.getIdScheda()).getStatoCorrente());
            assertEquals(10, ricambioRepo.trovaPerCodice("BAT-LU").getGiacenza(),
                    "L'ingresso in ANNULLATA deve rilasciare +1 per il ricambio impegnato");

            // Consegna da ANNULLATA -> CHIUSA non deve rilasciare nuovamente (+1)
            SchedaRiparazione s2Annullata = schedaRepo.trovaPerId(s2.getIdScheda());
            s2Annullata.consegna();
            schedaRepo.salva(s2Annullata);
            assertEquals(StatoScheda.CHIUSA, schedaRepo.trovaPerId(s2.getIdScheda()).getStatoCorrente());
            assertEquals(10, ricambioRepo.trovaPerCodice("BAT-LU").getGiacenza(),
                    "La consegna da ANNULLATA a CHIUSA non deve causare un secondo rilascio");
        }
    }

    @Test
    public void rollbackOnNewEntitiesShouldKeepInMemoryIdsNullAndRejectCrossOwnerSerialeHijack() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteClienteRepository clienteRepo = new SqliteClienteRepository(db);
            SqliteDispositivoRepository dispositivoRepo = new SqliteDispositivoRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            Cliente proprietarioOriginale = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            clienteRepo.salva(proprietarioOriginale);
            Dispositivo dispOriginale = new Dispositivo("SN-OWNED", "Apple", "iPhone 14", proprietarioOriginale);
            dispositivoRepo.salva(dispOriginale);

            // Nuovo cliente + nuovo oggetto Dispositivo (id == null) con seriale gia' di un altro cliente
            Cliente altroCliente = new Cliente("Luca", "Verdi", CF_LUCA, "3339876543", "luca@example.com");
            Dispositivo dispConflitto = new Dispositivo("SN-OWNED", "Samsung", "Fake", altroCliente);
            SchedaRiparazione schedaNuova = new SchedaRiparazione(dispConflitto, "Guasto", LocalDate.of(2026, 12, 1));

            assertThrows(PersistenzaException.class, () -> schedaRepo.salva(schedaNuova));

            // Dopo rollback, nessun ID generato deve rimanere valorizzato sugli oggetti in memoria
            assertNull(altroCliente.getIdCliente(), "idCliente deve restare null dopo rollback");
            assertNull(dispConflitto.getIdDispositivo(), "idDispositivo deve restare null dopo rollback");
            assertNull(schedaNuova.getIdScheda(), "idScheda deve restare null dopo rollback");
            assertNull(clienteRepo.trovaPerCodiceFiscale(CF_LUCA), "Il cliente non deve essere stato committato");

            // Il proprietario originale del seriale non deve essere stato sovrascritto
            Dispositivo verificato = dispositivoRepo.trovaPerSeriale("SN-OWNED");
            assertEquals(CF_MARIO, verificato.getProprietario().getCodiceFiscale());
            assertEquals("Apple", verificato.getMarca());
        }
    }

    @Test
    public void trovaPerIdOnClosedSchedaShouldPreserveDispositivoHaSchedaAttiva() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            Cliente c = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            Dispositivo d = new Dispositivo("SN-HIST-1", "Apple", "MacBook", c);

            // Prima scheda portata a CHIUSA
            SchedaRiparazione chiusa = new SchedaRiparazione(d, "Primo guasto", LocalDate.of(2026, 11, 1));
            chiusa.rinuncia();
            chiusa.consegna();
            schedaRepo.salva(chiusa);

            // Seconda scheda attiva sullo stesso dispositivo
            SchedaRiparazione attiva = new SchedaRiparazione(d, "Secondo guasto", LocalDate.of(2026, 12, 1));
            schedaRepo.salva(attiva);

            SchedaRiparazione chiusaRicaricata = schedaRepo.trovaPerId(chiusa.getIdScheda());
            assertNotNull(chiusaRicaricata);
            assertEquals(StatoScheda.CHIUSA, chiusaRicaricata.getStatoCorrente());
            assertTrue(chiusaRicaricata.getDispositivo().haSchedaAttiva(),
                    "trovaPerId deve idratare lo storico completo del dispositivo per haSchedaAttiva()");

            // Anche trovaPerSeriale e trovaPerCodiceFiscale devono condividere l'istanza Dispositivo
            List<SchedaRiparazione> perSeriale = schedaRepo.trovaPerSeriale("SN-HIST-1");
            assertEquals(2, perSeriale.size());
            assertTrue(perSeriale.get(0).getDispositivo() == perSeriale.get(1).getDispositivo());
            assertTrue(perSeriale.get(0).getDispositivo().haSchedaAttiva());

            List<SchedaRiparazione> perCf = schedaRepo.trovaPerCodiceFiscale(CF_MARIO);
            assertEquals(2, perCf.size());
            assertTrue(perCf.get(0).getDispositivo().getProprietario() == perCf.get(1).getDispositivo().getProprietario());
        }
    }

    @Test
    public void directTransitionThroughAnnullataToChiusaShouldReleaseStockAndKeepPaymentIdStable() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteRicambioRepository ricambioRepo = new SqliteRicambioRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            Ricambio batteria = new Ricambio("BAT-DIR", "Batteria", QualitaRicambio.ORIGINALE,
                    new BigDecimal("40.00"), 1, Reperibilita.DISPONIBILE);
            ricambioRepo.salva(batteria);

            Cliente c = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            Dispositivo d = new Dispositivo("SN-DIR-1", "Apple", "iPhone 15", c);
            SchedaRiparazione s = new SchedaRiparazione(d, "Schermo rotto", LocalDate.of(2026, 12, 1));
            s.avviaDiagnosi();
            s.registraDiagnosi("Serve batteria");
            s.impostaCostoManodopera(new BigDecimal("30.00"));
            s.aggiungiRicambio(ricambioRepo.trovaPerCodice("BAT-DIR"));
            schedaRepo.salva(s);

            Integer idPagamentoIniziale = s.getPagamenti().get(0).getIdPagamento();
            assertNotNull(idPagamentoIniziale);
            assertEquals(0, ricambioRepo.trovaPerCodice("BAT-DIR").getGiacenza());

            // Passaggio diretto IN_DIAGNOSI -> ANNULLATA -> CHIUSA prima di chiamare salva()
            SchedaRiparazione caricata = schedaRepo.trovaPerId(s.getIdScheda());
            assertEquals(idPagamentoIniziale, caricata.getPagamenti().get(0).getIdPagamento());
            caricata.rinuncia();
            caricata.consegna();
            schedaRepo.salva(caricata);

            assertEquals(1, ricambioRepo.trovaPerCodice("BAT-DIR").getGiacenza(),
                    "Il passaggio diretto ANNULLATA -> CHIUSA prima di salva() deve comunque rilasciare +1");
            assertEquals(Reperibilita.DISPONIBILE, ricambioRepo.trovaPerCodice("BAT-DIR").getReperibilita());

            // Verifica che idPagamento della quota diagnosi sia rimasto stabile
            SchedaRiparazione finale = schedaRepo.trovaPerId(s.getIdScheda());
            assertEquals(idPagamentoIniziale, finale.getPagamenti().get(0).getIdPagamento(),
                    "L'id del pagamento gia' salvato non deve cambiare ad ogni salva(scheda)");
        }
    }

    @Test
    public void concurrentLastItemEngagementShouldFailSecondSaveAndPreventDoubleAllocation() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteRicambioRepository ricambioRepo = new SqliteRicambioRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            Ricambio ultimoPezzo = new Ricambio("RIC-LAST", "Connettore USB-C", QualitaRicambio.ORIGINALE,
                    new BigDecimal("25.00"), 1, Reperibilita.DISPONIBILE);
            ricambioRepo.salva(ultimoPezzo);

            Cliente c1 = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            Cliente c2 = new Cliente("Luca", "Verdi", CF_LUCA, "3339876543", "luca@example.com");
            SchedaRiparazione s1 = new SchedaRiparazione(
                    new Dispositivo("SN-RACE-1", "Apple", "iPhone", c1), "Porta rotta", LocalDate.of(2026, 12, 1));
            SchedaRiparazione s2 = new SchedaRiparazione(
                    new Dispositivo("SN-RACE-2", "Samsung", "S24", c2), "Porta rotta", LocalDate.of(2026, 12, 1));
            s1.avviaDiagnosi();
            s1.registraDiagnosi("Connettore");
            s2.avviaDiagnosi();
            s2.registraDiagnosi("Connettore");
            schedaRepo.salva(s1);
            schedaRepo.salva(s2);

            // Entrambe le schede leggono lo stesso ultimo pezzo (giacenza = 1) e lo impegnano in memoria
            Ricambio copia1 = ricambioRepo.trovaPerCodice("RIC-LAST");
            Ricambio copia2 = ricambioRepo.trovaPerCodice("RIC-LAST");
            s1.aggiungiRicambio(copia1);
            s2.aggiungiRicambio(copia2);

            // Il primo salvataggio impegna l'ultimo pezzo (giacenza -> 0)
            schedaRepo.salva(s1);
            assertEquals(0, ricambioRepo.trovaPerCodice("RIC-LAST").getGiacenza());

            // Il secondo salvataggio deve fallire e fare rollback (niente doppia assegnazione)
            assertThrows(PersistenzaException.class, () -> schedaRepo.salva(s2));
            assertEquals(0, ricambioRepo.trovaPerCodice("RIC-LAST").getGiacenza());
            assertNull(schedaRepo.trovaPerId(s2.getIdScheda()).getPreventivo());
        }
    }

    @Test
    public void closingSchedaShouldNotOverwriteCatalogReperibilitaAndUnknownIdUpdateShouldFail() {
        try (DatabaseManager db = new DatabaseManager(":memory:")) {
            SqliteClienteRepository clienteRepo = new SqliteClienteRepository(db);
            SqliteRicambioRepository ricambioRepo = new SqliteRicambioRepository(db);
            SqliteSchedaRepository schedaRepo = new SqliteSchedaRepository(db);

            Ricambio dispPart = new Ricambio("DSP-REP", "Display", QualitaRicambio.ORIGINALE,
                    new BigDecimal("100.00"), 0, Reperibilita.ORDINABILE);
            ricambioRepo.salva(dispPart);

            Cliente c = new Cliente("Mario", "Rossi", CF_MARIO, "3331234567", "mario@example.com");
            Dispositivo d = new Dispositivo("SN-REP-1", "Apple", "iPhone", c);
            SchedaRiparazione s = new SchedaRiparazione(d, "Display rotto", LocalDate.of(2026, 12, 1));
            s.avviaDiagnosi();
            s.registraDiagnosi("Display");
            s.impostaCostoManodopera(new BigDecimal("40.00"));
            s.aggiungiRicambio(ricambioRepo.trovaPerCodice("DSP-REP"));
            s.inviaPreventivo();
            s.approvaPreventivo();
            OrdineAcquisto ord = new OrdineAcquisto(s, Set.of(dispPart), LocalDate.of(2026, 12, 2));
            s.registraOrdine(ord);
            s.registraRicezioneOrdine();
            schedaRepo.salva(s);

            // Il catalogo ora cambia reperibilita' del ricambio a FUORI_PRODUZIONE
            Ricambio aCatalogo = ricambioRepo.trovaPerCodice("DSP-REP");
            aCatalogo.segnaFuoriProduzione();
            ricambioRepo.salva(aCatalogo);
            assertEquals(Reperibilita.FUORI_PRODUZIONE, ricambioRepo.trovaPerCodice("DSP-REP").getReperibilita());

            // La chiusura della scheda non deve sovrascrivere FUORI_PRODUZIONE con ORDINABILE
            s.chiudiRiparazione();
            s.consegna();
            schedaRepo.salva(s);
            assertEquals(Reperibilita.FUORI_PRODUZIONE, ricambioRepo.trovaPerCodice("DSP-REP").getReperibilita(),
                    "La chiusura scheda non deve sovrascrivere reperibilita' stantia sul catalogo");

            // UPDATE con ID inesistente deve sollevare PersistenzaException
            Cliente fantasma = new Cliente("Anna", "Neri", "NRANNA90C41F205K", "3330001111", "anna@example.com");
            fantasma.setIdCliente(99999);
            assertThrows(PersistenzaException.class, () -> clienteRepo.salva(fantasma));
        }
    }
}
