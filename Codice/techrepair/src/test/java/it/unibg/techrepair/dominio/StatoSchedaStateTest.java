package it.unibg.techrepair.dominio;

import static it.unibg.techrepair.dominio.FixtureDominio.disponibile;
import static it.unibg.techrepair.dominio.FixtureDominio.dispositivo;
import static it.unibg.techrepair.dominio.FixtureDominio.euro;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Pattern State: operazioni ammesse da ciascuno stato (Documento 4, sez. 4.4.1) e comportamento predefinito delle altre (OperazioneNonConsentitaException, RV-04, RF-08, RF-13).
 */
public class StatoSchedaStateTest {

    private static final Map<StatoScheda, Set<String>> AMMESSE = new EnumMap<>(StatoScheda.class);

    static {
        AMMESSE.put(StatoScheda.ACCETTATA, Set.of("avviaDiagnosi", "impostaCostoManodopera", "aggiungiRicambio", "rinuncia"));
        AMMESSE.put(StatoScheda.IN_DIAGNOSI, Set.of("registraDiagnosi", "impostaCostoManodopera", "aggiungiRicambio", "rimuoviRicambio",
                "richiediVerificaMagazzino", "inviaPreventivo", "rinuncia"));
        AMMESSE.put(StatoScheda.IN_VERIFICA_MAGAZZINO, Set.of("confermaRicambiOrdinabili", "segnalaFuoriProduzione", "rinuncia"));
        AMMESSE.put(StatoScheda.IN_ATTESA_APPROVAZIONE, Set.of("modificaPreventivo", "approvaPreventivo", "rifiutaPreventivo"));
        AMMESSE.put(StatoScheda.IN_ATTESA_RICAMBI, Set.of("registraOrdine", "registraRicezioneOrdine"));
        AMMESSE.put(StatoScheda.IN_RIPARAZIONE, Set.of("aggiornaSeriale", "chiudiRiparazione"));
        AMMESSE.put(StatoScheda.RIPARATA, Set.of("consegna"));
        AMMESSE.put(StatoScheda.ANNULLATA, Set.of("consegna"));
        AMMESSE.put(StatoScheda.NON_RIPARABILE, Set.of("consegna"));
        AMMESSE.put(StatoScheda.CHIUSA, Set.of());
    }

    /**
     * Le 18 operazioni di evento di SchedaRiparazione.
     */
    private static Map<String, Consumer<SchedaRiparazione>> operazioni() {
        Ricambio ricambio = disponibile("R-1", "10.00", 1);
        Map<String, Consumer<SchedaRiparazione>> operazioni = new LinkedHashMap<>();
        operazioni.put("avviaDiagnosi", SchedaRiparazione::avviaDiagnosi);
        operazioni.put("registraDiagnosi", s -> s.registraDiagnosi("diagnosi"));
        operazioni.put("impostaCostoManodopera", s -> s.impostaCostoManodopera(euro("10.00")));
        operazioni.put("aggiungiRicambio", s -> s.aggiungiRicambio(ricambio));
        operazioni.put("rimuoviRicambio", s -> s.rimuoviRicambio(ricambio));
        operazioni.put("richiediVerificaMagazzino", SchedaRiparazione::richiediVerificaMagazzino);
        operazioni.put("confermaRicambiOrdinabili", SchedaRiparazione::confermaRicambiOrdinabili);
        operazioni.put("segnalaFuoriProduzione", s -> s.segnalaFuoriProduzione(ricambio));
        operazioni.put("inviaPreventivo", SchedaRiparazione::inviaPreventivo);
        operazioni.put("modificaPreventivo", s -> s.modificaPreventivo(Set.of(), Set.of(), euro("10.00")));
        operazioni.put("approvaPreventivo", SchedaRiparazione::approvaPreventivo);
        operazioni.put("rifiutaPreventivo", SchedaRiparazione::rifiutaPreventivo);
        operazioni.put("rinuncia", SchedaRiparazione::rinuncia);
        operazioni.put("registraOrdine", s -> s.registraOrdine(new OrdineAcquisto()));
        operazioni.put("registraRicezioneOrdine", SchedaRiparazione::registraRicezioneOrdine);
        operazioni.put("aggiornaSeriale", s -> s.aggiornaSeriale("SN-NUOVO"));
        operazioni.put("chiudiRiparazione", SchedaRiparazione::chiudiRiparazione);
        operazioni.put("consegna", SchedaRiparazione::consegna);
        return operazioni;
    }

    @Test
    public void leOperazioniDiEventoSonoDiciotto() {
        assertEquals(18, operazioni().size());
    }

    @ParameterizedTest
    @EnumSource(StatoScheda.class)
    public void leOperazioniNonAmmesseSollevanoOperazioneNonConsentitaSenzaEffetti(StatoScheda stato) {
        for (Map.Entry<String, Consumer<SchedaRiparazione>> operazione : operazioni().entrySet()) {
            if (AMMESSE.get(stato).contains(operazione.getKey())) {
                continue;
            }
            SchedaRiparazione scheda = SchedaRiparazione.ricostruisci(1, dispositivo(), LocalDate.now(), null, "Schermo rotto", null,
                    stato, List.of(new CambioStato(stato, LocalDate.now().atStartOfDay())), List.of(), null, null);

            OperazioneNonConsentitaException e = assertThrows(OperazioneNonConsentitaException.class,
                    () -> operazione.getValue().accept(scheda), stato + " / " + operazione.getKey());

            assertEquals(new OperazioneNonConsentitaException(stato, operazione.getKey()).getMessage(), e.getMessage());
            assertEquals(stato, scheda.getStatoCorrente());
            assertEquals(1, scheda.getStoricoStati().size());
            assertEquals(0, scheda.getPagamenti().size());
        }
    }

    @ParameterizedTest
    @EnumSource(StatoScheda.class)
    public void ogniStatoConcretoRidefinisceSoloLeOperazioniAmmesse(StatoScheda stato) {
        Class<?> classe = StatoSchedaState.daStato(stato).getClass();

        Set<String> ridefinite = Arrays.stream(classe.getDeclaredMethods())
                .filter(m -> Modifier.isPublic(m.getModifiers()))
                .map(Method::getName)
                .filter(nome -> !"getStato".equals(nome))
                .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(new TreeSet<>(AMMESSE.get(stato)), ridefinite);
    }

    @ParameterizedTest
    @EnumSource(StatoScheda.class)
    public void daStatoRicostruisceLOggettoStatoCorrispondente(StatoScheda stato) {
        StatoSchedaState oggettoStato = StatoSchedaState.daStato(stato);

        assertEquals(stato, oggettoStato.getStato());
        assertEquals(stato.name().replace("_", "").toLowerCase() + "state", oggettoStato.getClass().getSimpleName().toLowerCase());
    }

    @Test
    public void daStatoRifiutaIlValoreNullo() {
        assertThrows(NullPointerException.class, () -> StatoSchedaState.daStato(null));
    }

    @Test
    public void ilMessaggioIndicaOperazioneEStatoCorrente() {
        OperazioneNonConsentitaException e = new OperazioneNonConsentitaException(StatoScheda.IN_DIAGNOSI, "consegna");

        assertEquals("Operazione 'consegna' non consentita: la scheda e' nello stato IN_DIAGNOSI.", e.getMessage());
    }
}
