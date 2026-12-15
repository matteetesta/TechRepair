package it.unibg.techrepair.dominio;

import static it.unibg.techrepair.dominio.FixtureDominio.disponibile;
import static it.unibg.techrepair.dominio.FixtureDominio.dispositivo;
import static it.unibg.techrepair.dominio.FixtureDominio.esaurito;
import static it.unibg.techrepair.dominio.FixtureDominio.euro;
import static it.unibg.techrepair.dominio.FixtureDominio.fuoriProduzione;
import static it.unibg.techrepair.dominio.FixtureDominio.nuovaScheda;
import static it.unibg.techrepair.dominio.FixtureDominio.statiAttraversati;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Ciclo di vita della SchedaRiparazione: le 29 transizioni della state machine (Documento 4, sez. 2.3; Specifica sez. 5), le azioni di ingresso, il rilascio dei ricambi impegnati, le notifiche (Observer) e il saldo alla consegna (Strategy).
 * I numeri "T.." nei nomi dei gruppi richiamano le transizioni del Documento 4.
 */
public class SchedaRiparazioneTest {

    private OsservatoreRegistratore osservatore;

    @BeforeEach
    public void preparaOsservatore() {
        osservatore = new OsservatoreRegistratore();
    }

    /**
     * Scheda in IN_DIAGNOSI con diagnosi registrata e osservatore agganciato.
     */
    private SchedaRiparazione schedaInDiagnosi() {
        SchedaRiparazione scheda = FixtureDominio.nuovaScheda(osservatore);
        scheda.avviaDiagnosi();
        scheda.registraDiagnosi("Display danneggiato");
        return scheda;
    }

    /**
     * Scheda in IN_ATTESA_APPROVAZIONE con manodopera 15,00 e i ricambi indicati (disponibili).
     */
    private SchedaRiparazione schedaInviata(Ricambio... ricambi) {
        SchedaRiparazione scheda = schedaInDiagnosi();
        scheda.impostaCostoManodopera(euro("15.00"));
        for (Ricambio ricambio : ricambi) {
            scheda.aggiungiRicambio(ricambio);
        }
        scheda.inviaPreventivo();
        return scheda;
    }

    private static void assertStatoCoerente(SchedaRiparazione scheda, StatoScheda atteso) {
        assertEquals(atteso, scheda.getStatoCorrente());
        List<CambioStato> storico = scheda.getStoricoStati();
        assertEquals(atteso, storico.get(storico.size() - 1).getStato(), "L'ultimo CambioStato deve coincidere con statoCorrente");
    }

    @Nested
    public class CreazioneT1 {

        @Test
        public void creaLaSchedaInAccettataConIlPagamentoDiDiagnosi() {
            Dispositivo dispositivo = dispositivo();
            LocalDate ingresso = LocalDate.of(2026, 12, 1);

            SchedaRiparazione scheda = new SchedaRiparazione(dispositivo, "Non si accende", ingresso);

            assertStatoCoerente(scheda, StatoScheda.ACCETTATA);
            assertEquals(List.of(StatoScheda.ACCETTATA), statiAttraversati(scheda));
            assertNotNull(scheda.getStoricoStati().get(0).getData());
            assertEquals("Non si accende", scheda.getGuastoDichiarato());
            assertEquals(ingresso, scheda.getDataIngresso());
            assertNull(scheda.getDataChiusura());
            assertNull(scheda.getDiagnosiTecnica());
            assertNull(scheda.getPreventivo());
            assertNull(scheda.getOrdineAcquisto());
            assertTrue(scheda.isAttiva());
            assertSame(dispositivo, scheda.getDispositivo());
            assertSame(scheda, dispositivo.getSchedaAttiva());
            assertEquals(List.of(scheda), dispositivo.getStoricoSchede());

            assertEquals(1, scheda.getPagamenti().size());
            Pagamento diagnosi = scheda.getPagamenti().get(0);
            assertEquals(euro("10.00"), diagnosi.getImporto());
            assertEquals(TipoPagamento.DIAGNOSI_INIZIALE, diagnosi.getTipo());
            assertEquals(ingresso, diagnosi.getData());
        }

        @Test
        public void rifiutaUnaSecondaSchedaAttivaSulloStessoDispositivo() {
            Dispositivo dispositivo = dispositivo();
            new SchedaRiparazione(dispositivo, "Batteria", LocalDate.now());

            OperazioneNonConsentitaException e = assertThrows(OperazioneNonConsentitaException.class,
                    () -> new SchedaRiparazione(dispositivo, "Schermo", LocalDate.now()));
            assertEquals("Il dispositivo ha gia' una scheda attiva.", e.getMessage());
            assertEquals(1, dispositivo.getStoricoSchede().size());
        }

        @Test
        public void consenteUnaNuovaSchedaDopoLaChiusuraDellaPrecedente() {
            Dispositivo dispositivo = dispositivo();
            SchedaRiparazione prima = new SchedaRiparazione(dispositivo, "Batteria", LocalDate.now());
            prima.rinuncia();
            prima.consegna();

            SchedaRiparazione seconda = new SchedaRiparazione(dispositivo, "Schermo", LocalDate.now());

            assertFalse(prima.isAttiva());
            assertSame(seconda, dispositivo.getSchedaAttiva());
            assertEquals(List.of(prima, seconda), dispositivo.getStoricoSchede());
        }

        @Test
        public void rifiutaDatiObbligatoriMancanti() {
            assertThrows(DatiNonValidiException.class, () -> new SchedaRiparazione(dispositivo(), "  ", LocalDate.now()));
            assertThrows(DatiNonValidiException.class, () -> new SchedaRiparazione(null, "Schermo", LocalDate.now()));
        }
    }

    @Nested
    public class DaAccettataT2T3T4 {

        @Test
        public void t2AvviaDiagnosi() {
            SchedaRiparazione scheda = nuovaScheda();

            scheda.avviaDiagnosi();

            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            assertEquals(List.of(StatoScheda.ACCETTATA, StatoScheda.IN_DIAGNOSI), statiAttraversati(scheda));
        }

        @Test
        public void t3ImpostaCostoManodoperaCreaLaBozzaEPrendeInCarico() {
            SchedaRiparazione scheda = nuovaScheda();

            scheda.impostaCostoManodopera(euro("12.00"));

            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            assertEquals(StatoPreventivo.BOZZA, scheda.getPreventivo().getStatoPreventivo());
            assertEquals(euro("12.00"), scheda.getPreventivo().getCostoManodopera());
        }

        @Test
        public void t3CostoNonValidoLasciaLaSchedaInAccettata() {
            SchedaRiparazione scheda = nuovaScheda();

            assertThrows(DatiNonValidiException.class, () -> scheda.impostaCostoManodopera(euro("-5.00")));

            assertStatoCoerente(scheda, StatoScheda.ACCETTATA);
            assertNull(scheda.getPreventivo());
        }

        @Test
        public void t3AggiungiRicambioDisponibileLoImpegnaEPrendeInCarico() {
            SchedaRiparazione scheda = nuovaScheda();
            Ricambio ricambio = disponibile("R-1", "20.00", 2);

            scheda.aggiungiRicambio(ricambio);

            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            assertEquals(1, ricambio.getGiacenza());
            assertTrue(scheda.getPreventivo().getVociRicambio().get(0).isImpegnato());
        }

        @Test
        public void t3RicambioFuoriProduzionePassaDaInDiagnosiANonRiparabile() {
            SchedaRiparazione scheda = FixtureDominio.nuovaScheda(osservatore);

            scheda.aggiungiRicambio(fuoriProduzione("R-1", "20.00"));

            assertStatoCoerente(scheda, StatoScheda.NON_RIPARABILE);
            assertEquals(List.of(StatoScheda.ACCETTATA, StatoScheda.IN_DIAGNOSI, StatoScheda.NON_RIPARABILE), statiAttraversati(scheda));
            assertEquals(List.of(EventoScheda.RICAMBIO_FUORI_PRODUZIONE), osservatore.eventi());
        }

        @Test
        public void t4RinunciaAnnullaLaScheda() {
            SchedaRiparazione scheda = FixtureDominio.nuovaScheda(osservatore);

            scheda.rinuncia();

            assertStatoCoerente(scheda, StatoScheda.ANNULLATA);
            assertTrue(scheda.isAttiva());
            assertTrue(osservatore.eventi().isEmpty());
        }
    }

    @Nested
    public class DaInDiagnosiT5T11 {

        @Test
        public void t5RegistraDiagnosiRestaInDiagnosi() {
            SchedaRiparazione scheda = schedaInDiagnosi();

            scheda.registraDiagnosi("Connettore di ricarica ossidato");

            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            assertEquals("Connettore di ricarica ossidato", scheda.getDiagnosiTecnica());
            assertThrows(DatiNonValidiException.class, () -> scheda.registraDiagnosi(" "));
            assertEquals("Connettore di ricarica ossidato", scheda.getDiagnosiTecnica());
        }

        @Test
        public void t5ImpostaCostoManodoperaAggiornaLaBozza() {
            SchedaRiparazione scheda = schedaInDiagnosi();

            scheda.impostaCostoManodopera(euro("10.00"));
            scheda.impostaCostoManodopera(euro("18.00"));

            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            assertEquals(euro("18.00"), scheda.getPreventivo().getCostoManodopera());
            assertEquals(List.of(StatoScheda.ACCETTATA, StatoScheda.IN_DIAGNOSI), statiAttraversati(scheda));
        }

        @Test
        public void t5RimuoviRicambioRilasciaSoloGliImpegnati() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            Ricambio impegnato = disponibile("R-1", "20.00", 1);
            Ricambio daOrdinare = esaurito("R-2", "30.00");
            scheda.aggiungiRicambio(impegnato);
            scheda.aggiungiRicambio(daOrdinare);
            assertEquals(Reperibilita.DA_VERIFICARE, impegnato.getReperibilita());

            scheda.rimuoviRicambio(impegnato);
            scheda.rimuoviRicambio(daOrdinare);

            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            assertEquals(1, impegnato.getGiacenza());
            assertEquals(Reperibilita.DISPONIBILE, impegnato.getReperibilita());
            assertEquals(0, daOrdinare.getGiacenza());
            assertTrue(scheda.getPreventivo().getVociRicambio().isEmpty());
        }

        @Test
        public void t5RimuoviRicambioSenzaPreventivoSollevaDatiNonValidi() {
            SchedaRiparazione scheda = schedaInDiagnosi();

            assertThrows(DatiNonValidiException.class, () -> scheda.rimuoviRicambio(disponibile("R-1", "1.00", 1)));
        }

        @Test
        public void t6AggiungiRicambioImpegnaIDisponibiliEMarcaDaOrdinareGliEsauriti() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            Ricambio disponibile = disponibile("R-1", "20.00", 3);
            Ricambio esaurito = esaurito("R-2", "30.00");

            scheda.aggiungiRicambio(disponibile);
            scheda.aggiungiRicambio(esaurito);

            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            List<VoceRicambio> voci = scheda.getPreventivo().getVociRicambio();
            assertEquals(StatoVoce.IMPEGNATO, voci.get(0).getStato());
            assertEquals(StatoVoce.DA_ORDINARE, voci.get(1).getStato());
            assertEquals(2, disponibile.getGiacenza());
            assertEquals(0, esaurito.getGiacenza());
        }

        @Test
        public void t6RicambioDuplicatoSollevaDatiNonValidi() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            Ricambio ricambio = disponibile("R-1", "20.00", 3);
            scheda.aggiungiRicambio(ricambio);

            assertThrows(DatiNonValidiException.class, () -> scheda.aggiungiRicambio(ricambio));
            assertEquals(2, ricambio.getGiacenza());
        }

        @Test
        public void t7RichiediVerificaMagazzinoConRicambiDaOrdinare() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            scheda.aggiungiRicambio(esaurito("R-1", "30.00"));

            scheda.richiediVerificaMagazzino();

            assertStatoCoerente(scheda, StatoScheda.IN_VERIFICA_MAGAZZINO);
        }

        @Test
        public void t7RichiediVerificaMagazzinoSenzaRicambiDaOrdinareNonEConsentita() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            assertThrows(OperazioneNonConsentitaException.class, scheda::richiediVerificaMagazzino);

            scheda.aggiungiRicambio(disponibile("R-1", "20.00", 1));
            assertThrows(OperazioneNonConsentitaException.class, scheda::richiediVerificaMagazzino);
            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
        }

        @Test
        public void t9RicambioFuoriProduzioneRilasciaGliImpegnatiENotifica() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            Ricambio impegnato = disponibile("R-1", "20.00", 1);
            Ricambio daOrdinare = esaurito("R-2", "30.00");
            Ricambio fuoriProduzione = fuoriProduzione("R-3", "40.00");
            scheda.aggiungiRicambio(impegnato);
            scheda.aggiungiRicambio(daOrdinare);

            scheda.aggiungiRicambio(fuoriProduzione);

            assertStatoCoerente(scheda, StatoScheda.NON_RIPARABILE);
            assertEquals(1, impegnato.getGiacenza());
            assertEquals(Reperibilita.DISPONIBILE, impegnato.getReperibilita());
            assertEquals(0, daOrdinare.getGiacenza());
            assertEquals(2, scheda.getPreventivo().getVociRicambio().size());
            assertEquals(List.of(EventoScheda.RICAMBIO_FUORI_PRODUZIONE), osservatore.eventi());
            assertEquals(List.of(StatoScheda.NON_RIPARABILE), osservatore.statiAllaNotifica());
        }

        @Test
        public void t10InviaPreventivoNotificaEPortaInAttesaDiApprovazione() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            scheda.impostaCostoManodopera(euro("15.00"));
            scheda.aggiungiRicambio(disponibile("R-1", "20.00", 1));

            scheda.inviaPreventivo();

            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
            Preventivo preventivo = scheda.getPreventivo();
            assertEquals(StatoPreventivo.INVIATO, preventivo.getStatoPreventivo());
            assertEquals(LocalDate.now(), preventivo.getDataInvio());
            assertEquals(euro("35.00"), preventivo.calcolaTotale());
            assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO), osservatore.eventi());
            assertEquals(List.of(StatoScheda.IN_ATTESA_APPROVAZIONE), osservatore.statiAllaNotifica());
        }

        @Test
        public void t10InviaPreventivoDiSolaManodopera() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            scheda.impostaCostoManodopera(euro("5.00"));

            scheda.inviaPreventivo();

            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
        }

        @Test
        public void t10GuardiaIsInviabileLasciaLaSchedaInDiagnosi() {
            SchedaRiparazione senzaPreventivo = schedaInDiagnosi();
            assertThrows(OperazioneNonConsentitaException.class, senzaPreventivo::inviaPreventivo);

            SchedaRiparazione manodoperaZero = schedaInDiagnosi();
            manodoperaZero.impostaCostoManodopera(euro("0.00"));
            assertThrows(DatiNonValidiException.class, manodoperaZero::inviaPreventivo);

            SchedaRiparazione daVerificare = schedaInDiagnosi();
            daVerificare.aggiungiRicambio(esaurito("R-1", "30.00"));
            assertThrows(OperazioneNonConsentitaException.class, daVerificare::inviaPreventivo);

            for (SchedaRiparazione scheda : List.of(senzaPreventivo, manodoperaZero, daVerificare)) {
                assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            }
            assertEquals(StatoPreventivo.BOZZA, daVerificare.getPreventivo().getStatoPreventivo());
            assertTrue(osservatore.eventi().isEmpty());
        }

        @Test
        public void t11RinunciaRilasciaGliImpegnatiMaNonIDaOrdinare() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            Ricambio impegnato = disponibile("R-1", "20.00", 1);
            Ricambio daOrdinare = esaurito("R-2", "30.00");
            scheda.aggiungiRicambio(impegnato);
            scheda.aggiungiRicambio(daOrdinare);

            scheda.rinuncia();

            assertStatoCoerente(scheda, StatoScheda.ANNULLATA);
            assertEquals(1, impegnato.getGiacenza());
            assertEquals(0, daOrdinare.getGiacenza());
            assertTrue(osservatore.eventi().isEmpty());
        }
    }

    @Nested
    public class DaInVerificaMagazzinoT8T12T13 {

        private SchedaRiparazione scheda;
        private Ricambio impegnato;
        private Ricambio daOrdinare;

        @BeforeEach
        public void preparaScheda() {
            scheda = schedaInDiagnosi();
            impegnato = disponibile("R-1", "20.00", 1);
            daOrdinare = esaurito("R-2", "30.00");
            scheda.impostaCostoManodopera(euro("15.00"));
            scheda.aggiungiRicambio(impegnato);
            scheda.aggiungiRicambio(daOrdinare);
            scheda.richiediVerificaMagazzino();
        }

        @Test
        public void t8ConfermaRicambiOrdinabiliTornaInDiagnosiProntaPerLInvio() {
            scheda.confermaRicambiOrdinabili();

            assertStatoCoerente(scheda, StatoScheda.IN_DIAGNOSI);
            assertEquals(Reperibilita.ORDINABILE, daOrdinare.getReperibilita());
            assertTrue(scheda.getPreventivo().isInviabile());

            scheda.inviaPreventivo();
            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
            assertEquals(List.of(StatoScheda.ACCETTATA, StatoScheda.IN_DIAGNOSI, StatoScheda.IN_VERIFICA_MAGAZZINO,
                    StatoScheda.IN_DIAGNOSI, StatoScheda.IN_ATTESA_APPROVAZIONE), statiAttraversati(scheda));
        }

        @Test
        public void t12SegnalaFuoriProduzioneRilasciaGliImpegnatiENotifica() {
            scheda.segnalaFuoriProduzione(daOrdinare);

            assertStatoCoerente(scheda, StatoScheda.NON_RIPARABILE);
            assertEquals(Reperibilita.FUORI_PRODUZIONE, daOrdinare.getReperibilita());
            assertEquals(0, daOrdinare.getGiacenza());
            assertEquals(1, impegnato.getGiacenza());
            assertEquals(List.of(EventoScheda.RICAMBIO_FUORI_PRODUZIONE), osservatore.eventi());
        }

        @Test
        public void t12SegnalaFuoriProduzioneAggiornaAncheLIstanzaDellaVoce() {
            Ricambio caricatoDalCatalogo = esaurito("R-2", "30.00");

            scheda.segnalaFuoriProduzione(caricatoDalCatalogo);

            assertEquals(Reperibilita.FUORI_PRODUZIONE, caricatoDalCatalogo.getReperibilita());
            assertEquals(Reperibilita.FUORI_PRODUZIONE, daOrdinare.getReperibilita());
        }

        @Test
        public void t12IlRicambioDeveEssereTraIDaOrdinareDellaScheda() {
            assertThrows(OperazioneNonConsentitaException.class, () -> scheda.segnalaFuoriProduzione(impegnato));
            assertThrows(OperazioneNonConsentitaException.class, () -> scheda.segnalaFuoriProduzione(esaurito("R-9", "1.00")));

            assertStatoCoerente(scheda, StatoScheda.IN_VERIFICA_MAGAZZINO);
            assertEquals(Reperibilita.DA_VERIFICARE, daOrdinare.getReperibilita());
        }

        @Test
        public void t13RinunciaRilasciaGliImpegnati() {
            scheda.rinuncia();

            assertStatoCoerente(scheda, StatoScheda.ANNULLATA);
            assertEquals(1, impegnato.getGiacenza());
            assertEquals(0, daOrdinare.getGiacenza());
        }
    }

    @Nested
    public class DaInAttesaApprovazioneT14T21 {

        @Test
        public void t15ModificaConRicambiDisponibiliReinviaENotificaDiNuovo() {
            Ricambio vecchio = disponibile("R-1", "20.00", 1);
            SchedaRiparazione scheda = schedaInviata(vecchio);
            Ricambio nuovo = disponibile("R-2", "35.00", 4);

            scheda.modificaPreventivo(Set.of(nuovo), Set.of(vecchio), euro("20.00"));

            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
            assertEquals(1, vecchio.getGiacenza());
            assertEquals(3, nuovo.getGiacenza());
            Preventivo preventivo = scheda.getPreventivo();
            assertEquals(StatoPreventivo.INVIATO, preventivo.getStatoPreventivo());
            assertEquals(euro("55.00"), preventivo.calcolaTotale());
            assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO, EventoScheda.PREVENTIVO_INVIATO), osservatore.eventi());
            assertEquals(List.of(StatoScheda.ACCETTATA, StatoScheda.IN_DIAGNOSI, StatoScheda.IN_ATTESA_APPROVAZIONE,
                    StatoScheda.IN_ATTESA_APPROVAZIONE), statiAttraversati(scheda));
        }

        @Test
        public void t15ModificaDelSoloCostoDiManodopera() {
            SchedaRiparazione scheda = schedaInviata();

            scheda.modificaPreventivo(null, null, euro("9.00"));

            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
            assertEquals(euro("9.00"), scheda.getPreventivo().calcolaTotale());
            assertEquals(2, osservatore.eventi().size());
        }

        @Test
        public void t15CambioQualitaDaOriginaleACompatibile() {
            Ricambio originale = disponibile("DSP-O", "60.00", 1);
            SchedaRiparazione scheda = schedaInviata(originale);
            Ricambio compatibile = new Ricambio("DSP-C", "Display compatibile", QualitaRicambio.COMPATIBILE, euro("30.00"), 2, Reperibilita.DISPONIBILE);

            scheda.modificaPreventivo(Set.of(compatibile), Set.of(originale), null);

            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
            assertEquals(1, originale.getGiacenza());
            assertEquals(1, compatibile.getGiacenza());
            assertEquals(euro("45.00"), scheda.getPreventivo().calcolaTotale());
        }

        @Test
        public void t16ModificaConRicambioEsauritoRetrocedeInVerificaMagazzino() {
            Ricambio verificato = esaurito("R-1", "30.00");
            SchedaRiparazione scheda = schedaInDiagnosi();
            scheda.impostaCostoManodopera(euro("15.00"));
            scheda.aggiungiRicambio(verificato);
            scheda.richiediVerificaMagazzino();
            scheda.confermaRicambiOrdinabili();
            scheda.inviaPreventivo();
            Ricambio nuovoEsaurito = esaurito("R-2", "12.00");

            scheda.modificaPreventivo(Set.of(nuovoEsaurito), Set.of(), null);

            assertStatoCoerente(scheda, StatoScheda.IN_VERIFICA_MAGAZZINO);
            assertEquals(StatoPreventivo.BOZZA, scheda.getPreventivo().getStatoPreventivo());
            assertEquals(Set.of(verificato, nuovoEsaurito), scheda.getPreventivo().getRicambiDaOrdinare());
            assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO), osservatore.eventi());

            scheda.confermaRicambiOrdinabili();
            scheda.inviaPreventivo();
            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
            assertEquals(2, osservatore.eventi().size());
        }

        @Test
        public void t17ModificaConRicambioFuoriProduzioneRilasciaTuttiGliImpegnati() {
            Ricambio rimosso = disponibile("R-1", "20.00", 1);
            Ricambio mantenuto = disponibile("R-2", "25.00", 1);
            SchedaRiparazione scheda = schedaInviata(rimosso, mantenuto);
            Ricambio disponibileNuovo = disponibile("R-3", "5.00", 2);

            scheda.modificaPreventivo(Set.of(fuoriProduzione("R-4", "50.00"), disponibileNuovo), Set.of(rimosso), null);

            assertStatoCoerente(scheda, StatoScheda.NON_RIPARABILE);
            assertEquals(1, rimosso.getGiacenza());
            assertEquals(1, mantenuto.getGiacenza());
            assertEquals(2, disponibileNuovo.getGiacenza());
            assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO, EventoScheda.RICAMBIO_FUORI_PRODUZIONE), osservatore.eventi());
        }

        @Test
        public void t14ModificaNonValidaNonHaEffetti() {
            Ricambio presente = disponibile("R-1", "20.00", 1);
            SchedaRiparazione scheda = schedaInviata(presente);
            Ricambio nuovo = disponibile("R-2", "10.00", 1);

            assertThrows(DatiNonValidiException.class,
                    () -> scheda.modificaPreventivo(Set.of(nuovo), Set.of(esaurito("R-9", "1.00")), null));
            assertThrows(DatiNonValidiException.class,
                    () -> scheda.modificaPreventivo(Set.of(nuovo, presente), Set.of(), null));
            assertThrows(DatiNonValidiException.class,
                    () -> scheda.modificaPreventivo(Set.of(nuovo), Set.of(), euro("-1.00")));
            assertThrows(DatiNonValidiException.class,
                    () -> scheda.modificaPreventivo(Set.of(), Set.of(presente), euro("0.00")));

            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
            assertEquals(StatoPreventivo.INVIATO, scheda.getPreventivo().getStatoPreventivo());
            assertEquals(0, presente.getGiacenza());
            assertEquals(1, nuovo.getGiacenza());
            assertEquals(euro("35.00"), scheda.getPreventivo().calcolaTotale());
            assertEquals(1, osservatore.eventi().size());
        }

        @Test
        public void t18RifiutoAnnullaERilasciaSoloGliImpegnati() {
            Ricambio impegnato = disponibile("R-1", "20.00", 1);
            Ricambio daOrdinare = esaurito("R-2", "30.00");
            SchedaRiparazione scheda = schedaInDiagnosi();
            scheda.aggiungiRicambio(impegnato);
            scheda.aggiungiRicambio(daOrdinare);
            scheda.richiediVerificaMagazzino();
            scheda.confermaRicambiOrdinabili();
            scheda.inviaPreventivo();

            scheda.rifiutaPreventivo();

            assertStatoCoerente(scheda, StatoScheda.ANNULLATA);
            assertEquals(StatoPreventivo.RIFIUTATO, scheda.getPreventivo().getStatoPreventivo());
            assertEquals(LocalDate.now(), scheda.getPreventivo().getDataDecisione());
            assertEquals(1, impegnato.getGiacenza());
            assertEquals(0, daOrdinare.getGiacenza());
        }

        @Test
        public void t20ApprovazioneSenzaRicambiDaOrdinarePassaInRiparazione() {
            SchedaRiparazione scheda = schedaInviata(disponibile("R-1", "20.00", 1));

            scheda.approvaPreventivo();

            assertStatoCoerente(scheda, StatoScheda.IN_RIPARAZIONE);
            assertEquals(StatoPreventivo.APPROVATO, scheda.getPreventivo().getStatoPreventivo());
            assertEquals(LocalDate.now(), scheda.getPreventivo().getDataDecisione());
        }

        @Test
        public void t21ApprovazioneConRicambiDaOrdinarePassaInAttesaRicambi() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            scheda.aggiungiRicambio(esaurito("R-1", "30.00"));
            scheda.richiediVerificaMagazzino();
            scheda.confermaRicambiOrdinabili();
            scheda.inviaPreventivo();

            scheda.approvaPreventivo();

            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_RICAMBI);
        }

        @Test
        public void dopoLApprovazioneIlPreventivoNonSiModificaNeSiAnnulla() {
            SchedaRiparazione scheda = schedaInviata(disponibile("R-1", "20.00", 1));
            scheda.approvaPreventivo();

            assertThrows(OperazioneNonConsentitaException.class, () -> scheda.modificaPreventivo(Set.of(), Set.of(), euro("1.00")));
            assertThrows(OperazioneNonConsentitaException.class, scheda::rifiutaPreventivo);
            assertThrows(OperazioneNonConsentitaException.class, scheda::rinuncia);
            assertThrows(OperazioneNonConsentitaException.class, () -> scheda.getPreventivo().impostaCostoManodopera(euro("1.00")));
            assertStatoCoerente(scheda, StatoScheda.IN_RIPARAZIONE);
        }
    }

    @Nested
    public class DaInAttesaRicambiT22T23 {

        private SchedaRiparazione scheda;
        private Ricambio impegnato;
        private Ricambio daOrdinare;

        @BeforeEach
        public void preparaScheda() {
            impegnato = disponibile("R-1", "20.00", 1);
            daOrdinare = esaurito("R-2", "30.00");
            scheda = schedaInAttesaRicambi(impegnato, daOrdinare);
        }

        private SchedaRiparazione schedaInAttesaRicambi(Ricambio... ricambi) {
            SchedaRiparazione nuova = schedaInDiagnosi();
            for (Ricambio ricambio : ricambi) {
                nuova.aggiungiRicambio(ricambio);
            }
            nuova.richiediVerificaMagazzino();
            nuova.confermaRicambiOrdinabili();
            nuova.inviaPreventivo();
            nuova.approvaPreventivo();
            return nuova;
        }

        @Test
        public void t22RegistraOrdineRestaInAttesaRicambi() {
            OrdineAcquisto ordine = new OrdineAcquisto(scheda, scheda.getPreventivo().getRicambiDaOrdinare(), LocalDate.now());

            scheda.registraOrdine(ordine);

            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_RICAMBI);
            assertSame(ordine, scheda.getOrdineAcquisto());
            assertSame(scheda, ordine.getSchedaAssociata());
            assertEquals(StatoOrdine.IN_CORSO, ordine.getStatoOrdine());
            assertEquals(Set.of(daOrdinare), ordine.getRicambiOrdinati());
        }

        @Test
        public void t22UnSoloOrdinePerSchedaEAssociatoAQuellaScheda() {
            OrdineAcquisto ordine = new OrdineAcquisto(scheda, Set.of(daOrdinare), LocalDate.now());
            scheda.registraOrdine(ordine);

            assertThrows(OperazioneNonConsentitaException.class,
                    () -> scheda.registraOrdine(new OrdineAcquisto(scheda, Set.of(daOrdinare), LocalDate.now())));
            SchedaRiparazione altra = schedaInAttesaRicambi(esaurito("R-3", "5.00"));
            OperazioneNonConsentitaException e = assertThrows(OperazioneNonConsentitaException.class,
                    () -> altra.registraOrdine(new OrdineAcquisto(scheda, Set.of(daOrdinare), LocalDate.now())));
            assertTrue(e.getMessage().contains("altra scheda"));
            assertNull(altra.getOrdineAcquisto());
            assertSame(ordine, scheda.getOrdineAcquisto());
        }

        @Test
        public void t23RicezioneAssegnaIRicambiSenzaToccareLaGiacenzaEPassaInRiparazione() {
            OrdineAcquisto ordine = new OrdineAcquisto(scheda, scheda.getPreventivo().getRicambiDaOrdinare(), LocalDate.now());
            scheda.registraOrdine(ordine);

            scheda.registraRicezioneOrdine();

            assertStatoCoerente(scheda, StatoScheda.IN_RIPARAZIONE);
            assertTrue(ordine.isRicevuto());
            assertEquals(LocalDate.now(), ordine.getDataRicezione());
            assertFalse(scheda.getPreventivo().haVociDaOrdinare());
            assertEquals(0, daOrdinare.getGiacenza());
            assertEquals(0, impegnato.getGiacenza());
        }

        @Test
        public void t23RicezioneSenzaOrdineNonEConsentita() {
            assertThrows(OperazioneNonConsentitaException.class, scheda::registraRicezioneOrdine);
            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_RICAMBI);
            assertTrue(scheda.getPreventivo().haVociDaOrdinare());
        }
    }

    @Nested
    public class DaInRiparazioneT24T25 {

        private SchedaRiparazione scheda;

        @BeforeEach
        public void preparaScheda() {
            scheda = schedaInviata(disponibile("R-1", "20.00", 1));
            scheda.approvaPreventivo();
        }

        @Test
        public void t24AggiornaSerialeRestaInRiparazione() {
            scheda.aggiornaSeriale("SN-NUOVO");

            assertStatoCoerente(scheda, StatoScheda.IN_RIPARAZIONE);
            assertEquals("SN-NUOVO", scheda.getDispositivo().getSeriale());
            assertThrows(DatiNonValidiException.class, () -> scheda.aggiornaSeriale(" "));
            assertEquals("SN-NUOVO", scheda.getDispositivo().getSeriale());
        }

        @Test
        public void t25ChiudiRiparazioneNotificaIlCompletamento() {
            scheda.chiudiRiparazione();

            assertStatoCoerente(scheda, StatoScheda.RIPARATA);
            assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO, EventoScheda.RIPARAZIONE_COMPLETATA), osservatore.eventi());
            assertEquals(StatoScheda.RIPARATA, osservatore.statiAllaNotifica().get(1));
        }
    }

    @Nested
    public class ConsegnaT26T28 {

        @ParameterizedTest(name = "manodopera {0} + ricambio {1} -> saldo {2}")
        @CsvSource({
            "5.00, 20.00, 15.00",
            "0.00, 10.00, 0.00",
            "7.00, , 0.00",
            "10.00, , 0.00",
            "10.01, , 0.01"
        })
        public void t26RiparataSaldoMaxZeroTotaleMenoDieci(String manodopera, String prezzoRicambio, String saldoAtteso) {
            SchedaRiparazione scheda = schedaInDiagnosi();
            scheda.impostaCostoManodopera(euro(manodopera));
            if (prezzoRicambio != null) {
                scheda.aggiungiRicambio(disponibile("R-1", prezzoRicambio, 1));
            }
            scheda.inviaPreventivo();
            scheda.approvaPreventivo();
            scheda.chiudiRiparazione();

            Pagamento saldo = scheda.consegna();

            assertEquals(euro(saldoAtteso), saldo.getImporto());
            assertEquals(TipoPagamento.SALDO_FINALE, saldo.getTipo());
            assertChiusaConPagamento(scheda, saldo);
        }

        @Test
        public void t27AnnullataSaldoZero() {
            SchedaRiparazione scheda = schedaInviata(disponibile("R-1", "80.00", 1));
            scheda.rifiutaPreventivo();

            Pagamento saldo = scheda.consegna();

            assertEquals(euro("0.00"), saldo.getImporto());
            assertEquals(TipoPagamento.SALDO_FINALE, saldo.getTipo());
            assertChiusaConPagamento(scheda, saldo);
        }

        @Test
        public void t27AnnullataSenzaPreventivoSaldoZero() {
            SchedaRiparazione scheda = nuovaScheda();
            scheda.rinuncia();

            assertEquals(euro("0.00"), scheda.consegna().getImporto());
            assertStatoCoerente(scheda, StatoScheda.CHIUSA);
        }

        @Test
        public void t28NonRiparabileRimborsoDiDieciEuro() {
            SchedaRiparazione scheda = schedaInDiagnosi();
            scheda.impostaCostoManodopera(euro("30.00"));
            scheda.aggiungiRicambio(fuoriProduzione("R-1", "50.00"));

            Pagamento rimborso = scheda.consegna();

            assertEquals(euro("-10.00"), rimborso.getImporto());
            assertEquals(TipoPagamento.RIMBORSO, rimborso.getTipo());
            assertChiusaConPagamento(scheda, rimborso);
        }

        @Test
        public void laConsegnaNonEConsentitaNegliStatiNonConclusi() {
            SchedaRiparazione scheda = schedaInviata(disponibile("R-1", "20.00", 1));

            OperazioneNonConsentitaException e = assertThrows(OperazioneNonConsentitaException.class, scheda::consegna);

            assertTrue(e.getMessage().contains("IN_ATTESA_APPROVAZIONE"));
            assertEquals(1, scheda.getPagamenti().size());
            assertStatoCoerente(scheda, StatoScheda.IN_ATTESA_APPROVAZIONE);
        }

        @Test
        public void t29UnaSchedaChiusaNonAccettaAltriEventi() {
            SchedaRiparazione scheda = nuovaScheda();
            scheda.rinuncia();
            scheda.consegna();

            assertThrows(OperazioneNonConsentitaException.class, scheda::consegna);
            assertThrows(OperazioneNonConsentitaException.class, scheda::avviaDiagnosi);
            assertThrows(OperazioneNonConsentitaException.class, scheda::rinuncia);
            assertEquals(2, scheda.getPagamenti().size());
        }

        private void assertChiusaConPagamento(SchedaRiparazione scheda, Pagamento pagamento) {
            assertStatoCoerente(scheda, StatoScheda.CHIUSA);
            assertFalse(scheda.isAttiva());
            assertEquals(LocalDate.now(), scheda.getDataChiusura());
            assertEquals(2, scheda.getPagamenti().size());
            assertSame(pagamento, scheda.getPagamenti().get(1));
            assertEquals(LocalDate.now(), pagamento.getData());
            assertEquals(2, pagamento.getImporto().scale());
            assertNull(scheda.getDispositivo().getSchedaAttiva());
        }
    }

    @Nested
    public class Osservatori {

        @Test
        public void unOsservatoreRimossoNonRiceveNotifiche() {
            SchedaRiparazione scheda = FixtureDominio.nuovaScheda(osservatore);
            OsservatoreRegistratore secondo = new OsservatoreRegistratore();
            scheda.aggiungiOsservatore(secondo);
            scheda.rimuoviOsservatore(osservatore);
            scheda.avviaDiagnosi();
            scheda.impostaCostoManodopera(euro("5.00"));

            scheda.inviaPreventivo();

            assertTrue(osservatore.eventi().isEmpty());
            assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO), secondo.eventi());
        }

        @Test
        public void percorsoCompletoConLeTreNotifiche() {
            SchedaRiparazione riparata = schedaInviata(disponibile("R-1", "20.00", 1));
            riparata.approvaPreventivo();
            riparata.chiudiRiparazione();
            riparata.consegna();

            SchedaRiparazione nonRiparabile = schedaInDiagnosi();
            nonRiparabile.aggiungiRicambio(fuoriProduzione("R-2", "20.00"));

            assertEquals(List.of(EventoScheda.PREVENTIVO_INVIATO, EventoScheda.RIPARAZIONE_COMPLETATA,
                    EventoScheda.RICAMBIO_FUORI_PRODUZIONE), osservatore.eventi());
            assertEquals(List.of(StatoScheda.ACCETTATA, StatoScheda.IN_DIAGNOSI, StatoScheda.IN_ATTESA_APPROVAZIONE,
                    StatoScheda.IN_RIPARAZIONE, StatoScheda.RIPARATA, StatoScheda.CHIUSA), statiAttraversati(riparata));
        }
    }

    @Test
    public void leCollezioniEsposteNonSonoModificabili() {
        SchedaRiparazione scheda = nuovaScheda();

        assertThrows(UnsupportedOperationException.class, () -> scheda.getPagamenti().clear());
        assertThrows(UnsupportedOperationException.class, () -> scheda.getStoricoStati().clear());
        assertThrows(UnsupportedOperationException.class, () -> scheda.getDispositivo().getStoricoSchede().clear());
    }

    @Test
    public void ilCostoDiDiagnosiEDiDieciEuro() {
        assertEquals(new BigDecimal("10.00"), nuovaScheda().getPagamenti().get(0).getImporto());
    }
}
