package it.unibg.techrepair.dominio;

import java.util.ArrayList;
import java.util.List;

/**
 * Osservatore di test: registra gli eventi ricevuti e lo stato della scheda al momento della notifica.
 */
final class OsservatoreRegistratore implements SchedaObserver {

    private final List<EventoScheda> eventi = new ArrayList<>();
    private final List<StatoScheda> statiAllaNotifica = new ArrayList<>();

    @Override
    public void aggiorna(SchedaRiparazione scheda, EventoScheda evento) {
        eventi.add(evento);
        statiAllaNotifica.add(scheda.getStatoCorrente());
    }

    List<EventoScheda> eventi() {
        return eventi;
    }

    List<StatoScheda> statiAllaNotifica() {
        return statiAllaNotifica;
    }
}
