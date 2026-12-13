package it.unibg.techrepair.app;

import it.unibg.techrepair.cli.MenuPrincipale;
import it.unibg.techrepair.servizi.ClienteService;
import it.unibg.techrepair.servizi.MagazzinoService;
import it.unibg.techrepair.servizi.PreventivoService;
import it.unibg.techrepair.servizi.SchedaService;

import java.io.PrintStream;
import java.util.Scanner;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Punto di ingresso e assemblaggio dei componenti dell'applicazione Tech Repair (DA-04).
 */
public class App {

    private static final Logger LOGGER = LogManager.getLogger(App.class);

    public static void main(String[] args) {
        LOGGER.info("Avvio applicazione Tech Repair");
    }

    /**
     * Assembla il menu principale della console a partire dai servizi applicativi.
     *
     * @param input sorgente di input testuale
     * @param output stream di output verso console
     * @param clienteService servizio gestione clienti e dispositivi
     * @param schedaService servizio gestione schede di riparazione
     * @param preventivoService servizio gestione preventivi
     * @param magazzinoService servizio gestione magazzino e ordini
     * @return menu principale pronto per l'avvio
     */
    public static MenuPrincipale creaMenuPrincipale(
            Scanner input,
            PrintStream output,
            ClienteService clienteService,
            SchedaService schedaService,
            PreventivoService preventivoService,
            MagazzinoService magazzinoService) {
        return new MenuPrincipale(
                input,
                output,
                clienteService,
                schedaService,
                preventivoService,
                magazzinoService);
    }
}
