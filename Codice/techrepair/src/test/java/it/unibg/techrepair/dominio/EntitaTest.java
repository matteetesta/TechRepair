package it.unibg.techrepair.dominio;

import static it.unibg.techrepair.dominio.FixtureDominio.cliente;
import static it.unibg.techrepair.dominio.FixtureDominio.disponibile;
import static it.unibg.techrepair.dominio.FixtureDominio.euro;
import static it.unibg.techrepair.dominio.FixtureDominio.nuovaScheda;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Entita' di supporto del dominio: anagrafica (RF-01, RF-18), pagamenti (RD-03), cambi di stato, ordini di acquisto (RF-11) e voci di ricambio.
 */
public class EntitaTest {

    @Test
    public void clienteMemorizzaIDatiAnagrafici() {
        Cliente cliente = cliente();

        assertNull(cliente.getIdCliente());
        assertEquals("Mario", cliente.getNome());
        assertEquals("Rossi", cliente.getCognome());
        assertEquals(FixtureDominio.CODICE_FISCALE, cliente.getCodiceFiscale());
        assertEquals("+393331234567", cliente.getTelefono());
        assertEquals("mario.rossi@example.it", cliente.getEmail());
        assertTrue(cliente.getDispositivi().isEmpty());
    }

    @Test
    public void clienteRifiutaDatiNonValidi() {
        assertThrows(DatiNonValidiException.class, () -> new Cliente(" ", "Rossi", "RSSMRA80A01H501U", "0351234567", "a@b.it"));
        assertThrows(DatiNonValidiException.class, () -> new Cliente("Mario", null, "RSSMRA80A01H501U", "0351234567", "a@b.it"));
        assertThrows(DatiNonValidiException.class, () -> new Cliente("Mario", "Rossi", "RSSMRA80", "0351234567", "a@b.it"));
        assertThrows(DatiNonValidiException.class, () -> new Cliente("Mario", "Rossi", "RSSMRA80A01H501U", "035-1234567", "a@b.it"));
        assertThrows(DatiNonValidiException.class, () -> new Cliente("Mario", "Rossi", "RSSMRA80A01H501U", "0351234567", "ab.it"));
    }

    @Test
    public void dispositivoSiCollegaAlProprietario() {
        Cliente cliente = cliente();

        Dispositivo primo = new Dispositivo("SN-1", "Apple", "iPhone 13", cliente);
        Dispositivo secondo = new Dispositivo("SN-2", "Lenovo", "ThinkPad", cliente);

        assertSame(cliente, primo.getProprietario());
        assertEquals("SN-1", primo.getSeriale());
        assertEquals("Apple", primo.getMarca());
        assertEquals("iPhone 13", primo.getModello());
        assertEquals(Set.of(primo, secondo), cliente.getDispositivi());
        assertFalse(primo.haSchedaAttiva());
        assertNull(primo.getSchedaAttiva());
        assertThrows(UnsupportedOperationException.class, () -> cliente.getDispositivi().clear());
    }

    @Test
    public void dispositivoRifiutaDatiNonValidi() {
        Cliente cliente = cliente();

        assertThrows(DatiNonValidiException.class, () -> new Dispositivo(" ", "Apple", "iPhone", cliente));
        assertThrows(DatiNonValidiException.class, () -> new Dispositivo("SN-1", "", "iPhone", cliente));
        assertThrows(DatiNonValidiException.class, () -> new Dispositivo("SN-1", "Apple", null, cliente));
        assertThrows(DatiNonValidiException.class, () -> new Dispositivo("SN-1", "Apple", "iPhone", null));
        assertTrue(cliente.getDispositivi().isEmpty());
    }

    @Test
    public void unClienteHaSchedeAttiveSuDispositiviDiversi() {
        Cliente cliente = cliente();
        Dispositivo telefono = new Dispositivo("SN-1", "Apple", "iPhone", cliente);
        Dispositivo portatile = new Dispositivo("SN-2", "Lenovo", "ThinkPad", cliente);

        SchedaRiparazione primaScheda = new SchedaRiparazione(telefono, "Schermo", LocalDate.now());
        SchedaRiparazione secondaScheda = new SchedaRiparazione(portatile, "Tastiera", LocalDate.now());

        assertSame(primaScheda, telefono.getSchedaAttiva());
        assertSame(secondaScheda, portatile.getSchedaAttiva());
    }

    @Test
    public void pagamentoMemorizzaLImportoADueDecimali() {
        LocalDate oggi = LocalDate.now();

        Pagamento pagamento = new Pagamento(euro("15"), TipoPagamento.SALDO_FINALE, oggi);

        assertEquals(euro("15.00"), pagamento.getImporto());
        assertEquals(2, pagamento.getImporto().scale());
        assertEquals(TipoPagamento.SALDO_FINALE, pagamento.getTipo());
        assertEquals(oggi, pagamento.getData());
        assertNull(pagamento.getIdPagamento());
    }

    @Test
    public void pagamentoRifiutaImportiConPiuDiDueDecimaliEDatiMancanti() {
        LocalDate oggi = LocalDate.now();

        assertThrows(DatiNonValidiException.class, () -> new Pagamento(euro("1.005"), TipoPagamento.SALDO_FINALE, oggi));
        assertThrows(NullPointerException.class, () -> new Pagamento(null, TipoPagamento.SALDO_FINALE, oggi));
        assertThrows(NullPointerException.class, () -> new Pagamento(euro("1.00"), null, oggi));
        assertThrows(NullPointerException.class, () -> new Pagamento(euro("1.00"), TipoPagamento.SALDO_FINALE, null));
    }

    @Test
    public void cambioStatoConservaStatoEDataOra() {
        LocalDateTime adesso = LocalDateTime.now();

        CambioStato cambio = new CambioStato(StatoScheda.RIPARATA, adesso);

        assertEquals(StatoScheda.RIPARATA, cambio.getStato());
        assertEquals(adesso, cambio.getData());
    }

    @Test
    public void ordineAcquistoNasceInCorsoESiRiceveUnaSolaVolta() {
        SchedaRiparazione scheda = nuovaScheda();
        Ricambio ricambio = disponibile("R-1", "5.00", 1);
        LocalDate dataOrdine = LocalDate.now();

        OrdineAcquisto ordine = new OrdineAcquisto(scheda, Set.of(ricambio), dataOrdine);

        assertEquals(StatoOrdine.IN_CORSO, ordine.getStatoOrdine());
        assertFalse(ordine.isRicevuto());
        assertSame(scheda, ordine.getSchedaAssociata());
        assertEquals(dataOrdine, ordine.getDataOrdine());
        assertNull(ordine.getDataRicezione());
        assertEquals(Set.of(ricambio), ordine.getRicambiOrdinati());

        ordine.registraRicezione(dataOrdine.plusDays(2));

        assertTrue(ordine.isRicevuto());
        assertEquals(dataOrdine.plusDays(2), ordine.getDataRicezione());
        assertThrows(OperazioneNonConsentitaException.class, () -> ordine.registraRicezione(dataOrdine.plusDays(3)));
        assertThrows(UnsupportedOperationException.class, () -> ordine.getRicambiOrdinati().clear());
    }

    @Test
    public void ordineAcquistoRifiutaDatiNonValidi() {
        SchedaRiparazione scheda = nuovaScheda();
        LocalDate oggi = LocalDate.now();
        OrdineAcquisto ordine = new OrdineAcquisto(scheda, Set.of(disponibile("R-1", "5.00", 1)), oggi);

        assertThrows(OperazioneNonConsentitaException.class, () -> new OrdineAcquisto(scheda, Set.of(), oggi));
        assertThrows(OperazioneNonConsentitaException.class, () -> new OrdineAcquisto(scheda, null, oggi));
        assertThrows(NullPointerException.class, () -> new OrdineAcquisto(null, Set.of(disponibile("R-1", "5.00", 1)), oggi));
        assertThrows(DatiNonValidiException.class, () -> ordine.registraRicezione(oggi.minusDays(1)));
        assertFalse(ordine.isRicevuto());
    }

    @Test
    public void voceRicambioEsponeStatoRicambioEPrezzo() {
        Ricambio ricambio = disponibile("R-1", "12.30", 1);

        VoceRicambio voce = new VoceRicambio(ricambio, StatoVoce.DA_ORDINARE);

        assertFalse(voce.isImpegnato());
        assertSame(ricambio, voce.getRicambio());
        assertEquals(euro("12.30"), voce.getPrezzo());

        voce.segnaImpegnato();

        assertTrue(voce.isImpegnato());
        assertEquals(StatoVoce.IMPEGNATO, voce.getStato());
        assertEquals(1, ricambio.getGiacenza());
    }

    @Test
    public void leEccezioniDiDominioSonoNonControllateEConservanoIlMessaggio() {
        RuntimeException datiNonValidi = new DatiNonValidiException("campo obbligatorio");
        RuntimeException nonConsentita = new OperazioneNonConsentitaException("preventivo bloccato");

        assertEquals("campo obbligatorio", datiNonValidi.getMessage());
        assertEquals("preventivo bloccato", nonConsentita.getMessage());
        assertEquals(List.of(DatiNonValidiException.class, OperazioneNonConsentitaException.class),
                List.of(datiNonValidi.getClass(), nonConsentita.getClass()));
    }
}
