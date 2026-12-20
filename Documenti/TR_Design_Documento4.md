# Documento 4 – Design

## Versioni

|Versione|Data|Modifiche|
|-|-|-|
|0.1|22/11/2026|Prima bozza (sprint 2): struttura del documento, capitolo di architettura (stile, package preliminari, decisioni, viste, valutazione), impostazione del design e dei pattern; segnaposto per i diagrammi e per le parti che dipendono da modelli e codice non ancora pronti|
|0.2|26/11/2026|Integrati class diagram di design e state machine dal file StarUML `TR\_DiagramsUML.mdj`: sezioni 2.2 e 2.3 scritte; nomi dei package e dipendenze di §3.2 – §3.6 allineati al modello; §4.1 – §4.7 aggiornate con classi, operazioni, metriche calcolate dal modello ed elenco delle classi da generare; aggiunta AD-08; chiusa DA-02; aperte DA-04 e DA-05|
|0.3|28/11/2026|Integrati i dati del codice generato: §4.6 riscritta con commit e modifiche manuali reali; §3.3, §3.4 (AD-03 con SQLite; chiuse DA-01 e DA-03; aggiornata DA-04; aperta DA-06), §4.3 (confronto modello-codice), §4.4.1, §4.4.4 e §4.5 aggiornate; attivate le figure SVG di `Documenti/Immagini/` in §2.2, §2.3 e §4.4.4|
|0.4|02/12/2026|Aggiornata §2.4 sui quattro sequence diagram completati sul branch dell'issue #31 (aggiunto §2.4.4 Ordina pezzo di ricambio, chiusa la nota di copertura, aggiunti frammenti `break`/`opt` e verifiche di coerenza); annotato in §2.3 l'allineamento di `riportaInBozza()` sulle transizioni 14–16; aggiunte precondizioni e postcondizioni dei servizi in §4.5.3; aggiornate §1.3, §4.7 e §4.8|
|0.5|07/12/2026|Chiuso lo sprint 2: scritti §2.5 (activity diagram `activityOfficina`) e §2.6 (communication diagram `communicationPezzoNonInMagazzino`, scenario S2), con le figure SVG attivate; aggiornate §1.3, §3.4 (DA-05), §3.5, §4.7 e §4.8 (esito dei controlli su activity e communication; chiuso il riquadro sulla checklist)|
|0.6|13/12/2026|Issue #49 (PR #56): chiuse DA-04 e DA-06; `App` spostata in `app` e struttura base di `cli` (`MenuPrincipale`, `MenuTecnico`, `MenuMagazzino`) nel codice, fuori dal modello StarUML; logger dedicato alle notifiche in `log4j2.xml`; aggiornate §1.3, §2.4, §2.7, §3.3, §3.4 (AD-05, DA-04, DA-06), §4.3, §4.5, §4.6 (nuovi commit) e §4.8|
|0.7|18/12/2026|Integrati package diagram e component diagram (issue #48, PR #59): §2.7 scritta con le due figure, tabelle delle dipendenze e verifiche; aggiornati allo stato del codice del 17/12/2026 (PR #57 dominio e pattern, PR #58 persistenza SQLite e test sui cicli): §2.2, §3.3, §3.4 (AD-03), §3.5, §3.6, §4.3 (nuovo confronto modello-codice su otto package), §4.4.4, §4.5 (compresa la vista di dettaglio con lo schema del database), §4.6 (nuovi commit), §4.8 e §1.3|
|0.8|20/12/2026|Issue #53 (PR #60): scritti i corpi dei quattro servizi (nessun `TODO` rimasto nel codice) e 63 nuovi test, 251 in tutto; aggiornati §1.3, §3.6 (verifica sul codice), §4.3 (misure sul codice: righe, complessità ciclomatica, WMC, Ce di `servizi`), §4.4.3, §4.5.3 e §4.5.4 (descrizione dei servizi), §4.6 (nuovi commit), §4.7 (classi di test JUnit) e §4.8|

## Come leggere questo documento

Le parti scritte sono complete rispetto alle informazioni oggi disponibili (Documento 3, Specifica Logica e Funzionale, Project Plan). Le parti in attesa sono segnalate da un riquadro di questo tipo:

> \*\*DA COMPLETARE\*\* · \*Si aspetta:\* che cosa manca · \*Da:\* issue o persona · \*Quando:\* sprint o data

Quando la dipendenza è risolta, il riquadro si toglie e si aggiunge una riga alla tabella delle versioni. Le immagini dei diagrammi sono lasciate come commento HTML con il percorso atteso: basta togliere il commento quando il file SVG è in `Documenti/Immagini/`.

## 1\. Introduzione

### 1.1 Scopo

Il Documento 4 descrive il design di Tech Repair: come i requisiti del Documento 3 diventano modelli UML, un'architettura software e un progetto di dettaglio da cui si genera e si completa il codice. Corrisponde ai work package WP3 (modellazione UML) e WP4 (architettura e design) del Project Plan.

### 1.2 Struttura e riferimenti

Il documento ha tre parti:

* **Modelling (capitolo 2):** i diagrammi UML realizzati con StarUML 5, ciascuno con una riga di contesto.
* **Software Architecture (capitolo 3):** stile architetturale, package, decisioni, viste e valutazione.
* **Software Design (capitolo 4):** principi di progetto, metriche, design pattern, descrizione dei componenti secondo IEEE 1016, tracciabilità.
Riferimenti: Documento 1 (Project Plan, versione 1.1.3), Documento 2 (Gestione del progetto), Documento 3 (Requisiti, versione 1.0), Specifica Logica e Funzionale di Tech Repair, IEEE 1471 (descrizione dell'architettura), IEEE 1016 (descrizione del design).

### 1.3 Stato di avanzamento

|Sezione|Stato|Cosa si aspetta|
|-|-|-|
|2.1 Use case e class diagram del dominio|Rimando al Documento 3|Niente|
|2.2 Class diagram di design|Scritta, con figure|Correzione della molteplicità dei pagamenti nel modello (§2.2)|
|2.3 State machine|Scritta, con figura|Tre punti da decidere/allineare (§2.3, DA-05)|
|2.4 Sequence diagram|Scritta, con figure|Niente (PR #44 fusa in `main`)|
|2.5 Activity diagram, 2.6 Communication o timing|Scritte, con figure|Niente (issue #34, PR #46 fusa in `main`)|
|2.7 Package e component diagram|Scritta, con figure|Niente (issue #48, PR #59 fusa in `main`)|
|3.1 – 3.6 Architettura|Scritta, allineata al modello e verificata sul codice al 20/12/2026|Approvazione del team sui punti di §3.4 (in particolare DA-05); verifica con JDepend o Structure101 in sprint 4|
|4.1 – 4.2 Approccio, principi|Scritti|Niente|
|4.3 Metriche|Quasi completa|WMC, A, Ca, Ce, I e NOC calcolati dal modello; A, Ca, Ce, I, righe di codice, WMC e complessità ciclomatica (stima con script) misurati sul codice al 20/12/2026; restano CBO, RFC e LCOM e la conferma dei valori con uno strumento (sprint 4)|
|4.4 Design pattern|Scritta, con figure|Niente|
|4.5 Descrizione dei componenti (IEEE 1016)|Scritta, con i servizi come implementati (PR #60)|Niente|
|4.6 Classi generate da StarUML|Scritta (codice generato, PR #43; aggiornata con le PR #56 – #60)|Pulizia finale del codice dei servizi e avvio del menu in `App.main` (§4.6)|
|4.7 Tracciabilità|Scritta, con le classi di test JUnit|Casi di test dettagliati dal Documento 5|
|4.8 Verifica del design|Scritta, con esiti su tutti i diagrammi (component e package inclusi)|Niente|

## 2\. Modelling

I diagrammi sono realizzati con StarUML 5 nel file di progetto in `Documenti/` e esportati in SVG in `Documenti/Immagini/`. Questo capitolo contiene solo i diagrammi, con una riga di contesto, la fonte e le verifiche di coerenza. L'ordine di lavoro sul file `.mdj` segue la regola della Critical Section (Documento 2, §3.4): prima il class diagram di design, poi state machine, sequence, activity e communication, infine package e component diagram; la generazione del codice va per ultima.

### 2.1 Diagrammi già prodotti (Documento 3)

Lo use case diagram (Documento 3, §4.1) e il class diagram del dominio (Documento 3, §5) non sono riprodotti qui. Il class diagram di design li estende.

### 2.2 Class diagram di design

Nel file `TR\_DiagramsUML.mdj`, modello `design`, il class diagram di design è diviso in cinque diagrammi, per non avere una sola figura illeggibile. Estende il class diagram del dominio con operazioni, visibilità, classi di servizio, interfacce dei repository e i tre pattern (State, Strategy, Observer). Il package radice è `it.unibg.techrepair`. È il modello da cui StarUML ha generato una sola volta le classi Java (Documento 2, §2.6): la generazione è del 25/11/2026 (§4.6).

|Diagramma|Contenuto|
|-|-|
|`classDiagramDesignEntita`|Le nove entità del dominio con operazioni e visibilità, più `StatoSchedaState` e `SchedaObserver` collegati alla scheda|
|`classDiagramDesignEnumValidatoreEccezioni`|Le otto enumerazioni, `Validatore` e le tre eccezioni|
|`classDiagramDesignState`|Pattern State: `StatoSchedaState` (classe astratta) e le dieci classi di stato|
|`classDiagramDesignStrategyObserver`|Pattern Strategy (interfaccia e tre strategie, con gli stati che le usano) e pattern Observer (`SchedaObserver`, `EventoScheda`, `NotificaClienteObserver`)|
|`classDiagramDesignServizi`|I quattro servizi, le cinque interfacce dei repository, `ElementoNonTrovatoException` e le dipendenze da `Validatore`|

!\[Class Diagram di Design – Entità](Immagini/classDiagramDesignEntita.svg)

!\[Class Diagram di Design – Enumerazioni, validatore, eccezioni](Immagini/classDiagramDesignEnumValidatoreEccezioni.svg)

!\[Class Diagram di Design – State](Immagini/classDiagramDesignState.svg)

!\[Class Diagram di Design – Strategy e Observer](Immagini/classDiagramDesignStrategyObserver.svg)

!\[Class Diagram di Design – Servizi](Immagini/classDiagramDesignServizi.svg)

**Contenuto del modello per package**

|Package|Tipi|Contenuto|
|-|-|-|
|`dominio`|32|8 enumerazioni, 9 entità, `Validatore`, 2 eccezioni, `StatoSchedaState` con 10 stati concreti, `SchedaObserver`|
|`saldo`|4|`CalcoloSaldoStrategy` e le tre strategie concrete|
|`notifica`|1|`NotificaClienteObserver`|
|`repository`|5|Un'interfaccia per ciascuno dei cinque aggregati persistiti: Cliente, Dispositivo, Scheda, Ricambio, Ordine|
|`servizi`|5|`ClienteService`, `SchedaService`, `PreventivoService`, `MagazzinoService`, `ElementoNonTrovatoException`|
|`persistenza`|0|Vuoto nel modello: le otto classi sono scritte a mano nel codice (§4.6)|

In totale 47 tipi e 209 operazioni (39 classi e interfacce con operazioni, più le enumerazioni). Dal 16/12/2026 il modello contiene anche i package `app` e `cli`, senza classi, usati dal package diagram (§2.7).

**Verifiche di coerenza sul modello** (eseguite sul file del 26/11/2026, in parte con un controllo automatico sul file `.mdj`)

* Sono presenti tutte le entità del Documento 3 (§5): Cliente, Dispositivo, SchedaRiparazione, Preventivo, Ricambio, OrdineAcquisto, Pagamento, VoceRicambio, CambioStato, con gli attributi e i nomi della Specifica Logica (§1).
* Le sette enumerazioni della Specifica hanno esattamente i valori previsti (`StatoScheda` con dieci valori, `StatoPreventivo`, `StatoVoce`, `QualitaRicambio`, `Reperibilita`, `StatoOrdine`, `TipoPagamento`). Il modello aggiunge `EventoScheda` (PREVENTIVO\_INVIATO, RICAMBIO\_FUORI\_PRODUZIONE, RIPARAZIONE\_COMPLETATA) per l'Observer.
* I pattern usano i nomi della Specifica: `StatoSchedaState` (distinto da `StatoScheda`), `CalcoloSaldoStrategy` con le tre strategie, `SchedaObserver` e `NotificaClienteObserver`. `StatoSchedaState` è una classe astratta e non un'interfaccia, perché fornisce il comportamento predefinito (§4.4.1).
* Gli importi sono `BigDecimal` e `CambioStato.data` è `LocalDateTime`. Le due cifre decimali non si esprimono nel diagramma: le garantiscono `Validatore` (costo di manodopera e prezzo unitario) e il codice.
* Tutti gli attributi sono `private`. Le 11 operazioni usate solo dentro il package sono `package-private` (per esempio `Cliente.aggiungiDispositivo`, `SchedaRiparazione.cambiaStato`, `SchedaService.salva`).
* Associazioni, ruoli e molteplicità coincidono con la Specifica (§1), tranne il punto 1 qui sotto. Le composizioni sono quattro: la scheda con i pagamenti, con gli stati e con il preventivo, e il preventivo con le voci.
* I package non hanno cicli (analisi sui tipi di attributi, parametri, associazioni e dipendenze del modello; rifatta sul codice il 17/12/2026, §4.3).
* Ogni regola di validazione della Specifica (§7) ha una collocazione: i campi anagrafici, il prezzo, il costo, la giacenza e la coerenza giacenza-reperibilità in `Validatore`; l'unicità del codice fiscale e del seriale nei repository; la scheda attiva unica in `Dispositivo`; il blocco del preventivo approvato in `Preventivo.verificaModificabile`; la consegna non autorizzata nel comportamento predefinito di `StatoSchedaState`; la manodopera positiva senza ricambi in `Preventivo.isInviabile` e `Preventivo.invia`.

**Punti da correggere o decidere**

1. **Pagamenti:** nel modello l'associazione tra scheda e pagamento ha molteplicità `1..\*`, mentre la Specifica (§1) prevede da uno a due pagamenti (anticipo e saldo o rimborso). Va corretta in `1..2` nel modello.
2. **Doppia rappresentazione dello stato:** `SchedaRiparazione` ha l'enumerazione `statoCorrente` (il valore salvato) e l'oggetto `stato` (un `StatoSchedaState`). `cambiaStato` aggiorna entrambi e `statoAttuale()` ricostruisce l'oggetto dall'enumerazione. Serve un test che verifichi che i due valori coincidano sempre.
3. **Accesso per la persistenza:** sei metodi `setId...` pubblici e tre factory statiche `ricostruisci` permettono a `persistenza` di caricare le entità senza passare dai costruttori. È un compromesso accettato, perché `persistenza` sta in un altro package; va annotato come tale (AD-03).
4. **Attributo derivato:** `Preventivo.totaleCalcolato` è derivato. Il generatore lo ha scritto come campo e nel codice è stato tolto a mano (§4.6); il valore si ottiene sempre da `calcolaTotale()`.
5. **Un solo osservatore:** `SchedaService` riceve un solo `SchedaObserver` (molteplicità 1). Se i canali diventano più di uno serve un osservatore composito (scenario CC3, §3.6).

### 2.3 State machine della scheda di riparazione

Nel modello è `smSchedaRiparazione`, associata alla classe `SchedaRiparazione`, con il diagramma `stateMachineSchedaRiparazione`. Rappresenta il ciclo di vita della scheda. Fonte: tabella degli stati e delle transizioni della Specifica Logica (§5). I trigger sono le 18 operazioni pubbliche di `SchedaRiparazione`, che delegano al pattern State (§4.4.1); ogni cambio di stato aggiunge un `CambioStato` allo storico.

!\[State Machine della Scheda di Riparazione](Immagini/stateMachineSchedaRiparazione.svg)

**Elementi del diagramma**

* **Dieci stati:** ACCETTATA, IN\_DIAGNOSI, IN\_VERIFICA\_MAGAZZINO, IN\_ATTESA\_APPROVAZIONE, IN\_ATTESA\_RICAMBI, IN\_RIPARAZIONE, RIPARATA, ANNULLATA, NON\_RIPARABILE, CHIUSA.
* **Pseudostati:** uno iniziale, due nodi di scelta (`esitoModifica` e `esitoApprovazione`) e uno stato finale dopo CHIUSA.
* **Azioni di ingresso:**

|Stato|Azione di ingresso|
|-|-|
|IN\_ATTESA\_APPROVAZIONE|`preventivo.invia(oggi)`; notifica PREVENTIVO\_INVIATO|
|RIPARATA|Notifica RIPARAZIONE\_COMPLETATA|
|ANNULLATA|`rilasciaRicambiImpegnati()`|
|NON\_RIPARABILE|`rilasciaRicambiImpegnati()`; notifica RICAMBIO\_FUORI\_PRODUZIONE|
|CHIUSA|`dataChiusura = oggi`|

Rientrare in IN\_ATTESA\_APPROVAZIONE dopo una modifica del preventivo riesegue l'azione di ingresso: è ciò che produce la nuova notifica prevista dalla Specifica (§4, fase 3).

**Transizioni del diagramma e righe della Specifica (§5)**

Le righe della Specifica sono numerate da 1 a 23 nell'ordine della sua tabella.

|#|Da → A|Evento|Guardia|Effetto|Riga|
|-|-|-|-|-|-|
|1|iniziale → ACCETTATA|—|—|`registraPagamento(10,00, DIAGNOSI\_INIZIALE)`|1|
|2|ACCETTATA → IN\_DIAGNOSI|`avviaDiagnosi`|—|—|2|
|3|ACCETTATA → IN\_DIAGNOSI|`aggiungiRicambio`, `impostaCostoManodopera`|—|aggiorna la bozza del preventivo|4|
|4|ACCETTATA → ANNULLATA|`rinuncia`|—|—|3|
|5|IN\_DIAGNOSI → IN\_DIAGNOSI|`registraDiagnosi`, `impostaCostoManodopera`, `rimuoviRicambio`|—|aggiorna la bozza (+1 se IMPEGNATO)|5|
|6|IN\_DIAGNOSI → IN\_DIAGNOSI|`aggiungiRicambio`|ricambio non FUORI\_PRODUZIONE|`preventivo.aggiungiVoce()`|5|
|7|IN\_DIAGNOSI → IN\_VERIFICA\_MAGAZZINO|`richiediVerificaMagazzino`|almeno un ricambio DA\_ORDINARE|—|6|
|8|IN\_VERIFICA\_MAGAZZINO → IN\_DIAGNOSI|`confermaRicambiOrdinabili`|—|ricambi DA\_ORDINARE → ORDINABILE|10|
|9|IN\_DIAGNOSI → NON\_RIPARABILE|`aggiungiRicambio`|ricambio FUORI\_PRODUZIONE|—|7|
|10|IN\_DIAGNOSI → IN\_ATTESA\_APPROVAZIONE|`inviaPreventivo`|`preventivo.isInviabile()`|—|8|
|11|IN\_DIAGNOSI → ANNULLATA|`rinuncia`|—|—|9|
|12|IN\_VERIFICA\_MAGAZZINO → NON\_RIPARABILE|`segnalaFuoriProduzione`|—|`ricambio.segnaFuoriProduzione()`|11|
|13|IN\_VERIFICA\_MAGAZZINO → ANNULLATA|`rinuncia`|—|—|12|
|14|IN\_ATTESA\_APPROVAZIONE → `esitoModifica`|`modificaPreventivo`|—|rilascio (+1) dei ricambi IMPEGNATO rimossi|13 – 15|
|15|`esitoModifica` → IN\_ATTESA\_APPROVAZIONE|—|nuovi ricambi tutti disponibili|impegna i nuovi ricambi (−1)|13|
|16|`esitoModifica` → IN\_VERIFICA\_MAGAZZINO|—|nuovo ricambio con giacenza = 0|nuovo ricambio DA\_ORDINARE; `preventivo.riportaInBozza()`|14|
|17|`esitoModifica` → NON\_RIPARABILE|—|nuovo ricambio FUORI\_PRODUZIONE|—|15|
|18|IN\_ATTESA\_APPROVAZIONE → ANNULLATA|`rifiutaPreventivo`|—|`preventivo.rifiuta(oggi)`|16|
|19|IN\_ATTESA\_APPROVAZIONE → `esitoApprovazione`|`approvaPreventivo`|—|`preventivo.approva(oggi)`|17 – 18|
|20|`esitoApprovazione` → IN\_RIPARAZIONE|—|nessun ricambio DA\_ORDINARE|—|17|
|21|`esitoApprovazione` → IN\_ATTESA\_RICAMBI|—|almeno un ricambio DA\_ORDINARE|—|18|
|22|IN\_ATTESA\_RICAMBI → IN\_ATTESA\_RICAMBI|`registraOrdine`|—|ordine IN\_CORSO|19|
|23|IN\_ATTESA\_RICAMBI → IN\_RIPARAZIONE|`registraRicezioneOrdine`|ordine IN\_CORSO|ordine RICEVUTO; `preventivo.assegnaRicambiOrdinati()`|19|
|24|IN\_RIPARAZIONE → IN\_RIPARAZIONE|`aggiornaSeriale`|seriale univoco|`dispositivo.aggiornaSeriale(nuovoSeriale)`|20|
|25|IN\_RIPARAZIONE → RIPARATA|`chiudiRiparazione`|—|—|20|
|26|RIPARATA → CHIUSA|`consegna`|—|`registraPagamento(max(0, totale − 10,00), SALDO\_FINALE)`|21|
|27|ANNULLATA → CHIUSA|`consegna`|—|`registraPagamento(0,00, SALDO\_FINALE)`|22|
|28|NON\_RIPARABILE → CHIUSA|`consegna`|—|`registraPagamento(−10,00, RIMBORSO)`|23|
|29|CHIUSA → finale|—|—|—|—|

Il diagramma ha quindi 29 transizioni a fronte delle 23 righe della Specifica. Le sei in più non sono nuove regole, ma il modo di disegnare le stesse righe: i due nodi di scelta spezzano la modifica (3 righe in 4 transizioni) e l'approvazione (2 righe in 3); tre righe sono divise in due transizioni (il salvataggio della bozza in IN\_DIAGNOSI, ordine e arrivo merce, aggiornamento del seriale e chiusura); e c'è la transizione verso lo stato finale.

**Verifiche di coerenza** (eseguite sul file del 26/11/2026)

* Dieci stati, tutti raggiungibili dallo stato iniziale.
* Tutte le 23 righe della Specifica compaiono come transizioni, con evento, guardia ed effetto sulle scorte.
* Ogni flusso di eccezione è una transizione (Documento 2, §2.4): rifiuto del preventivo (18), fuori produzione (9, 12, 17), modifica del preventivo (14 – 17), rinuncia anticipata (4, 11, 13).
* ANNULLATA e NON\_RIPARABILE arrivano a CHIUSA solo con la consegna (27, 28), e CHIUSA non ha altre uscite.
* Per ciascuno dei dieci stati, gli eventi accettati nel diagramma coincidono con le operazioni ridefinite dalla classe di stato corrispondente nel class diagram (controllo automatico). Le 18 operazioni di `SchedaRiparazione` compaiono tutte come trigger.

**Punti da decidere**

1. **Ricambio fuori produzione aggiunto da ACCETTATA.** La transizione 3 non ha la guardia «ricambio non FUORI\_PRODUZIONE» che hanno le transizioni 6 e 9 di IN\_DIAGNOSI, e la Specifica (§5, riga 7) parte solo da IN\_DIAGNOSI. Se il tecnico aggiunge subito un ricambio fuori produzione, il comportamento non è definito (DA-05).
2. **Effetto della transizione 5.** L'effetto «aggiorna la bozza (+1 se IMPEGNATO)» è attaccato a tre eventi, ma il rilascio (+1) vale solo per `rimuoviRicambio`. Conviene separare i tre eventi in transizioni distinte o riscrivere l'effetto. È un'imprecisione di notazione, non di logica.
3. **`riportaInBozza()` prima del reinvio (transizioni 14 – 16).** Durante la modellazione di `sequencePreventivo` (§2.4.2) è emerso che `preventivo.invia(oggi)` (azione di ingresso di IN\_ATTESA\_APPROVAZIONE) parte da un preventivo in BOZZA, mentre oggi `preventivo.riportaInBozza()` è indicato solo sulla transizione 16 (`esitoModifica → IN\_VERIFICA\_MAGAZZINO`). Conviene spostarlo sulla transizione 14 (o aggiungerlo alla 15) così da coprire anche il reinvio diretto quando i nuovi ricambi sono tutti disponibili. Da allineare in StarUML dopo il merge della PR #44.

### 2.4 Sequence diagram dei flussi principali

Quattro diagrammi, uno per ciascun flusso operativo principale (nel file `TR\_DiagramsUML.mdj` sono modellati in quattro `UMLCollaboration` con frame `sd`, esportati in SVG in `Documenti/Immagini/`). Le lifeline seguono i livelli del §3.3 (`cli`, `servizi`, `dominio`, `repository`); `menuTecnico` e `menuMagazzino` rappresentano il livello `cli`, che nel codice ha le classi `MenuTecnico` e `MenuMagazzino` mentre nel modello StarUML ha solo il package `cli`, vuoto (DA-04, chiusa). I flussi di eccezione sono modellati con frammenti `alt` e `break`.

#### 2.4.1 Accettazione e creazione scheda

Fonte: use case «Accetta Dispositivo e Crea Scheda» (Documento 3, §4.2) e Specifica Logica, §4 (fase 1). Il diagramma `sequenceAccettazione` mostra la ricerca del cliente per codice fiscale (`opt` per cliente nuovo con validazione dei campi e creazione di `Cliente`), la scelta tra nuovo dispositivo (validazione + controllo di univocità del seriale tramite `esisteSeriale`) o dispositivo già registrato (`alt`), l'apertura della scheda in stato ACCETTATA (`apriScheda`), la registrazione automatica nel costruttore del pagamento anticipato DIAGNOSI\_INIZIALE di `10,00 €` (`Pagamento`), l'aggancio dell'osservatore (`aggiungiOsservatore`), il salvataggio e la generazione della ricevuta (`generaRicevutaIngresso`). Frammenti `alt`: dati non validi (`DatiNonValidiException`), seriale già registrato (`DatiNonValidiException`), dispositivo con scheda già attiva (`OperazioneNonConsentitaException`). Requisiti: RF-01, RF-02, RF-03, RF-18.

Operazioni del modello usate: `ClienteService.cercaPerCodiceFiscale`, `registraCliente`, `registraDispositivo`; `Validatore.validaObbligatorio`, `validaCodiceFiscale`, `validaTelefono`, `validaEmail`; `DispositivoRepository.esisteSeriale`, `salva`; `SchedaService.apriScheda`, `generaRicevutaIngresso`; `Dispositivo.haSchedaAttiva`, `aggiungiScheda`; `SchedaRiparazione.registraPagamento`, `aggiungiOsservatore`.

!\[Sequence – Accettazione](Immagini/sequenceAccettazione.svg)

#### 2.4.2 Preventivo con verifica magazzino

Fonte: use case «Invia Preventivo», flussi A-D (Documento 3, §4.2) e Specifica Logica, §4 (fasi 2 e 3). Il diagramma `sequencePreventivo` mostra presa in carico (`avviaDiagnosi`), registrazione della diagnosi (`registraDiagnosi`), impostazione della manodopera (`opt` per creazione pigra del `Preventivo` in BOZZA), inserimento dei ricambi in `loop` (con `break` su ricambio già FUORI\_PRODUZIONE a catalogo che passa a NON\_RIPARABILE, rilascia i ricambi impegnati, notifica il cliente, salva la scheda e termina; altrimenti `opt` su `disponibile == true` per `impegna()` con giacenza `−1` e creazione di `VoceRicambio`), eventuale rimozione dalla bozza (`opt`, con rilascio `+1` se IMPEGNATO), verifica del magazzino (`opt` se c'è almeno una voce DA\_ORDINARE: `richiediVerificaMagazzino`, `schedeInVerifica`, `break` per `segnalaFuoriProduzione` → NON\_RIPARABILE, oppure flusso normale `confermaRicambiOrdinabili` → `segnaOrdinabile()` e ritorno a IN\_DIAGNOSI), invio del preventivo (`break` se `isInviabile() == false` con `OperazioneNonConsentitaException`, altrimenti `IN\_ATTESA\_APPROVAZIONE`, `invia(oggi)` e notifica `PREVENTIVO\_INVIATO`), eventuale modifica del preventivo (`opt` prima della decisione, con rilascio rimozioni, `riportaInBozza()` e `alt` sui tre esiti: tutti disponibili con reinvio e notifica, almeno un esaurito → `IN\_VERIFICA\_MAGAZZINO`, o fuori produzione → `NON\_RIPARABILE`) e decisione finale del cliente (`alt` tra rifiuto → `ANNULLATA` con rilascio impegnati e approvazione → `alt` tra `IN\_RIPARAZIONE` e `IN\_ATTESA\_RICAMBI`). Le note del diagramma documentano il salvataggio in transazione unica (AD-03), la rinuncia anticipata (`SchedaService.registraRinuncia`, stesso schema del rifiuto) e il punto su `riportaInBozza()` da allineare nella state machine (§2.3). Requisiti: RF-04 – RF-10, RF-15, RF-16, RF-18.

Operazioni del modello usate: `SchedaService.avviaDiagnosi`, `registraDiagnosi`, `cercaPerId`, `cercaPerStato`, `salva`; `PreventivoService.impostaCostoManodopera`, `aggiungiRicambio`, `rimuoviRicambio`, `richiediVerificaMagazzino`, `inviaPreventivo`, `modificaPreventivo`, `approvaPreventivo`, `rifiutaPreventivo`, `trovaRicambio`; `MagazzinoService.schedeInVerifica`, `confermaRicambiOrdinabili`, `segnalaFuoriProduzione`; `SchedaObserver.aggiorna`.

!\[Sequence – Preventivo con verifica magazzino](Immagini/sequencePreventivo.svg)

#### 2.4.3 Consegna e pagamento

Fonte: use case «Consegna Dispositivo Riparato» e Specifica Logica, §4 (fase 5). Il diagramma `sequenceConsegna` racchiude in `opt\[scheda IN\_RIPARAZIONE]` l'eventuale aggiornamento del seriale in caso di sostituzione della scheda madre (`opt` con controllo `esisteSeriale` e `alt` per `DatiNonValidiException` su seriale duplicato) e la chiusura della riparazione (`chiudiRiparazione` → `RiparataState` con notifica `RIPARAZIONE\_COMPLETATA` tramite Observer). Segue la consegna (`consegnaDispositivo`) con `alt` tra gli stati che la ammettono (`RIPARATA`, `ANNULLATA`, `NON\_RIPARABILE`) — dove un `alt` interno mostra il pattern Strategy (`SaldoRiparazioneCompletataStrategy`, `SaldoSchedaAnnullataStrategy`, `RimborsoNonRiparabileStrategy`), la creazione del `Pagamento` (`SALDO\_FINALE` o `RIMBORSO`) e il passaggio a `ChiusaState` (`dataChiusura = oggi`) — e tutti gli altri stati (`da ACCETTATA a IN\_RIPARAZIONE, oppure CHIUSA`), che chiamano `nonConsentita` e sollevano `OperazioneNonConsentitaException`. Requisiti: RF-12, RF-13, RF-14, RF-18.

Operazioni del modello usate: `SchedaService.aggiornaSeriale`, `chiudiRiparazione`, `consegnaDispositivo`; `DispositivoRepository.esisteSeriale`, `salva`; `Dispositivo.aggiornaSeriale`; `StatoSchedaState.consegna`, `nonConsentita`; `Preventivo.calcolaTotale`; `CalcoloSaldoStrategy.calcolaSaldo`; `SchedaRiparazione.registraPagamento`, `cambiaStato`; `SchedaObserver.aggiorna`.

!\[Sequence – Consegna e pagamento](Immagini/sequenceConsegna.svg)

#### 2.4.4 Ordina pezzo di ricambio

Fonte: use case «Ordina Pezzo di Ricambio» (Documento 3, §4.2) e Specifica Logica, §4 (fase 4). Aggiunto come quarto sequence diagram per coprire esplicitamente `RF-11` senza sovraccaricare `sequencePreventivo`. Il diagramma `sequenceOrdinePezzoRicambio` mostra la consultazione delle schede in attesa (`schedeInAttesaRicambi` → `cercaPerStato(IN\_ATTESA\_RICAMBI)`), l'emissione dell'ordine (`emettiOrdine`: recupero di `getPreventivo()` e `getRicambiDaOrdinare()`, creazione di `OrdineAcquisto(scheda, ricambiDaOrdinare, oggi)`, `scheda.registraOrdine(ordine)` → `impostaOrdine(ordine)` e salvataggio in transazione unica tramite `schedaService.salva(scheda)`, AD-03) e, alla consegna del fornitore, la registrazione della ricezione (`registraRicezioneOrdine(idOrdine)`: ricerca tramite `OrdineRepository.trovaPerId`, recupero `getSchedaAssociata()`, verifica `isRicevuto() == false`, `ordine.registraRicezione(oggi)`, `preventivo.assegnaRicambiOrdinati()` che porta le voci da `DA\_ORDINARE` a `IMPEGNATO` senza toccare la giacenza libera, passaggio a `InRiparazioneState` e salvataggio). Nessun flusso di eccezione: i ricambi sono già verificati come ordinabili in `sequencePreventivo`. Requisiti: RF-11.

Operazioni del modello usate: `MagazzinoService.schedeInAttesaRicambi`, `emettiOrdine`, `registraRicezioneOrdine`; `SchedaService.cercaPerStato`, `cercaPerId`, `salva`; `OrdineRepository.trovaPerId`; `Preventivo.getRicambiDaOrdinare`, `assegnaRicambiOrdinati`; `OrdineAcquisto.isRicevuto`, `registraRicezione`; `SchedaRiparazione.registraOrdine`, `impostaOrdine`, `registraRicezioneOrdine`, `cambiaStato` (più i getter `getPreventivo()` e `getSchedaAssociata()`).

!\[Sequence – Ordina pezzo di ricambio](Immagini/sequenceOrdinePezzoRicambio.svg)

**Verifiche di coerenza** (eseguite sui 4 diagrammi della PR #44 il 02/12/2026)

* **Validazione StarUML:** `0` errori di validazione (risolti tutti gli 11 duplicati `UML002` sui nomi dei `UMLCombinedFragment`), `0` `$ref` rotti, `0` `\_id` duplicati.
* **Coerenza col codice su `main`:** tutte le chiamate sono state verificate sulle 48 classi Java generate (nomi, numero di parametri e visibilità tra package `public`, `package-private` e `private`/`protected` tutti rispettati); le uniche chiamate non collegate a una `UMLOperation` esplicita sono i 3 costruttori senza argomenti delle Strategy in `sequenceConsegna` e i 2 getter in `sequenceOrdinePezzoRicambio` (omessi dal class diagram per scelta di design).
* **Copertura dei flussi di eccezione (Documento 2, §2.4):** dati non validi, seriale duplicato, scheda già attiva (`sequenceAccettazione`); ricambio fuori produzione in bozza, in verifica magazzino e in modifica, preventivo non inviabile, modifica, rifiuto e nota sulla rinuncia anticipata (`sequencePreventivo`); seriale duplicato e consegna in stato non ammesso (`sequenceConsegna`).
* **Nota implementativa per la persistenza (realizzata in `SqliteSchedaRepository.salva`, PR #58):** in `rimuoviRicambio` e `modificaPreventivo` i ricambi rilasciati non sono più tra le voci di `Preventivo` al momento di `SchedaRepository.salva(scheda)`; in `persistenza` andrà gestito il confronto con le voci già salvate (oppure il salvataggio esplicito via `RicambioRepository.salva`).

### 2.5 Activity diagram del flusso officina

Fonte: scenari S1 – S4 del Documento 3 (Parte A), requisiti RF-01 – RF-19, state machine `smSchedaRiparazione` (§2.3) e quattro sequence diagram (§2.4). Il diagramma `activityOfficina` (modello `Flusso officina`, issue #34) mostra il percorso completo di un dispositivo, dall'accettazione alla chiusura (CHIUSA), con tre corsie (swimlane) e i nodi decisionali per gli esiti: ricambio esaurito o fuori produzione, preventivo modificato, rifiutato o approvato, rinuncia del cliente. Il Cliente è un attore passivo (RI-01): non ha una corsia e compare come destinatario della ricevuta e delle notifiche. Il diagramma ha 45 azioni, 12 decisioni, 15 nodi di fusione (merge), un nodo iniziale, un nodo finale e 90 flussi di controllo.

**Corsie**

|Corsia|Azioni|Che cosa fa|
|-|-|-|
|Tecnico Riparatore|15|Cerca il cliente, registra cliente e dispositivo, consegna la ricevuta, avvia la diagnosi, imposta la manodopera, richiede la verifica al magazzino, invia il preventivo, registra la decisione del cliente, modifica il preventivo, esegue e chiude la riparazione, aggiorna il seriale, avvia la consegna e riconsegna il dispositivo|
|Sistema|25|Segnala gli errori, crea la scheda e registra i 10,00 €, genera la ricevuta, impegna i ricambi o marca le voci DA\_ORDINARE, cambia stato alla scheda, invia le tre notifiche, rilascia i ricambi, sceglie il calcolo del saldo e registra il pagamento|
|Responsabile Magazzino|5|Verifica la reperibilità con il fornitore, conferma ORDINABILE o segnala FUORI\_PRODUZIONE, emette l'ordine di acquisto e registra la ricezione|

**Flusso principale** (dalla creazione della scheda alla chiusura)

1. **Accettazione** (transizione 1). Ricerca del cliente per codice fiscale; se è nuovo lo si registra con validazione (RF-18). Il tecnico seleziona o registra il dispositivo e inserisce il guasto: con dati validi e senza scheda attiva il Sistema crea la scheda in ACCETTATA, registra l'anticipo DIAGNOSI\_INIZIALE da 10,00 € e genera la ricevuta, che il tecnico consegna al cliente.
2. **Diagnosi e bozza** (transizioni 2, 5 e 6). Il tecnico avvia la diagnosi (IN\_DIAGNOSI) e la registra, imposta la manodopera (preventivo in BOZZA) e, per ogni ricambio aggiunto, il Sistema controlla prima FUORI\_PRODUZIONE e poi la giacenza: con giacenza positiva la voce è IMPEGNATO (giacenza −1), con giacenza 0 è DA\_ORDINARE.
3. **Verifica del magazzino** (transizioni 7 e 8). Se c'è almeno una voce DA\_ORDINARE, il tecnico richiede la verifica: la scheda passa in IN\_VERIFICA\_MAGAZZINO e il Responsabile conferma ORDINABILE (la scheda torna in IN\_DIAGNOSI) o segnala FUORI\_PRODUZIONE.
4. **Invio e decisione** (transizioni 10, 14 – 21). Il tecnico invia il preventivo: la scheda passa in IN\_ATTESA\_APPROVAZIONE e il cliente riceve la notifica PREVENTIVO\_INVIATO. Il tecnico registra la decisione del cliente: modifica, rifiuto o approvazione.
5. **Approvazione** (transizioni 19 – 23). Il preventivo diventa APPROVATO e bloccato. Senza voci DA\_ORDINARE la scheda passa subito in IN\_RIPARAZIONE; altrimenti in IN\_ATTESA\_RICAMBI, dove il Responsabile emette l'ordine (IN\_CORSO) e ne registra la ricezione (RICEVUTO), le voci DA\_ORDINARE diventano IMPEGNATO e la scheda passa in IN\_RIPARAZIONE.
6. **Riparazione** (transizioni 24 e 25). Il tecnico esegue la riparazione e, se è stata sostituita la scheda madre, aggiorna il seriale (che deve restare univoco, RF-18). Chiude la riparazione: la scheda passa in RIPARATA e il cliente riceve RIPARAZIONE\_COMPLETATA.
7. **Consegna** (transizioni 26 – 28). Il tecnico avvia la consegna e il Sistema calcola il saldo secondo l'esito (pattern Strategy), registra il pagamento e porta la scheda in CHIUSA; il tecnico riconsegna il dispositivo (nodo finale).

**Decisioni e flussi di eccezione**

|Decisione|Rami (condizione sull'arco)|Esito|
|-|-|-|
|Cliente|nuovo · già registrato|Registrazione del cliente · si prosegue|
|Dati della scheda|dati validi · dati non validi o scheda già attiva|Creazione della scheda · errore, nessuna scheda creata, l'operatore ripete l'inserimento (RF-02, RF-18)|
|Dopo la ricevuta|prosegue · il cliente rinuncia|Diagnosi · scheda ANNULLATA (transizione 4)|
|Bozza, per ogni ricambio|aggiunge un ricambio · bozza completa · rinuncia del cliente|Ripete il ciclo · passa all'invio o alla verifica · scheda ANNULLATA (transizione 11)|
|Ricambio|FUORI\_PRODUZIONE · giacenza > 0 · giacenza = 0|Scheda NON\_RIPARABILE (transizione 9) · voce IMPEGNATO · voce DA\_ORDINARE|
|Voci da verificare|voci DA\_ORDINARE da verificare · nessuna voce da verificare|Richiesta di verifica · invio diretto|
|Responsabile|ordinabile · fuori produzione|Scheda di nuovo in IN\_DIAGNOSI · scheda NON\_RIPARABILE (transizione 12)|
|Decisione del cliente|richiesta di modifica · rifiuto · approvazione|Modifica del preventivo · scheda ANNULLATA (transizione 18) · approvazione|
|Esito della modifica|solo disponibili o manodopera · nuovo ricambio esaurito · nuovo ricambio FUORI\_PRODUZIONE|Reinvio con nuova notifica (15) · IN\_VERIFICA\_MAGAZZINO (16) · NON\_RIPARABILE (17)|
|Dopo l'approvazione|voci DA\_ORDINARE presenti · nessuna voce DA\_ORDINARE|IN\_ATTESA\_RICAMBI (21) · IN\_RIPARAZIONE (20)|
|Seriale|scheda madre sostituita · seriale invariato|Aggiornamento del seriale · si prosegue|
|Saldo alla consegna|RIPARATA · ANNULLATA · NON\_RIPARABILE|max(0,00 €; totale − 10,00 €) · 0,00 € (trattenuti 10,00 €) · rimborso −10,00 €|

**Note del diagramma.** Sono cinque. La prima ricorda che il Cliente è passivo e riceve la ricevuta e le tre notifiche simulate (Observer, Log4j, RI-03). La seconda descrive il ciclo della bozza e osserva che la diagnosi è sempre avviata prima della bozza (DA-05). La terza spiega la rinuncia anticipata (`registraRinuncia`), ammessa in ACCETTATA, IN\_DIAGNOSI e IN\_VERIFICA\_MAGAZZINO, con scheda ANNULLATA e 10,00 € trattenuti (RF-15). La quarta richiama la guardia `isInviabile()` dell'invio. La quinta spiega la scelta della strategia di saldo.

**Coerenza con gli altri modelli**

* **State machine (§2.3):** 27 transizioni su 29 sono disegnate. La 13 (rinuncia da IN\_VERIFICA\_MAGAZZINO) è solo nella nota sulla rinuncia; la 3 (ricambio aggiunto da ACCETTATA) non è disegnata, perché il diagramma fa sempre passare dalla diagnosi (DA-05). La transizione 29 coincide con il nodo finale. Gli stati e i valori delle azioni coincidono con le azioni di ingresso del §2.3: RIPARATA, NON\_RIPARABILE e IN\_ATTESA\_APPROVAZIONE producono ciascuno la notifica prevista, anche in caso di rientro dopo la modifica.
* **Sequence diagram (§2.4):** `sequenceAccettazione` corrisponde al passo 1; `sequencePreventivo` ai passi 2, 3 e 4 e all'approvazione del passo 5; `sequenceOrdinePezzoRicambio` all'ordine e alla ricezione del passo 5; `sequenceConsegna` ai passi 6 e 7. Valgono le stesse guardie: ricambio già fuori produzione prima della giacenza, preventivo inviabile (`isInviabile()`), saldo scelto dallo stato.
* **Specifica e requisiti:** i tre flussi di eccezione del fuori produzione (in bozza, in verifica, in modifica), il rifiuto, la rinuncia, il seriale duplicato e la scheda già attiva sono disegnati (RF-02, RF-15, RF-16, RF-18). Il flusso «consegna in stato non ammesso» (§2.4.3) non è disegnato: sta solo nel sequence diagram, perché nell'activity ogni ramo parte dallo stato giusto.

!\[Activity Diagram del flusso officina](Immagini/activityOfficina.svg)

### 2.6 Communication o timing diagram

Per lo scenario **pezzo non in magazzino** (scenario S2 del Documento 3, Parte A) si usa un communication diagram e non un timing diagram: lo scenario coinvolge tutti e tre gli attori, più cambi di stato e la notifica Observer, mentre il timing diagram serve a mostrare vincoli di tempo che qui non ci sono. Il diagramma `communicationPezzoNonInMagazzino` (modello `Pezzo non in magazzino`, issue #34) parte da una scheda IN\_DIAGNOSI con preventivo in BOZZA e arriva alla scheda IN\_RIPARAZIONE. Mostra le stesse chiamate dei sequence diagram `sequencePreventivo` e `sequenceOrdinePezzoRicambio` per il solo percorso dello scenario, ma organizzate per collegamenti tra oggetti invece che per ordine nel tempo.

**Struttura**

* **17 lifeline:** Tecnico Riparatore e Responsabile Magazzino; `menuTecnico` e `menuMagazzino` (livello `cli`, senza tipo perché il package `cli` del modello non ha classi, DA-04); i servizi `PreventivoService`, `SchedaService` e `MagazzinoService`; i repository `RicambioRepository` e `OrdineRepository`; le entità `SchedaRiparazione`, `Preventivo`, `VoceRicambio`, `Ricambio`, `OrdineAcquisto` e `Cliente`; `StatoSchedaState` e `SchedaObserver`.
* **76 messaggi** numerati in modo gerarchico, da 1 a 9.1.4 (profondità massima 7, per la notifica 5.1.2.1.2.2.1). I numeri da 1 a 9 sono le azioni degli attori; ogni livello successivo è una chiamata annidata nell'azione. La gerarchia è completa: ogni messaggio ha il suo padre e non ci sono numeri ripetuti. I messaggi creano due oggetti (`VoceRicambio` al passo 1.1.3.1.3.2 e `OrdineAcquisto` all'8.1.4) e il messaggio verso il Cliente è un segnale asincrono (la notifica simulata con Log4j).
* **Esiti assunti** (nota del diagramma): `isFuoriProduzione()` falso, `isDisponibile()` falso (giacenza 0), `haVociDaOrdinare()` vero, `isInviabile()` vero, `isRicevuto()` falso.

**I nove passi dello scenario**

|N.|Azione|Catena di chiamate principale|Stato risultante|
|-|-|-|-|
|1|Il tecnico aggiunge alla bozza il ricambio esaurito|`PreventivoService.aggiungiRicambio` → `SchedaRiparazione` → `StatoSchedaState` (`isFuoriProduzione`, `aggiungiVoce`, `isDisponibile`) → creazione di `VoceRicambio`; `SchedaService.salva`|IN\_DIAGNOSI (voce DA\_ORDINARE, transizione 6)|
|2|Richiede la verifica al magazzino|`PreventivoService.richiediVerificaMagazzino` → stato (`haVociDaOrdinare`, `cambiaStato`)|IN\_VERIFICA\_MAGAZZINO (7)|
|3|Il Responsabile consulta le schede da verificare|`MagazzinoService.schedeInVerifica` → `SchedaService.cercaPerStato`|—|
|4|Conferma i ricambi ordinabili|`MagazzinoService.confermaRicambiOrdinabili` → stato (`getRicambiDaOrdinare`, `segnaOrdinabile` per ogni ricambio, `cambiaStato`)|IN\_DIAGNOSI (8)|
|5|Il tecnico invia il preventivo|`PreventivoService.inviaPreventivo` → stato (`isInviabile`, `cambiaStato`) → `Preventivo.invia` e `SchedaObserver.aggiorna` → notifica al Cliente|IN\_ATTESA\_APPROVAZIONE (10)|
|6|Registra l'approvazione del cliente|`PreventivoService.approvaPreventivo` → stato (`approva`, `haVociDaOrdinare`, `cambiaStato`)|IN\_ATTESA\_RICAMBI (19 e 21)|
|7|Il Responsabile consulta le schede in attesa di ricambi|`MagazzinoService.schedeInAttesaRicambi` → `SchedaService.cercaPerStato`|—|
|8|Emette l'ordine di acquisto|`MagazzinoService.emettiOrdine` → `Preventivo.getRicambiDaOrdinare`, creazione di `OrdineAcquisto`, `SchedaRiparazione.registraOrdine` → `impostaOrdine`|IN\_ATTESA\_RICAMBI, ordine IN\_CORSO (22)|
|9|Registra la ricezione dell'ordine|`MagazzinoService.registraRicezioneOrdine` → `OrdineRepository.trovaPerId`, `getSchedaAssociata`, stato (`isRicevuto`, `registraRicezione`, `assegnaRicambiOrdinati`, `cambiaStato`)|IN\_RIPARAZIONE (23)|

**Coerenza con gli altri modelli**

* **Sequence diagram:** le 49 coppie (tipo del ricevente, operazione) del communication diagram compaiono tutte in `sequencePreventivo` o in `sequenceOrdinePezzoRicambio` (controllo automatico sul file `.mdj`). Una semplificazione: il passo 1.1.2 chiama `RicambioRepository.trovaPerCodice` direttamente, mentre il sequence passa dal metodo privato `PreventivoService.trovaRicambio`.
* **Class diagram (§2.2):** 64 messaggi su 76 hanno il tag `operazione`, che punta all'operazione reale del class diagram di design (inclusi i due costruttori di `VoceRicambio` e `OrdineAcquisto`). Gli altri 12 sono le 9 azioni degli attori, i 2 getter (`getPreventivo()` e `getSchedaAssociata()`, non modellati come operazioni nel class diagram) e la notifica Log4j.
* **State machine (§2.3):** gli stati attraversati (IN\_DIAGNOSI → IN\_VERIFICA\_MAGAZZINO → IN\_DIAGNOSI → IN\_ATTESA\_APPROVAZIONE → IN\_ATTESA\_RICAMBI → IN\_RIPARAZIONE) usano le transizioni 6, 7, 8, 10, 19, 21, 22 e 23.
* **AD-03:** ogni servizio termina con `SchedaService.salva`, che delega a `SchedaRepository.salva` e salva in una sola transazione scheda, stati, preventivo, voci, ordine e giacenza e reperibilità dei ricambi coinvolti (nota del diagramma). Anche `cercaPerId` e `cercaPerStato` passano da `SchedaRepository`.

!\[Communication Diagram – pezzo non in magazzino](Immagini/communicationPezzoNonInMagazzino.svg)

### 2.7 Package diagram e component diagram

Due diagrammi del modello `design` (issue #48, PR #59, 16/12/2026) descrivono la vista di sviluppo (§3.5): il package diagram mostra le dipendenze tra i package, il component diagram mostra i componenti e le interfacce che si scambiano. Fonti: struttura del §3.3, class diagram di design (§2.2) e codice di `main` del 15/12/2026. Il package diagram si ricava dagli stessi package del modello (`design / it / unibg / techrepair`); per disegnarlo sono stati aggiunti al modello i package `app` e `cli`, senza classi.

#### 2.7.1 Package diagram

Il diagramma `packageDiagram` ha otto package e 13 dipendenze, più tre note (livelli di AD-01, contenuto dei package, verifica sui cicli).

|Dipendenza|Motivo|
|-|-|
|`app` → `cli`|Crea il menu principale|
|`app` → `servizi`|Crea i quattro servizi|
|`app` → `persistenza`|Crea il database e i repository SQLite|
|`app` → `notifica`|Crea `NotificaClienteObserver` e lo passa a `SchedaService`|
|`cli` → `servizi`|I menu chiamano i servizi|
|`cli` → `dominio`|I menu intercettano le eccezioni e mostrano le enumerazioni|
|`servizi` → `dominio`|Orchestrano le entità|
|`servizi` → `repository`|Usano le interfacce di accesso ai dati|
|`repository` → `dominio`|Le interfacce usano i tipi del dominio|
|`persistenza` → `repository`|Realizza le cinque interfacce|
|`persistenza` → `dominio`|Ricostruisce le entità dal database|
|`notifica` → `dominio`|Realizza `SchedaObserver`|
|`dominio` → `saldo`|Gli stati scelgono la strategia di saldo|

!\[Package Diagram](Immagini/packageDiagram.svg)

**Verifiche di coerenza** (eseguite il 18/12/2026 sul file `.mdj` e sul codice di `main` del 17/12/2026)

* **Con il §3.3.1:** le 13 dipendenze disegnate coincidono con la tabella, che per `app` indica «tutti» i package. Il diagramma disegna solo quelle verso i componenti che `app` crea; nel codice `app` usa anche le interfacce di `repository` per costruire i servizi (nota del diagramma).
* **Nessun ciclo:** il grafo è aciclico, con le dipendenze del diagramma e con gli `import` del codice (§4.3).
* **Con il codice:** le dipendenze tra package ricavate dagli `import` sono quelle del diagramma più `app` → `repository`. Il test `VerificaCicliPackageTest` (15/12/2026) controlla a ogni esecuzione dei test l'assenza di cicli e il rispetto della stessa tabella di dipendenze ammesse (§3.3.2).
* **Contenuto dei package** (nota del diagramma): `dominio` 32 tipi, `saldo` 4, `notifica` 1, `repository` 5, `servizi` 5 (i 47 tipi generati); `cli` 3 classi e `app` 1, `persistenza` 8, scritte a mano (§4.6).

#### 2.7.2 Component diagram

Il diagramma `componentDiagram` ha un componente per package (Documento 4, §4.5), due librerie esterne, sette interfacce e le relazioni che le collegano. La notazione è quella UML: la realizzazione dell'interfaccia indica il componente che la fornisce, la dipendenza indica chi la richiede.

|Componente|Package|Fornisce|Richiede|
|-|-|-|-|
|`Avvio`|`app`|—|`Console`, `Servizi`, `Persistenza`, `NotificheCliente` (e Log4j per il log di avvio)|
|`Console`|`cli`|—|`Servizi`, `Dominio`|
|`Servizi`|`servizi`|—|`Dominio` e i cinque repository|
|`Dominio`|`dominio`|—|`SchedaObserver`, `CalcoloSaldoStrategy`|
|`Persistenza`|`persistenza`|`ClienteRepository`, `DispositivoRepository`, `SchedaRepository`, `RicambioRepository`, `OrdineRepository`|`Dominio`, «library» SQLite JDBC|
|`NotificheCliente`|`notifica`|`SchedaObserver`|`Dominio`, «library» Log4j|
|`CalcoloSaldo`|`saldo`|`CalcoloSaldoStrategy`|—|

Il package `repository` non è un componente: le sue cinque interfacce stanno sul diagramma, fornite da `Persistenza` e richieste da `Servizi`. Anche `SchedaObserver` (definita in `dominio`) e `CalcoloSaldoStrategy` sono richieste da `Dominio`, che non conosce le implementazioni: è l'inversione delle dipendenze di §3.2. Il diagramma ha 9 componenti, 7 interfacce, 7 realizzazioni e 18 dipendenze, più due note: la prima spiega la corrispondenza con i package, la seconda precisa che `SchedaService` riceve l'osservatore nel costruttore (collegamento non disegnato per leggibilità).

!\[Component Diagram](Immagini/componentDiagram.svg)

**Verifiche di coerenza** (eseguite il 18/12/2026)

* **Con il package diagram:** le dipendenze tra componenti corrispondono a quelle tra package (§2.7.1), una volta sostituito il package `repository` dalle sue interfacce.
* **Con il class diagram (§2.2) e §4.5.3:** le operazioni mostrate sulle sette interfacce coincidono con quelle del modello (cinque repository con 2, 3, 5, 3 e 3 operazioni; `SchedaObserver.aggiorna`; `CalcoloSaldoStrategy.calcolaSaldo`).
* **Con il codice:** `Persistenza` fornisce tutte le interfacce (le cinque classi `Sqlite...Repository`), `NotificheCliente` fornisce `SchedaObserver` e `CalcoloSaldo` fornisce `CalcoloSaldoStrategy` (le tre strategie). Il componente `Avvio` corrisponde ad `App.creaApplicazione`, che assembla gli altri.

## 3\. Software Architecture

### 3.1 Contesto e driver architetturali

L'architettura nasce dal bilanciamento tra requisiti funzionali e requisiti di qualità e si descrive in funzione degli stakeholder e delle loro preoccupazioni (IEEE 1471).

|Stakeholder|Preoccupazioni (concern)|Viste che li servono|
|-|-|-|
|Tecnico Riparatore, Responsabile Magazzino (utenti della console)|Flussi di lavoro corretti, messaggi d'errore chiari (RQ-03), dati persistenti (RQ-02)|Logica, scenari|
|Cliente (attore passivo)|Importi esatti (RQ-01), notifiche (RF-06, RF-12, RF-16)|Scenari, processi|
|Team di sviluppo|Sapere dove implementare cosa, testare la logica (RQ-05)|Sviluppo, logica|
|Chi mantiene il sistema|Modificabilità, package senza cicli (RQ-04), portabilità (RQ-06)|Sviluppo|
|Docenti|Coerenza tra modelli, codice e documenti, tracciabilità|Tutte, tracciabilità (§4.7)|

Gli attributi di qualità del Documento 3 (§3.6) guidano le scelte architetturali così:

|Attributo|Implicazione sull'architettura|
|-|-|
|RQ-01 Correttezza dei calcoli monetari|Calcolo del saldo isolato in una strategia dedicata, importi in `BigDecimal`|
|RQ-02 Integrità dei dati|Regole di integrità nel dominio, vincoli di unicità sul database|
|RQ-03 Usabilità della console|Interfaccia separata dalla logica, nessuna regola di business nella console|
|RQ-04 Manutenibilità|Livelli, interfacce, package senza cicli, information hiding|
|RQ-05 Testabilità e tracciabilità|Logica indipendente dalla console, repository sostituibili nei test|
|RQ-06 Portabilità|Database embedded, nessun percorso assoluto|

Vincoli dati (Documento 3, §2.4 e Project Plan): Java con Maven, Log4j, database embedded, interfaccia solo a riga di comando, un operatore alla volta in una sola sede, notifiche simulate.

### 3.2 Stile architetturale

**Scelta: architettura a livelli (layered), in un'unica applicazione standalone**, descritta con lo schema problema – contesto – modello di sistema – componenti – connettori – struttura di controllo.

* **Problema:** servizi distinti organizzabili gerarchicamente: interazione con l'operatore, regole dell'officina, accesso ai dati.
* **Contesto:** un solo processo Java, un operatore alla volta (Documento 3, §2.5), nessun servizio esterno da installare.
* **Modello di sistema:** una gerarchia di livelli in cui ogni livello usa solo quelli sottostanti e quello inferiore non conosce quelli superiori.
* **Componenti:** gruppi di classi, uno per package.
* **Connettori:** chiamate di metodo.
* **Struttura di controllo:** un solo thread di controllo, guidato dai menu della console.
* **Variante adottata:** il dominio è visibile a tutti i livelli ma non dipende da nessuno. Limitare la visibilità al solo livello adiacente costringerebbe a duplicare le entità a ogni livello.
Nel sistema compaiono anche altri due stili, perché in pratica un'architettura è quasi sempre una miscela di stili:
* **Invocazione implicita** per le notifiche (pattern Observer): la scheda genera eventi senza sapere quale componente reagirà.
* **Repository** per la persistenza: dati di lunga durata la cui integrità è importante, con un componente di memoria e componenti computazionali che lo usano.
Stili considerati e scartati:
* **Programma principale con subroutine:** decomposizione per funzioni con dati condivisi, che rende difficile cambiare la rappresentazione dei dati.
* **Pipes and filters:** non c'è un flusso continuo di dati da trasformare.
* **Client-server o microservizi:** il sistema è standalone e usato da un operatore. Un'applicazione monolitica è la scelta più semplice e meno costosa nelle prime fasi di un progetto.
* **MVC:** serve a separare interfacce utente flessibili. Con la sola console la separazione tra `cli` e `servizi` ottiene lo stesso scopo e consente di sostituire la console in futuro (scenario CC2, §3.6).
I livelli e i package che li realizzano, con i nomi del modello StarUML:

|Livello|Responsabilità|Package|
|-|-|-|
|Presentazione|Menu di scelta ruolo, lettura dell'input, stampa dei risultati e dei messaggi d'errore. Nessuna regola di business|`cli` (package nel modello, classi solo nel codice)|
|Logica applicativa|Quattro servizi che orchestrano entità e repository: `ClienteService`, `SchedaService`, `PreventivoService`, `MagazzinoService`|`servizi`|
|Dominio|Entità, enumerazioni, regole di integrità, pattern State, interfaccia `SchedaObserver`, validazione ed eccezioni; il calcolo del saldo (pattern Strategy) è in un package a parte|`dominio`, `saldo`|
|Adattatori del dominio|`notifica` implementa l'interfaccia `SchedaObserver`; `repository` contiene i contratti di accesso ai dati, definiti dal dominio e implementati dalla persistenza|`notifica`, `repository`|
|Persistenza|Implementazione JDBC dei repository sul database embedded|`persistenza` (otto classi scritte a mano)|

I package `notifica` e `repository` applicano l'inversione delle dipendenze: il dominio definisce le interfacce e non conosce chi le realizza, quindi `servizi` e `dominio` non dipendono né dal database né dal canale di notifica. Un package aggiuntivo, `app` (package nel modello, classe solo nel codice), contiene l'avvio dell'applicazione e assembla i componenti: crea le implementazioni di `persistenza` e `notifica` e le passa ai servizi (`App.creaApplicazione`). Non è un livello, ma è l'unico punto che conosce tutti gli altri.

### 3.3 Struttura a package

> \*\*Adottata nel modello:\*\* questa è la struttura dei package del class diagram di design (file `TR\_DiagramsUML.mdj` del 26/11/2026), che sostituisce la proposta iniziale (`domain`, `service`, `persistence`, con `saldo` e `repository` come sotto-package di `domain`). Va approvata dal team insieme ad AD-01. Il package radice è `it.unibg.techrepair`; il codice è un solo progetto Maven (`Codice/techrepair`, `groupId` `it.unibg`, `artifactId` `techrepair`, Java 17), con questa stessa struttura a package.

```
it.unibg.techrepair
├── app           avvio dell'applicazione e assemblaggio dei componenti (classe App)
├── cli           interfaccia console (MenuPrincipale, MenuTecnico, MenuMagazzino)
├── servizi       ClienteService, SchedaService, PreventivoService, MagazzinoService
├── dominio       entità, enumerazioni, State, SchedaObserver, Validatore, eccezioni
├── saldo         pattern Strategy per il calcolo del saldo
├── notifica      NotificaClienteObserver (Log4j)
├── repository    interfacce di accesso ai dati
└── persistenza   implementazione JDBC dei repository su SQLite (DatabaseManager, cinque repository Sqlite...)
```

#### 3.3.1 Dipendenze

|Package|Usa|Fonte|
|-|-|-|
|`app`|Tutti (disegnate quelle verso i componenti che crea)|Package diagram (§2.7) e codice|
|`cli`|`servizi`, `dominio`|Package diagram (§2.7) e codice|
|`servizi`|`dominio`, `repository`|Modello|
|`dominio`|`saldo`|Modello|
|`notifica`|`dominio`|Modello|
|`repository`|`dominio`|Modello|
|`persistenza`|`repository`, `dominio`|Package diagram (§2.7) e codice|
|`saldo`|Nessun package del progetto|Modello|

Con queste dipendenze i servizi usano le interfacce dei repository e non conoscono il database scelto: è ciò che rende il database sostituibile (scenario CC1, §3.6). Allo stesso modo `SchedaService` riceve un `SchedaObserver` nel costruttore e non conosce `notifica` (scenario CC3). Dentro `servizi`, `PreventivoService` e `MagazzinoService` usano `SchedaService` e non il contrario.

#### 3.3.2 Regole di struttura

1. Nessun ciclo tra package (Project Plan, §4). Sul modello non ce ne sono (analisi sui tipi di attributi, parametri, associazioni e dipendenze; package diagram, §2.7); sul codice l'analisi degli `import` (28/11, 17/12 e 20/12/2026) non ne trova (§4.3). Dal 15/12/2026 il test `VerificaCicliPackageTest` controlla a ogni esecuzione dei test l'assenza di cicli e le dipendenze ammesse della tabella del §3.3.1; a fine sprint 4 si ricontrolla con JDepend o Structure101.
2. Information hiding: classi `package-private` quando non servono fuori dal package, attributi `private`, interfacce pubbliche minime.
3. Il database si raggiunge solo da `persistenza`.
4. La console (`System.in` e `System.out`) si usa solo in `cli`. Le notifiche passano da Log4j: il logger dedicato di `NotificaClienteObserver` ha un ConsoleAppender e un FileAppender (RV-02, RI-03; AD-05).
5. Nessun percorso assoluto in nessun package (RQ-06), compreso quello del file di log.

#### 3.3.3 Cicli: punti di attenzione

* **State e Observer richiedono che la scheda e i suoi stati e osservatori si conoscano a vicenda.** `StatoSchedaState`, i dieci stati concreti, `SchedaObserver` e `SchedaRiparazione` stanno nello stesso package `dominio` (un ciclo dentro un solo package è accettabile). L'implementazione `NotificaClienteObserver` sta fuori, in `notifica`, e dipende da `dominio` ma non viceversa: nessun ciclo.
* **Strategy:** `saldo` non dipende da nessuno, perché le strategie ricevono l'importo (`BigDecimal`) e non l'entità. La strategia è scelta dalle tre classi di stato `RiparataState`, `AnnullataState` e `NonRiparabileState` nell'operazione `consegna`, e non dal servizio come ipotizzato all'inizio. Per questo `dominio` dipende da `saldo` (una sola direzione).
* **Repository:** le interfacce usano i tipi del dominio e il dominio non conosce i repository.

> \*\*DA COMPLETARE\*\* · \*Si aspetta:\* approvazione del team sulla struttura a package (di fatto adottata dal codice e disegnata nel package diagram); avvio del menu in `App.main` · \*Da:\* riunione del lunedì; implementazione dei livelli mancanti · \*Quando:\* sprint 3

### 3.4 Decisioni architetturali

Le decisioni importanti sono registrate con uno schema fisso (problema, decisione, stato, presupposti, alternative, motivazione, implicazioni, appunti). Le decisioni del team si prendono per consenso; se non si raggiunge l'accordo decide il Project Manager con un commento nell'issue (Documento 2, §4.2).

**AD-01 – Architettura a livelli**

|Elemento|Descrizione|
|-|-|
|Problema|Strutturare il sistema in modo manutenibile, testabile e portabile (RQ-04, RQ-05, RQ-06), con quattro persone che lavorano in parallelo|
|Decisione|Package `cli`, `servizi`, `dominio`, `saldo`, `notifica`, `repository`, `persistenza`, più il package di avvio `app`, sotto la radice `it.unibg.techrepair`; dominio condiviso|
|Stato|Adottata nel class diagram di design (26/11/2026), da approvare dal team|
|Presupposti|Un solo processo, un operatore alla volta, prestazioni non stringenti (RP-01)|
|Alternative|Programma principale con subroutine, MVC, client-server o microservizi|
|Motivazione|Accoppiamento debole tra livelli: console e database si cambiano senza toccare le regole; la logica si testa con JUnit senza console; il lavoro si divide per package|
|Implicazioni|Più classi e interfacce; ogni operazione attraversa i livelli (effetto sulle prestazioni trascurabile per RP-01); servono controlli sui cicli|
|Appunti|Nessuno|

**AD-02 – Applicazione standalone con interfaccia console**

|Elemento|Descrizione|
|-|-|
|Problema|Come interagiscono con il sistema Tecnico e Responsabile Magazzino|
|Decisione|Applicazione Java a riga di comando con menu iniziale di scelta ruolo, senza password|
|Stato|Approvata (RI-01, perimetro del Project Plan)|
|Presupposti|Il Cliente non usa mai il sistema, comunica con il tecnico|
|Alternative|Interfaccia grafica o web (fuori perimetro)|
|Motivazione|Perimetro del progetto e ore a disposizione|
|Implicazioni|La sicurezza con password non è inclusa (Documento 3, §3.6); `cli` deve restare sostituibile|
|Appunti|Nessuno|

**AD-03 – Persistenza su database embedded dietro interfacce repository**

|Elemento|Descrizione|
|-|-|
|Problema|Persistere i dati (RD-01, RD-02, RD-03) senza servizi esterni da installare (RI-02, RQ-06)|
|Decisione|Database embedded SQLite (driver `org.xerial:sqlite-jdbc` 3.54.1.0) raggiunto solo da `persistenza` con JDBC, attraverso repository le cui interfacce stanno in `repository`. `SchedaRepository.salva` salva in una sola transazione l'intera scheda (stati, preventivo, voci, pagamenti, ordine) con giacenza e reperibilità dei ricambi coinvolti|
|Stato|Adottata e realizzata: SQLite è nel `pom.xml` (issue #32, PR #43, 27/11/2026); le classi di `persistenza` sono scritte (issue #51, PR #58, fusa in `main` il 17/12/2026)|
|Presupposti|Un operatore alla volta; dati che devono sopravvivere al riavvio (RQ-02)|
|Alternative|File piatti (poco affidabili per l'integrità), database con server esterno (violerebbe RI-02 e RQ-06)|
|Motivazione|Portabilità, integrità, sostituibilità del database|
|Implicazioni|Criteri: solo dipendenza Maven (soddisfatto); file in percorso relativo (soddisfatto: `data/techrepair.db`, esclusa da `.gitignore`; `DatabaseManager` rifiuta percorsi assoluti o fuori dalla cartella di lavoro, §4.5.4); importi decimali esatti: SQLite non ha un tipo decimale, quindi gli importi si salvano come interi in centesimi (`INTEGER`), come verificano `DatabaseSetupTest` e `SqlitePersistenzaTest` (10,00 € diventa 1000 centesimi e torna `BigDecimal` con due decimali); transazioni: `SchedaRepository.salva` salva l'intera scheda in una sola transazione con rollback in caso di errore; licenza libera. Le entità espongono `setId...` e factory `ricostruisci` per il caricamento dal database (compromesso sull'information hiding, §2.2), usati da `persistenza`|
|Appunti|Corrisponde allo stile Repository (§3.2)|

**AD-04 – Tre design pattern: State, Strategy, Observer**

|Elemento|Descrizione|
|-|-|
|Problema|Il comportamento della scheda dipende dallo stato (RV-04), il calcolo del saldo varia con l'esito (RF-14), le notifiche devono essere disaccoppiate dalla scheda (RI-03)|
|Decisione|State per la scheda, Strategy per il saldo, Observer per le notifiche|
|Stato|Approvata (Project Plan, §8; Specifica Logica, §6)|
|Presupposti|Stati, esiti e canali di notifica possono aumentare|
|Alternative|`if`/`switch` sullo stato e sull'esito, chiamata diretta del codice di notifica|
|Motivazione|Nuovi stati, esiti e canali si aggiungono con nuove classi senza toccare quelle esistenti|
|Implicazioni|Più classi (dieci stati, tre strategie); i cicli tra scheda, stati e osservatori vanno gestiti (§3.3.3); `dominio` dipende da `saldo` perché sono gli stati a scegliere la strategia|
|Appunti|Dettaglio nel §4.4|

**AD-05 – Log4j e notifiche simulate**

|Elemento|Descrizione|
|-|-|
|Problema|Tracciare eventi e notifiche senza usare la console, riservata all'interazione (RV-02, RI-03)|
|Decisione|Log4j per eventi e notifiche; nessun `System.out.println` fuori da `cli`. `NotificaClienteObserver` usa un logger dedicato con ConsoleAppender (le notifiche si vedono in console, RI-03) e FileAppender (traccia su file)|
|Stato|Approvata|
|Presupposti|Le notifiche sono simulate, nessun invio reale|
|Alternative|`System.out.println` (vietato), `java.util.logging`|
|Motivazione|Requisito del Project Plan e del Documento 3|
|Implicazioni|Dipendenze `log4j-api` e `log4j-core` nel `pom.xml`; configurazione senza percorsi assoluti, anche per il FileAppender. Dal 13/12/2026 (issue #49) il `log4j2.xml` configura il logger dedicato `it.unibg.techrepair.notifica` (Console e file `logs/techrepair.log`, `additivity=false`) e lascia il root logger solo su file; un test (`AppTest`) verifica la configurazione e il percorso relativo (DA-06, chiusa)|
|Appunti|Log4j, JUnit e il driver del database sono le librerie esterne Maven del progetto|

**AD-06 – Generazione del codice una sola volta da StarUML (MDA parziale)**

|Elemento|Descrizione|
|-|-|
|Problema|Partire dal modello senza sovrascrivere il codice scritto a mano|
|Decisione|Le classi Java si generano una sola volta, a modello stabile (fine sprint 2), con un commit dedicato; poi si lavora sul codice|
|Stato|Approvata (Project Plan, §8; Documento 2, §2.6)|
|Presupposti|Il class diagram di design è stabile prima della generazione|
|Alternative|Scrivere tutto a mano; rigenerare più volte (sovrascriverebbe il codice a mano)|
|Motivazione|Coerenza tra modello e codice con costo contenuto|
|Implicazioni|Dopo la generazione la manutenzione avviene sul codice e non sul modello; nomi scelti per evitare collisioni (per esempio `StatoSchedaState`); campo derivato `Preventivo.totaleCalcolato` tolto a mano dopo la generazione; elenco delle classi generate nel §4.6|
|Appunti|La generazione richiede la label *Critical Section*|

**AD-07 – Tipi per importi e date**

|Elemento|Descrizione|
|-|-|
|Problema|Evitare errori di arrotondamento sugli importi e ordinare gli eventi nello stesso giorno (RQ-01)|
|Decisione|`BigDecimal` a due decimali per gli importi, `LocalDateTime` per `CambioStato`|
|Stato|Approvata (Specifica Logica, §1)|
|Presupposti|Nessuna valuta diversa dall'euro|
|Alternative|`double`, `LocalDate`|
|Motivazione|`double` introduce errori di arrotondamento; `LocalDate` non distingue eventi nella stessa giornata|
|Implicazioni|Operazioni aritmetiche con i metodi di `BigDecimal`|
|Appunti|Nessuno|

**AD-08 – Validazione ed errori con eccezioni non controllate**

|Elemento|Descrizione|
|-|-|
|Problema|Applicare le regole di RF-18 senza duplicarle e senza metterle in `cli`|
|Decisione|`Validatore` (classe di utilità con soli metodi statici) solleva `DatiNonValidiException`; `OperazioneNonConsentitaException` segnala un'operazione non ammessa dallo stato o da un vincolo di dominio; `ElementoNonTrovatoException` (in `servizi`) segnala un identificativo o un criterio inesistente. Le tre estendono `RuntimeException`|
|Stato|Presente nel modello, da approvare dal team|
|Presupposti|Gli errori arrivano fino a `cli`, che li mostra all'operatore|
|Alternative|Eccezioni controllate, codici di ritorno|
|Motivazione|Firme dei metodi semplici, regole in un solo punto, test con `assertThrows`|
|Implicazioni|`cli` deve intercettare le tre eccezioni e stampare un messaggio chiaro (RQ-03); i test JUnit verificano ogni regola della Specifica (§7)|
|Appunti|Nessuno|

#### Decisioni aperte

|ID|Questione|Si aspetta|Proposta provvisoria|
|-|-|-|-|
|DA-01|Prodotto del database embedded|—|Chiusa: SQLite con driver `sqlite-jdbc` (AD-03, PR #43)|
|DA-02|Notifiche su console senza usare `System.out` fuori da `cli`|Conferma del team|Chiusa nel modello: `NotificaClienteObserver` usa un logger Log4j con ConsoleAppender e FileAppender (AD-05). Resta la riserva del punto 5 del §2.2: `SchedaService` ha un solo osservatore|
|DA-03|Package radice e numero di progetti Maven|—|Chiusa: radice `it.unibg.techrepair`, un solo progetto Maven in `Codice/techrepair`|
|DA-04|Le classi di `cli` e di `app` non sono nel modello|Team|Scriverle a mano sul codice già generato: sono console e avvio. **Chiusa (13/12/2026, issue #49):** `App` spostata in `it.unibg.techrepair.app`; `cli` scritta a mano con `MenuPrincipale`, `MenuTecnico` e `MenuMagazzino`. Le classi restano fuori dal modello StarUML, che dal 16/12/2026 contiene i due package `app` e `cli`, vuoti (§2.7)|
|DA-05|Ricambio fuori produzione aggiunto allo stato ACCETTATA (§2.3, punto 1)|Team, con aggiornamento della Specifica (§5)|Aggiungere la guardia anche alla transizione da ACCETTATA e una transizione verso NON\_RIPARABILE, oppure far passare la scheda sempre da IN\_DIAGNOSI. Sequence, activity e communication diagram seguono già la seconda opzione|
|DA-06|Configurazione Log4j: il `log4j2.xml` del codice ha solo il root logger con Console e file, quindi anche i log tecnici vanno in console e si mescolano al menu della `cli`|Team|Un logger dedicato alle notifiche (`it.unibg.techrepair.notifica`) con Console e file, e il root logger solo su file. **Chiusa (13/12/2026, issue #49):** configurazione adottata nel `log4j2.xml`|

### 3.5 Viste architetturali

Si usa il modello 4+1: ogni vista ha un punto di vista e diagrammi UML associati.

|Vista|Serve a|Diagrammi|Stato|
|-|-|-|-|
|Logica|Sviluppatori e docenti: elementi principali e loro interazioni|Class diagram di design (§2.2), state machine (§2.3)|Diagrammi nel modello e SVG esportati|
|Sviluppo|Sviluppatori e chi mantiene: moduli, package, livelli|Package diagram, component diagram (§2.7); struttura testuale in §3.3|Package diagram e component diagram nel modello e SVG esportati (§2.7)|
|Processi|Comportamento dei flussi|Sequence, communication, activity (§2.4 – §2.6)|Diagrammi scritti, con figure|
|Distribuzione|Allocazione su nodi fisici|Nessuno|Non necessaria (vedi sotto)|
|Scenari (+1)|Guida delle altre quattro viste|Use case (Documento 3, §4)|Disponibile|

* **Vista dei processi:** serve soprattutto quando c'è concorrenza significativa. Qui c'è un solo thread e un operatore alla volta (Documento 3, §2.5): i diagrammi di questa vista descrivono il comportamento dei flussi, non il parallelismo.
* **Vista di distribuzione:** non viene prodotta. L'applicazione gira su un solo PC, il database embedded è nello stesso processo e non ci sono servizi esterni (RQ-06); un deployment diagram non aggiungerebbe informazioni.
* **Scenari guida:** gli use case *Accetta Dispositivo e Crea Scheda*, *Invia Preventivo* (il più ricco, con verifica magazzino, modifica, rifiuto e fuori produzione), *Ordina Pezzo di Ricambio* e *Consegna Dispositivo Riparato*. Corrispondono ai sequence diagram del §2.4.
* **Altre viste:** la vista a moduli corrisponde a decomposizione, uso e livelli del §3.3; la vista di allocazione (incarico di lavoro) corrisponde ai ruoli del Project Plan (§7).

### 3.6 Valutazione dell'architettura

Si usa una valutazione a scenari in forma ridotta, senza un ATAM completo. Gli scenari sono gli use case (S1 – S4 del Documento 3, Parte A) e i casi di cambiamento seguenti.

|Scenario|Cosa cambia|Esito|
|-|-|-|
|CC1 – Sostituire il database embedded|Solo `persistenza` (dipendenza Maven e configurazione)|Supportato grazie ad AD-03|
|CC2 – Sostituire la console con un'interfaccia grafica|Solo `cli` e `app`|Supportato, purché nessuna regola di business stia in `cli`|
|CC3 – Notifiche reali via email o SMS|Un nuovo osservatore concreto in `notifica`, registrato in `app`; con più canali serve un osservatore composito, perché `SchedaService` ne riceve uno solo|Supportato grazie ad AD-04, con una piccola aggiunta|
|CC4 – Nuovo esito con un calcolo del saldo diverso|Una nuova strategia in `saldo` e la sua scelta nella classe di stato interessata|Supportato grazie ad AD-04|
|CC5 – Nuovo stato della scheda|Enumerazione `StatoScheda`, nuova sottoclasse di `StatoSchedaState`, `StatoSchedaState.daStato`, transizioni nelle classi di stato esistenti, state machine, menu|Supportato ma non localizzato: punto di sensibilità|
|CC6 – Più operatori contemporanei o più sedi|Persistenza e concorrenza|Non supportato: fuori dalle assunzioni del Documento 3 (§2.5)|

**Punti di sensibilità, compromessi e rischi** (vocabolario ATAM):

* **Punto di sensibilità:** le interfacce dei repository, da cui dipendono modificabilità e testabilità; la coerenza tra giacenza e reperibilità, da cui dipende l'integrità dei dati.
* **Punto di compromesso:** livelli e interfacce migliorano la modificabilità ma aumentano il numero di classi e il costo di ogni operazione. Per RP-01 il costo in prestazioni è accettabile.
* **Rischi:** cicli tra package causati da State e Observer, assenti nel modello e nel codice del 20/12/2026 (§4.3), da ricontrollare a ogni modifica (§3.3.3); un servizio che accumula troppe responsabilità: `SchedaService` ha 14 operazioni ed è il candidato God class da tenere d'occhio con le metriche (§4.3, §4.4.5).
La valutazione è fatta sul progetto e non sul codice: può solo prevedere il comportamento del sistema.

**Verifica sul codice (20/12/2026, dopo la PR #60).** Con tutti i corpi scritti gli scenari reggono: CC1 (cambio di DBMS) tocca solo `persistenza`, perché `java.sql` e il driver SQLite compaiono negli `import` di quel package e di nessun altro; CC2 (nuova interfaccia utente) tocca solo `cli`, che importa soltanto `servizi` e `dominio` e che è l'unico a usare `System.out`, `System.in` e `System.err`; CC3 (nuovo canale di notifica) richiede un'implementazione di `SchedaObserver`, perché `SchedaService` aggancia lo stesso osservatore a ogni scheda creata o riletta dal database (gli osservatori non sono salvati; test `osservatoreRiagganciatoDopoIlRiavvioDelServizio`). Il rischio God class di `SchedaService` resta sotto controllo: 12 operazioni pubbliche e WMC 18 sul codice (14 nel modello), 423 righe per i quattro servizi insieme (§4.3).

> \*\*DA COMPLETARE\*\* · \*Si aspetta:\* ripetizione del controllo dei cicli e delle dipendenze con JDepend o Structure101 (il test `VerificaCicliPackageTest` li verifica già a ogni esecuzione dei test) · \*Da:\* Responsabile sviluppo e test · \*Quando:\* sprint 4 (22/12 – 4/1)

## 4\. Software Design

### 4.1 Approccio

Il design è orientato agli oggetti e procede in tre passi, che si ripetono: identificare gli oggetti, determinarne attributi e servizi, determinare le relazioni.

|Passo|Contributo nel progetto|Stato|
|-|-|-|
|Oggetti|Modello del dominio (Documento 3, §5; Specifica Logica, §1)|Scritto|
|Attributi|Specifica Logica, §1 (attributi, tipi, vincoli)|Scritto|
|Servizi (operazioni)|Class diagram di design: 209 operazioni, da verificare con i sequence diagram|Scritto|
|Relazioni|Associazioni, generalizzazioni e dipendenze del class diagram di design|Scritto|

Dal modello del dominio non emergono gerarchie di specializzazione tra le entità: l'ereditarietà compare solo nei pattern (dieci stati che estendono `StatoSchedaState`, tre strategie e un osservatore che realizzano un'interfaccia) e nelle tre eccezioni che estendono `RuntimeException`, quindi gli alberi di ereditarietà hanno profondità 1. Il design aggiunge al dominio le classi di soluzione (servizi, repository, console). Class diagram, sequence diagram e state machine si raffinano a vicenda, come previsto dal processo iterativo del Documento 2.

### 4.2 Principi e regole di progetto

I principi di progetto seguenti diventano regole del team (proposta, da approvare insieme ad AD-01).

* **Astrazione.** Astrazione dei dati: ogni entità incapsula stato e operazioni. Astrazione procedurale: ogni caso d'uso è un metodo di un servizio. Le parti che possono variare stanno dietro un'interfaccia: repository, strategia, osservatore, stato.
* **Modularità.** Coesione: ogni classe ha un solo motivo di cambiamento; lo scopo si deve poter descrivere in una frase senza "e" né riferimenti temporali. Accoppiamento: si passano solo dati semplici o oggetti di dominio tramite metodi, mai variabili globali né accesso diretto ai campi di altri oggetti.
* **Information hiding.** Attributi `private`, classi `package-private` se possibile. Ogni package nasconde un segreto: `cli` il formato di input e output, `persistenza` lo schema e il prodotto del database, `dominio` le regole del dominio.
* **Complessità.** Metodi corti e complessità ciclomatica massima di 10 per metodo (soglia di McCabe). Si usano più metriche insieme, perché nessuna basta da sola.
* **Struttura del sistema.** Grafo dei package aciclico e a livelli. Si applica la legge di Demetra come euristica: un metodo invia messaggi solo ai propri parametri, ai propri attributi e a sé stesso.
* **Ripartizione delle responsabilità.** Le regole che proteggono le invarianti (giacenza non negativa, reperibilità coerente, preventivo bloccato dopo l'approvazione) stanno nelle entità; ai servizi spetta solo l'orchestrazione tra più entità e repository. Serve a evitare una God class.
* **Validazione.** Le regole di RF-18 stanno nel dominio e nei servizi, non nella console: così si testano con JUnit senza input da tastiera.

**Applicazione nel class diagram di design** (verificata sul modello del 26/11/2026)

* **Astrazione:** le parti che variano stanno dietro interfacce o classi astratte: cinque repository, `CalcoloSaldoStrategy`, `SchedaObserver`, `StatoSchedaState`.
* **Information hiding:** tutti gli attributi sono `private`; 11 operazioni sono `package-private`. Eccezioni documentate: sei metodi `setId...` pubblici e tre factory statiche `ricostruisci`, che servono a `persistenza` per caricare le entità (AD-03).
* **Ripartizione delle responsabilità:** le invarianti stanno nelle entità (`Ricambio.impegna` richiede giacenza positiva, `Preventivo.verificaModificabile` blocca i preventivi approvati o rifiutati, `Dispositivo.aggiungiScheda` impedisce una seconda scheda attiva); i servizi orchestrano più entità e repository.
* **Validazione (RF-18):** concentrata in `Validatore`, nel dominio; `cli` non contiene regole (AD-08).

### 4.3 Metriche di design

|Livello|Metriche|
|-|-|
|Package|Accoppiamento afferente (Ca) ed efferente (Ce), instabilità I = Ce/(Ce+Ca), astrazione A = Na/Nc, presenza di cicli|
|Classe|WMC, CBO, RFC, LCOM. DIT e NOC si raccolgono ma si interpretano con cautela|
|Metodo|Complessità ciclomatica (massimo 10), righe di codice|

Strumenti: JDepend o Structure101 per i package (Project Plan, §6); per le metriche di classe e di metodo uno strumento di metriche da scegliere in sprint 4 (Project Plan, §11).

**Valori calcolati dal modello di design (26/11/2026)**

I valori seguenti sono stime dal diagramma: contano i tipi usati in attributi, parametri, associazioni, generalizzazioni e dipendenze. Il codice avrà più dipendenze (corpi dei metodi), quindi vanno rifatti con gli strumenti in sprint 4. Nc è il numero di tipi del package (classi, interfacce, enumerazioni) e Na il numero di interfacce e classi astratte; Ca e Ce contano le classi esterne al package.

|Package|Nc|Na|A|Ca|Ce|I|
|-|-|-|-|-|-|-|
|`dominio`|32|2|0,06|10|3|0,23|
|`saldo`|4|1|0,25|3|0|0,00|
|`repository`|5|5|1,00|4|6|0,60|
|`notifica`|1|0|0,00|0|3|1,00|
|`servizi`|5|0|0,00|0|16|1,00|

* **Lettura:** `dominio` e `saldo` sono stabili (I vicino a 0): gli altri dipendono da loro e non viceversa, come richiede AD-01. `servizi` e `notifica` hanno I = 1 perché nessuno li usa: è atteso per i package di livello alto (nel codice saranno usati solo da `cli` e `app`). `repository` è completamente astratto (A = 1), com'è giusto per un package di soli contratti. `dominio` ha astrazione bassa perché contiene soprattutto entità concrete.
* **Cicli:** nessuno tra i package del modello.
* **`persistenza`, `cli`, `app`:** senza classi nel modello, quindi senza valori. Per la regola di AD-01, `app` deve avere Ca = 0 e I = 1: il codice lo conferma (tabella seguente).

**WMC (numero di operazioni, con ogni metodo di peso 1, costruttori inclusi)**

|Classe|WMC|
|-|-|
|`SchedaRiparazione`|32|
|`StatoSchedaState`|21|
|`Preventivo`|17|
|`SchedaService`|14|
|`Ricambio`, `PreventivoService`, `MagazzinoService`|10|
|`Validatore`|9|
|`InDiagnosiState`|8|
|`Dispositivo`|6|
|Tutte le altre|5 o meno|

Il WMC totale è 209 operazioni su 39 classi e interfacce. Il valore di `SchedaRiparazione` (32) è il più alto, ma 18 operazioni sono semplici deleghe allo stato corrente e 7 sono operazioni di supporto `package-private`; con peso 1 per metodo la stima è per eccesso. `StatoSchedaState` ha 21 operazioni perché dichiara le 18 operazioni di evento più `getStato`, `daStato` e `nonConsentita`. `SchedaService` (14) è il servizio più carico e va tenuto d'occhio (§4.4.5).

* **NOC:** `StatoSchedaState` ha 10 sottoclassi; `RuntimeException` ha 3 sottoclassi del progetto.
* **DIT:** massimo 1 tra le classi del progetto (le eccezioni sono più profonde solo per le classi del JDK).

**Confronto con il codice generato (28/11/2026)**

Dagli `import` del codice generato (`main` al commit `f6d71d3`; 2.776 righe, commenti e righe vuote compresi) ho ricavato le dipendenze tra classi e ricalcolato Ca e Ce con gli stessi criteri:

|Package|Ca modello|Ca codice|Ce modello|Ce codice|
|-|-|-|-|-|
|`dominio`|10|10|3|0|
|`saldo`|3|0|0|0|
|`repository`|4|4|6|6|
|`notifica`|0|0|3|3|
|`servizi`|0|0|16|15|

* **Cicli:** nessuno tra i package del codice generato.
* **Differenze:** il codice contiene un sottoinsieme delle dipendenze del modello, perché i corpi dei metodi sono ancora vuoti (190 metodi con `TODO implement here`). La dipendenza `dominio → saldo` comparirà quando le classi `RiparataState`, `AnnullataState` e `NonRiparabileState` scriveranno `consegna`; anche la differenza di una dipendenza in `servizi` è di questo tipo. A, Nc, Na e I dei package `repository`, `notifica` e `servizi` coincidono con il modello.
* Il package radice contiene solo `App` (nessuna dipendenza). Dal 13/12/2026 (issue #49) `App` è nel package `app` e il package radice è vuoto; le nuove dipendenze (`app` → `cli`, `servizi`; `cli` → `servizi`, `dominio`) rispettano il §3.3.1 e non creano cicli.

**Confronto con il codice al 20/12/2026**

Dagli `import` dei sorgenti di `src/main/java` (59 file, test esclusi; `main` al commit `b758156`, dopo la PR #60) ho ricalcolato Nc, Na, A, Ca, Ce e I con gli stessi criteri del confronto precedente. Per i cinque package del modello si riporta anche il valore dell'instabilità del modello (I modello).

|Package|Nc|Na|A|Ca|Ce|I codice|I modello|
|-|-|-|-|-|-|-|-|
|`app`|1|0|0,00|0|17|1,00|—|
|`cli`|3|0|0,00|1|7|0,88|—|
|`servizi`|5|0|0,00|4|20|0,83|1,00|
|`notifica`|1|0|0,00|1|6|0,86|1,00|
|`persistenza`|8|0|0,00|1|21|0,95|—|
|`repository`|5|5|1,00|10|6|0,38|0,60|
|`dominio`|32|2|0,06|18|4|0,18|0,23|
|`saldo`|4|1|0,25|5|0|0,00|0,00|

* **Cicli:** nessuno. Il grafo del codice ha 14 dipendenze: le 13 del package diagram (§2.7.1) più `app` → `repository`.
* **Dipendenza `dominio` → `saldo`:** ora c'è (Ce di `dominio` passa da 0 a 4), come previsto nel confronto del 28/11: le classi `RiparataState`, `AnnullataState` e `NonRiparabileState` scrivono `consegna` con le tre strategie.
* **Stabilità:** `saldo` (I = 0) e `dominio` (I = 0,18) restano i package più stabili, come richiede AD-01; `app` ha Ca = 0 e I = 1; `persistenza` è molto instabile (I = 0,95) perché dipende da `dominio` e `repository` (Ce = 21 classi) mentre lo usa solo `app`: è atteso per un package che nessun altro livello deve conoscere.
* **Differenze dal modello:** il codice ha più classi che dipendono da `dominio` e da `repository` (Ca 18 e 10, contro 10 e 4 del modello), perché compaiono `persistenza`, `cli` e `app`; `servizi` ha Ca = 4 (`App` e i tre menu) e, scritti i corpi dei servizi, Ce = 20 (era 15 il 28/11 e il 17/12): I passa da 1,00 a 0,83. Le nuove dipendenze sono `dominio` (eccezioni, entità, enumerazioni) e `repository`, e restano nel limite del §3.3.1.
* **Limite:** i valori contano le classi esterne che compaiono negli `import`; non vedono le dipendenze verso classi dello stesso package né quelle verso classi del JDK. Si rifanno con JDepend o Structure101 a fine sviluppo.

**Misure sul codice (20/12/2026)**

Con i corpi dei metodi scritti ho misurato righe di codice, complessità ciclomatica e WMC sui 59 file di `src/main/java` (commit `b758156`). Righe e complessità sono una **stima fatta con uno script** (righe senza commenti né righe vuote; complessità = 1 più il numero di `if`, `for`, `while`, `catch`, `case`, `\&\&`, `||` e `?:` per metodo): vanno confermate con uno strumento (per esempio il plugin di metriche dell'IDE).

|Package|File|Righe di codice|
|-|-|-|
|`dominio`|32|1.410|
|`persistenza`|8|1.310|
|`servizi`|5|423|
|`cli`|3|252|
|`app`|1|126|
|`notifica`|1|76|
|`repository`|5|39|
|`saldo`|4|39|
|Totale|59|3.675|

* **Complessità ciclomatica:** 406 metodi (costruttori e accessori compresi), media 1,84, massimo 23. Il §4.2 fissa il limite di 10 per metodo: **5 metodi lo superano**, `SqliteSchedaRepository.applicaDeltaMagazzino` (23), `DatabaseManager.eseguiInTransazione` (14), il costruttore di `DatabaseManager` (13), `InAttesaApprovazioneState.validaModifica` (12) e `StatoSchedaState.daStato` (11); altri 5 sono tra 8 e 10 (`SqliteSchedaRepository.salvaPreventivoERicambi`, `InAttesaApprovazioneState.modificaPreventivo`, `MenuTecnico.avvia`, `MenuMagazzino.avvia`, `Validatore.validaCoerenzaGiacenza`). Sono quasi tutti metodi di `persistenza` o di smistamento (`switch` sugli stati o sulle voci di menu): vanno semplificati o giustificati nella revisione di sprint 4.
* **WMC sul codice** (ogni metodo con peso 1, compresi costruttori, accessori e metodi privati, perciò più alto del modello): `SchedaRiparazione` 46 (modello 32), `Preventivo` 29 (17), `StatoSchedaState` 24 (21), `Ricambio` 19 (10), `SchedaService` 18 (14), `PreventivoService` 12 (10), `MagazzinoService` 12 (10), `Validatore` 10 (9), `ClienteService` 5, `Dispositivo` 14, `SqliteSchedaRepository` 31. Nessun servizio ha crescite anomale: gli scarti dal modello sono accessori e metodi di supporto aggiunti nel codice.
* **Dipendenze di libreria:** `java.sql` e il driver SQLite compaiono solo in `persistenza`, Log4j solo in `servizi`, `app` e `notifica`.

> \*\*DA COMPLETARE\*\* · \*Si aspetta:\* CBO, RFC e LCOM; conferma con uno strumento di righe e complessità ciclomatica (oggi stimate con uno script) e di Ca, Ce e I (JDepend o Structure101); decisione sui cinque metodi con complessità sopra 10 (semplificarli o giustificarli); decisione su dove riportare i valori: in questo documento (design) o nel Documento 5 (il Project Plan assegna le metriche al WP6) · \*Da:\* Responsabile sviluppo e test · \*Quando:\* sprint 4

### 4.4 Design pattern

Ogni pattern è descritto con contesto, problema e soluzione, poi l'applicazione a Tech Repair.

#### 4.4.1 State

* **Contesto:** la scheda attraversa dieci stati; la Specifica ha 23 righe di transizione, che nel diagramma sono 29 transizioni (§2.3). Le operazioni ammesse dipendono dallo stato.
* **Problema:** evitare `if`/`switch` sullo stato ripetuti in ogni operazione e impedire le operazioni illegali (modificare il preventivo in IN\_RIPARAZIONE, consegnare in IN\_DIAGNOSI).
* **Soluzione:** ogni stato è un oggetto che decide quali operazioni sono ammesse e quale stato segue; la scheda delega allo stato corrente. Le operazioni non consentite sollevano un'eccezione.
* **Applicazione:** `StatoSchedaState` è una classe astratta (nome distinto dall'enumerazione `StatoScheda` per evitare collisioni nella generazione). Dichiara le 18 operazioni di evento e il comportamento predefinito di ciascuna è sollevare `OperazioneNonConsentitaException` tramite `nonConsentita(scheda, operazione)`; le dieci classi concrete ridefiniscono solo le operazioni ammesse. `SchedaRiparazione` espone le stesse 18 operazioni e delega allo stato corrente; `cambiaStato` aggiorna sia l'oggetto stato sia l'enumerazione `statoCorrente` (il valore persistito) e aggiunge un `CambioStato` con data e ora. `StatoSchedaState.daStato(StatoScheda)` ricostruisce l'oggetto stato dal valore salvato. Guardie ed effetti sulle scorte seguono la tabella della Specifica (§5) e il diagramma del §2.3. Nel codice generato `StatoSchedaState` e le dieci classi concrete sono `package-private`, mentre entità, servizi e interfacce sono pubblici.
* **Requisiti:** RV-04, RF-08, RF-13, RF-15, RF-16.
* **Punto di attenzione:** la reciproca conoscenza tra scheda e stati impone che stiano nello stesso package (§3.3.3).
Operazioni ammesse da ciascuno stato (coincidono con gli eventi del diagramma, controllo automatico sul modello):

|Stato|Classe|Operazioni ridefinite|
|-|-|-|
|ACCETTATA|`AccettataState`|`avviaDiagnosi`, `impostaCostoManodopera`, `aggiungiRicambio`, `rinuncia`|
|IN\_DIAGNOSI|`InDiagnosiState`|`registraDiagnosi`, `impostaCostoManodopera`, `aggiungiRicambio`, `rimuoviRicambio`, `richiediVerificaMagazzino`, `inviaPreventivo`, `rinuncia`|
|IN\_VERIFICA\_MAGAZZINO|`InVerificaMagazzinoState`|`confermaRicambiOrdinabili`, `segnalaFuoriProduzione`, `rinuncia`|
|IN\_ATTESA\_APPROVAZIONE|`InAttesaApprovazioneState`|`modificaPreventivo`, `approvaPreventivo`, `rifiutaPreventivo`|
|IN\_ATTESA\_RICAMBI|`InAttesaRicambiState`|`registraOrdine`, `registraRicezioneOrdine`|
|IN\_RIPARAZIONE|`InRiparazioneState`|`aggiornaSeriale`, `chiudiRiparazione`|
|RIPARATA|`RiparataState`|`consegna` (strategia `SaldoRiparazioneCompletataStrategy`)|
|ANNULLATA|`AnnullataState`|`consegna` (strategia `SaldoSchedaAnnullataStrategy`)|
|NON\_RIPARABILE|`NonRiparabileState`|`consegna` (strategia `RimborsoNonRiparabileStrategy`)|
|CHIUSA|`ChiusaState`|Nessuna|

#### 4.4.2 Strategy

* **Contesto:** alla consegna il saldo si calcola in modo diverso secondo l'esito.
* **Problema:** isolare l'algoritmo monetario (RQ-01), renderlo testabile da solo ed evitare una catena di `if` nel servizio di consegna.
* **Soluzione:** una famiglia di algoritmi dietro la stessa interfaccia, scelta da chi la usa.
* **Applicazione:** interfaccia `CalcoloSaldoStrategy` nel package `saldo`, con la costante `COSTO\_DIAGNOSI` (10,00 €) e una sola operazione `calcolaSaldo(totalePreventivo)`, e tre strategie concrete. A scegliere la strategia sono le tre classi di stato che ammettono la consegna, nella loro operazione `consegna`:

|Strategia|Esito|Scelta da|Saldo|
|-|-|-|-|
|`SaldoRiparazioneCompletataStrategy`|Riparata|`RiparataState`|max(0 €, totale − 10 €)|
|`SaldoSchedaAnnullataStrategy`|Annullata|`AnnullataState`|0 €|
|`RimborsoNonRiparabileStrategy`|Non riparabile|`NonRiparabileState`|−10 € (rimborso)|

* **Requisiti:** RF-14, RQ-01.
* **Casi limite per i test:** totale 25 € dà saldo 15 €; totale 10 € dà 0 €; totale 7 € dà 0 €; annullata dà 0 €; non riparabile dà −10 €.
* **Punto di attenzione:** la strategia riceve l'importo e non l'entità, per non creare cicli: `saldo` ha Ce = 0 (§4.3).

#### 4.4.3 Observer

* **Contesto:** tre eventi producono una notifica simulata al cliente: invio del preventivo (anche in caso di modifica), impossibilità di riparare per ricambio fuori produzione, riparazione completata.
* **Problema:** la scheda non deve sapere come né dove notificare (log, console, in futuro email o SMS) e deve poter aggiungere canali senza modifiche (scenario CC3).
* **Soluzione:** la scheda (soggetto) avvisa gli osservatori registrati a ogni evento; ciascun osservatore decide cosa farne.
* **Applicazione:** interfaccia `SchedaObserver` con l'operazione `aggiorna(scheda, evento)` e enumerazione `EventoScheda` (PREVENTIVO\_INVIATO, RICAMBIO\_FUORI\_PRODUZIONE, RIPARAZIONE\_COMPLETATA). `SchedaRiparazione` tiene gli osservatori registrati (`aggiungiOsservatore`, `rimuoviOsservatore`) e li avvisa con `notificaOsservatori`, nelle azioni di ingresso degli stati IN\_ATTESA\_APPROVAZIONE, NON\_RIPARABILE e RIPARATA (§2.3). L'implementazione `NotificaClienteObserver`, nel package `notifica`, compone il messaggio e lo scrive con un logger Log4j dedicato con ConsoleAppender e FileAppender: così la notifica compare in console e resta tracciata su file (DA-02 chiusa, AD-05). `SchedaService` riceve un osservatore nel costruttore e lo aggancia a ogni scheda che crea o rilegge dal database (in `apriScheda`, in `cercaPerId`, nelle tre ricerche e in `salva`): gli osservatori non sono salvati e, dopo un riavvio, le schede rilette li ricevono di nuovo (test `osservatoreRiagganciatoDopoIlRiavvioDelServizio`).
* **Requisiti:** RF-06, RF-12, RF-16, RI-03, RV-02.
* **Punto di attenzione:** `SchedaService` accetta un solo osservatore; per più canali serve un osservatore composito (§2.2, punto 5).

#### 4.4.4 Collocazione dei pattern nel modello e nel codice

|Pattern|Package|Diagramma|
|-|-|-|
|State|`dominio`|`classDiagramDesignState`|
|Strategy|`saldo` (scelta in `dominio`)|`classDiagramDesignStrategyObserver`|
|Observer|Interfaccia in `dominio`, implementazione in `notifica`|`classDiagramDesignStrategyObserver`|

!\[Pattern State](Immagini/classDiagramDesignState.svg)

!\[Pattern Strategy e Observer](Immagini/classDiagramDesignStrategyObserver.svg)

Verificato sul codice generato (28/11/2026): le classi dei tre pattern stanno nei package indicati nella tabella. Dal 15/12/2026 (issue #52, PR #57) i corpi dei metodi dei tre pattern sono scritti e hanno test dedicati: `StatoSchedaStateTest` e `SchedaRiparazioneTest` (State), `CalcoloSaldoStrategyTest` (Strategy), `NotificaClienteObserverTest` (Observer).

#### 4.4.5 Antipattern da evitare

* **God class:** un servizio o la scheda che accentra tutte le responsabilità. Rimedio: invarianti nelle entità, orchestrazione in quattro servizi divisi per gruppo di casi d'uso (§4.2). Il candidato è `SchedaService` (14 operazioni, §4.3).
* **Swiss Army Knife:** interfacce troppo ampie. Rimedio: un repository per ciascun aggregato persistito (cinque) e interfacce piccole.
* **Golden Hammer:** usare i pattern dove il problema non c'è. Per questo i pattern sono tre, ciascuno con un problema preciso.
* **Problema dei ravioli:** oggetti che si inviano messaggi senza regole. Rimedio: livelli e dipendenze del §3.3.

### 4.5 Descrizione dei componenti (IEEE 1016)

Lo standard descrive ogni componente con dieci attributi (identificazione, tipo, scopo, funzione, subordinati, dipendenze, interfaccia, risorse, elaborazione, dati), raggruppati in quattro viste. In Tech Repair il componente è il package (in alternativa si potrebbe usare un modulo Maven); le classi sono sottocomponenti quando i dettagli sono noti.

#### 4.5.1 Vista di decomposizione

I subordinati dei package del modello sono quelli del class diagram di design; `app` e `cli` hanno nel modello solo il package (§2.7), `persistenza` non ha classi nel modello: le loro classi sono scritte a mano.

|Package|Tipo|Scopo|Funzione|Subordinati|
|-|-|-|-|-|
|`app`|Package di avvio|Avviare l'applicazione|Crea le implementazioni di `persistenza` e `notifica`, i servizi, e avvia la console|Classe `App` (package `app`): `creaApplicazione` crea `DatabaseManager`, i cinque repository SQLite, `NotificaClienteObserver`, i quattro servizi e il menu principale e li restituisce in un `ContestoApplicazione` chiudibile; `main` stampa per ora solo il log di avvio e non avvia ancora il menu|
|`cli`|Package|Interazione con gli operatori (RI-01)|Menu di scelta ruolo, menu del Tecnico e del Responsabile Magazzino, lettura dell'input, stampa dei risultati e degli errori|`MenuPrincipale` (pubblica), `MenuTecnico` e `MenuMagazzino` (visibili solo nel package `cli`); classi nel codice, non nel modello|
|`servizi`|Package|Casi d'uso|Orchestra entità e repository: anagrafica e accettazione, ciclo di vita e consegna, preventivo, catalogo, verifica e ordini|`ClienteService`, `SchedaService`, `PreventivoService`, `MagazzinoService`, `ElementoNonTrovatoException`|
|`dominio`|Package|Modello del dominio|Entità, enumerazioni, regole di integrità, State, interfaccia Observer, validazione|Cliente, Dispositivo, SchedaRiparazione, CambioStato, Preventivo, VoceRicambio, Ricambio, OrdineAcquisto, Pagamento, otto enumerazioni, `StatoSchedaState` e dieci stati, `SchedaObserver`, `Validatore`, `DatiNonValidiException`, `OperazioneNonConsentitaException`|
|`saldo`|Package|Calcolo del saldo|Strategy per gli esiti|`CalcoloSaldoStrategy` e le tre strategie concrete|
|`notifica`|Package|Notifiche simulate (RI-03)|Implementa l'osservatore e scrive con Log4j|`NotificaClienteObserver`|
|`repository`|Package|Contratto di accesso ai dati|Interfacce dei repository|Un'interfaccia per ciascuno dei cinque aggregati persistiti|
|`persistenza`|Package|Persistenza (RI-02, RD-01 – RD-03)|Implementa i repository con JDBC sul database SQLite, gestisce connessione, schema e transazioni|`DatabaseManager` (connessione, schema, transazioni), `JdbcHelper` (package-private), `PersistenzaException`, `SqliteClienteRepository`, `SqliteDispositivoRepository`, `SqliteSchedaRepository`, `SqliteRicambioRepository`, `SqliteOrdineRepository`|

#### 4.5.2 Vista delle dipendenze

Le dipendenze tra package sono nella tabella del §3.3.1. Risorse esterne:

|Package|Risorse|
|-|-|
|`cli`|JDK (`System.in`, `System.out`)|
|`notifica`|Log4j (`log4j-api`)|
|`dominio`, `saldo`, `servizi`, `repository`|Solo JDK (`java.math.BigDecimal`, `java.time`), nel modello e nel codice generato|
|`persistenza`|SQLite tramite `org.xerial:sqlite-jdbc` 3.54.1.0|
|Configurazione|Log4j (`log4j-core` 2.26.1) con `log4j2.xml` in `src/main/resources`: logger `it.unibg.techrepair.notifica` su Console (formato `\[NOTIFICA] messaggio`) e file `logs/techrepair.log`; root logger solo su file (percorso relativo, cartella esclusa da `.gitignore`)|
|Database|File SQLite `data/techrepair.db` (percorso relativo; `:memory:` nei test); creato e inizializzato da `DatabaseManager` all'avvio|
|Test|JUnit Jupiter 5.11.0 (BOM; `api`, `engine`, `params`); `log4j2-test.xml` solo con Console|
|Build|Maven, Java 17 (`maven.compiler.release`), plugin a versione fissata|

Nota sul logging: il root logger scrive solo su file, quindi i log tecnici non sporcano i menu della `cli`; in console compaiono solo le notifiche al cliente (AD-05, DA-06 chiusa).

#### 4.5.3 Vista di interfaccia

Operazioni pubbliche dal class diagram di design. `?` indica un risultato che può mancare (molteplicità 0..1), `\[]` una lista.

**Repository** (package `repository`)

|Interfaccia|Operazioni|
|-|-|
|`ClienteRepository`|`salva(cliente)`, `trovaPerCodiceFiscale(codiceFiscale): Cliente?`|
|`DispositivoRepository`|`salva(dispositivo)`, `trovaPerSeriale(seriale): Dispositivo?`, `esisteSeriale(seriale): Boolean`|
|`SchedaRepository`|`salva(scheda)`, `trovaPerId(idScheda): SchedaRiparazione?`, `trovaPerStato(stato): SchedaRiparazione\[]`, `trovaPerCodiceFiscale(codiceFiscale): SchedaRiparazione\[]`, `trovaPerSeriale(seriale): SchedaRiparazione\[]`|
|`RicambioRepository`|`salva(ricambio)`, `trovaPerCodice(codiceRicambio): Ricambio?`, `trovaTutti(): Ricambio\[]`|
|`OrdineRepository`|`salva(ordine)`, `trovaPerId(idOrdine): OrdineAcquisto?`, `trovaPerScheda(idScheda): OrdineAcquisto?`|

`SchedaRepository.salva` salva in un'unica transazione l'intera scheda con stati, preventivo, voci, pagamenti, ordine e giacenza dei ricambi coinvolti.

**Servizi** (package `servizi`)

|Servizio (dipendenze nel costruttore)|Operazioni pubbliche|
|-|-|
|`ClienteService` (`ClienteRepository`, `DispositivoRepository`)|`cercaPerCodiceFiscale(codiceFiscale): Cliente?`, `registraCliente(nome, cognome, codiceFiscale, telefono, email): Cliente`, `registraDispositivo(cliente, seriale, marca, modello): Dispositivo`|
|`SchedaService` (`SchedaRepository`, `DispositivoRepository`, `SchedaObserver`)|`apriScheda(dispositivo, guastoDichiarato): SchedaRiparazione`, `generaRicevutaIngresso(idScheda): String`, `avviaDiagnosi(idScheda)`, `registraDiagnosi(idScheda, diagnosi)`, `registraRinuncia(idScheda)`, `aggiornaSeriale(idScheda, nuovoSeriale)`, `chiudiRiparazione(idScheda)`, `consegnaDispositivo(idScheda): Pagamento`, `cercaPerId(idScheda)`, `cercaPerCodiceFiscale(codiceFiscale): \[]`, `cercaPerSeriale(seriale): \[]`, `cercaPerStato(stato): \[]`|
|`PreventivoService` (`SchedaService`, `RicambioRepository`)|`impostaCostoManodopera(idScheda, costo)`, `aggiungiRicambio(idScheda, codiceRicambio)`, `rimuoviRicambio(idScheda, codiceRicambio)`, `richiediVerificaMagazzino(idScheda)`, `inviaPreventivo(idScheda)`, `modificaPreventivo(idScheda, codiciDaAggiungere\[], codiciDaRimuovere\[], costoManodopera)`, `approvaPreventivo(idScheda)`, `rifiutaPreventivo(idScheda)`|
|`MagazzinoService` (`RicambioRepository`, `OrdineRepository`, `SchedaService`)|`inserisciRicambio(codiceRicambio, nome, qualita, prezzoUnitario, giacenza, reperibilita): Ricambio`, `rifornisciRicambio(codiceRicambio, quantita)`, `consultaInventario(): Ricambio\[]`, `schedeInVerifica(): \[]`, `confermaRicambiOrdinabili(idScheda)`, `segnalaFuoriProduzione(idScheda, codiceRicambio)`, `schedeInAttesaRicambi(): \[]`, `emettiOrdine(idScheda): OrdineAcquisto`, `registraRicezioneOrdine(idOrdine)`|

`MagazzinoService.registraRicezioneOrdine` aggiorna ordine e scheda e salva la scheda in un'unica transazione.

**Dominio e pattern**

* `SchedaRiparazione`: le 18 operazioni di evento elencate nel §4.4.1, più `isAttiva()`, `aggiungiOsservatore(osservatore)`, `rimuoviOsservatore(osservatore)`. Il costruttore crea la scheda in ACCETTATA, la collega al dispositivo e registra il pagamento DIAGNOSI\_INIZIALE di 10,00 €.
* `StatoSchedaState`: le 18 operazioni di evento con parametro `scheda`, `getStato()` e `daStato(stato)`.
* `CalcoloSaldoStrategy`: `calcolaSaldo(totalePreventivo): BigDecimal`. `SchedaObserver`: `aggiorna(scheda, evento)`.

**Eccezioni** (tutte non controllate)

|Eccezione|Quando è sollevata|
|-|-|
|`DatiNonValidiException`|Da ogni metodo di `Validatore`; da `Preventivo.invia` se non ci sono ricambi e il costo di manodopera è ≤ 0|
|`OperazioneNonConsentitaException`|Dal comportamento predefinito di `StatoSchedaState` (operazione non ammessa dallo stato); da `Dispositivo.aggiungiScheda` (scheda attiva già presente); da `Preventivo` (modifica di un preventivo APPROVATO o RIFIUTATO); da `Ricambio.impegna` (giacenza non positiva)|
|`ElementoNonTrovatoException`|Dai servizi, per identificativo o criterio inesistente|

**Vincoli documentati nel modello**

* `Ricambio.impegna`: richiede giacenza > 0; giacenza − 1; a 0 la reperibilità diventa DA\_VERIFICARE. `Ricambio.rilascia`: giacenza + 1; la reperibilità torna DISPONIBILE.
* `Preventivo.aggiungiVoce`: la voce è IMPEGNATO se la giacenza è positiva (e impegna il ricambio), altrimenti DA\_ORDINARE; rifiuta i duplicati. `rimuoviVoce` rilascia (+1) solo le voci IMPEGNATO.
* `Preventivo.isInviabile`: ogni voce è IMPEGNATO o riferita a un ricambio ORDINABILE e, senza voci, il costo di manodopera è > 0,00. `invia`: BOZZA → INVIATO.
* `Preventivo.calcolaTotale`: costo di manodopera più somma dei prezzi delle voci, calcolato a ogni chiamata (nessun setter).
* `Preventivo.assegnaRicambiOrdinati`: porta le voci DA\_ORDINARE a IMPEGNATO senza toccare la giacenza.
* `Dispositivo.aggiungiScheda`: eccezione solo se la scheda aggiunta è attiva e il dispositivo ne ha già una; le schede CHIUSE caricate dal database si aggiungono sempre.

**Precondizioni e postcondizioni delle operazioni dei servizi** (ricavate dai quattro sequence diagram del §2.4 e dal Documento 3)

|Servizio / Operazione|Precondizioni|Postcondizioni / Eccezioni|
|-|-|-|
|`ClienteService.registraCliente`|Campi obbligatori valorizzati, CF di 16 caratteri alfanumerici non duplicato, telefono ed email validi (RF-18)|`Cliente` creato e persistito in `ClienteRepository`; altrimenti `DatiNonValidiException`|
|`ClienteService.registraDispositivo`|`cliente` non nullo; `seriale`, `marca`, `modello` valorizzati; `esisteSeriale(seriale) == false`|`Dispositivo` creato, collegato al cliente e persistito in `DispositivoRepository`; altrimenti `DatiNonValidiException`|
|`SchedaService.apriScheda`|`dispositivo` registrato con `haSchedaAttiva() == false`; `guastoDichiarato` non vuoto|Scheda creata in ACCETTATA con pagamento `DIAGNOSI\_INIZIALE` di `10,00 €`, osservatore agganciato e salvataggio via `SchedaRepository`; altrimenti `DatiNonValidiException` o `OperazioneNonConsentitaException`|
|`SchedaService.generaRicevutaIngresso`|Esiste la scheda `idScheda`|Restituisce la stringa ricevuta con ID scheda, dati cliente e dispositivo; altrimenti `ElementoNonTrovatoException`|
|`SchedaService.avviaDiagnosi` / `registraDiagnosi`|Esiste la scheda in stato ammesso (`ACCETTATA` per `avviaDiagnosi`; `IN\_DIAGNOSI` con `diagnosi` non vuota per `registraDiagnosi`)|Scheda portata/mantenuta in `IN\_DIAGNOSI`, diagnosi impostata e salvata; altrimenti `ElementoNonTrovatoException`, `DatiNonValidiException` o `OperazioneNonConsentitaException`|
|`SchedaService.registraRinuncia`|Esiste la scheda in `ACCETTATA`, `IN\_DIAGNOSI` o `IN\_VERIFICA\_MAGAZZINO`|Scheda in `ANNULLATA`, ricambi `IMPEGNATO` rilasciati (`+1`), salvata; altrimenti `ElementoNonTrovatoException` o `OperazioneNonConsentitaException`|
|`SchedaService.aggiornaSeriale`|Scheda in `IN\_RIPARAZIONE`; `nuovoSeriale` valido e non presente in `DispositivoRepository`|Seriale del dispositivo aggiornato e salvato in `DispositivoRepository`; altrimenti `DatiNonValidiException`, `ElementoNonTrovatoException` o `OperazioneNonConsentitaException`|
|`SchedaService.chiudiRiparazione`|Scheda in `IN\_RIPARAZIONE`|Scheda portata a `RIPARATA`, notifica `RIPARAZIONE\_COMPLETATA` inviata tramite `SchedaObserver`, salvata; altrimenti `ElementoNonTrovatoException` o `OperazioneNonConsentitaException`|
|`SchedaService.consegnaDispositivo`|Scheda in `RIPARATA`, `ANNULLATA` o `NON\_RIPARABILE`|Calcola e registra il `Pagamento` (`SALDO\_FINALE` o `RIMBORSO` via Strategy), porta la scheda a `CHIUSA` (`dataChiusura = oggi`), salva e restituisce il pagamento; negli altri stati (inclusa `CHIUSA`) solleva `OperazioneNonConsentitaException`|
|`PreventivoService.impostaCostoManodopera`|Scheda in `ACCETTATA` o `IN\_DIAGNOSI`; `costo >= 0,00` (al più 2 decimali)|Crea il `Preventivo` in `BOZZA` se assente, imposta `costoManodopera` e salva la scheda; altrimenti `DatiNonValidiException` o `OperazioneNonConsentitaException`|
|`PreventivoService.aggiungiRicambio` / `rimuoviRicambio`|Scheda e ricambio esistenti; stato ammesso (`ACCETTATA`/`IN\_DIAGNOSI` per aggiunta, `IN\_DIAGNOSI` per rimozione); ricambio non duplicato nel preventivo|In aggiunta: se `FUORI\_PRODUZIONE` → `NON\_RIPARABILE`, rilascio impegnati e notifica `RICAMBIO\_FUORI\_PRODUZIONE`; altrimenti crea voce `IMPEGNATO` (`−1`) o `DA\_ORDINARE`. In rimozione: rimuove la voce e rilascia (`+1`) solo se `IMPEGNATO`. Salva la scheda|
|`PreventivoService.richiediVerificaMagazzino`|Scheda in `IN\_DIAGNOSI` con almeno una voce `DA\_ORDINARE`|Scheda in `IN\_VERIFICA\_MAGAZZINO` e salvata; altrimenti `OperazioneNonConsentitaException`|
|`PreventivoService.inviaPreventivo`|Scheda in `IN\_DIAGNOSI` e `preventivo.isInviabile() == true`|Scheda in `IN\_ATTESA\_APPROVAZIONE`, `preventivo.invia(oggi)`, notifica `PREVENTIVO\_INVIATO`, salvata; se non inviabile solleva `OperazioneNonConsentitaException` (o `DatiNonValidiException`)|
|`PreventivoService.modificaPreventivo`|Scheda in `IN\_ATTESA\_APPROVAZIONE`; codici ricambio esistenti e `costoManodopera` valido|Rimuove e rilascia le voci `IMPEGNATO` tolte, aggiorna manodopera, riporta in `BOZZA` e applica le aggiunte: tutti disponibili → reinvio + notifica `PREVENTIVO\_INVIATO`; almeno uno con `giacenza = 0` → `IN\_VERIFICA\_MAGAZZINO`; almeno uno `FUORI\_PRODUZIONE` → `NON\_RIPARABILE`, rilascio impegnati e notifica `RICAMBIO\_FUORI\_PRODUZIONE`. Salva la scheda|
|`PreventivoService.approvaPreventivo` / `rifiutaPreventivo`|Scheda in `IN\_ATTESA\_APPROVAZIONE`|Approvazione: blocca il preventivo (`approva(oggi)`), passa a `IN\_ATTESA\_RICAMBI` se esistono voci `DA\_ORDINARE` altrimenti `IN\_RIPARAZIONE`. Rifiuto: `rifiuta(oggi)`, passa a `ANNULLATA` e rilascia i ricambi `IMPEGNATO`. Salva la scheda|
|`MagazzinoService.confermaRicambiOrdinabili` / `segnalaFuoriProduzione`|Scheda in `IN\_VERIFICA\_MAGAZZINO` (e `codiceRicambio` esistente per la segnalazione)|Conferma: marca `ORDINABILE` i ricambi `DA\_ORDINARE` e riporta la scheda in `IN\_DIAGNOSI`. Segnalazione: marca il ricambio `FUORI\_PRODUZIONE`, porta a `NON\_RIPARABILE`, rilascia impegnati e notifica `RICAMBIO\_FUORI\_PRODUZIONE`. Salva la scheda|
|`MagazzinoService.emettiOrdine` / `registraRicezioneOrdine`|`emettiOrdine`: scheda in `IN\_ATTESA\_RICAMBI`, con preventivo e voci `DA\_ORDINARE`, senza un ordine già emesso. `registraRicezioneOrdine`: `idOrdine` non nullo, ordine esistente e `IN\_CORSO`|Emissione: crea `OrdineAcquisto` `IN\_CORSO`, lo associa alla scheda e salva in transazione unica. Ricezione: registra data ricezione, assegna le voci `DA\_ORDINARE` → `IMPEGNATO` senza toccare la giacenza libera, porta la scheda a `IN\_RIPARAZIONE` e salva|
|`MagazzinoService.inserisciRicambio` / `rifornisciRicambio`|Input validi, codice non duplicato (inserimento) o esistente (rifornimento), `quantita > 0` e coerenza giacenza/reperibilità (RF-18, RF-19)|Persiste il ricambio (il codice è ripulito dagli spazi) o incrementa la giacenza riportando la reperibilità a `DISPONIBILE` in `RicambioRepository`; altrimenti `DatiNonValidiException` (dati non validi o codice duplicato) o `ElementoNonTrovatoException` (codice inesistente)|

Le tabelle sopra descrivono le operazioni come sono state implementate nella PR #60. Gli errori sono sempre dello stesso tipo: `DatiNonValidiException` per dati nulli o non validi, `ElementoNonTrovatoException` per scheda, ordine o ricambio inesistente, `OperazioneNonConsentitaException` per un'operazione che lo stato non ammette (per esempio `emettiOrdine` con un ordine già emesso, `registraRicezioneOrdine` su un ordine già ricevuto, `aggiornaSeriale` fuori da `IN\_RIPARAZIONE`).

#### 4.5.4 Vista di dettaglio

**Persistenza** (issue #51, PR #58). Il package `persistenza` realizza i cinque repository con JDBC su SQLite (driver `sqlite-jdbc`, §4.5.2). La classe `DatabaseManager` apre la connessione, abilita le chiavi esterne (`PRAGMA foreign\_keys = ON`), crea lo schema se manca ed esegue le transazioni; `JdbcHelper` raccoglie conversioni in centesimi, lettura delle righe e salvataggi condivisi tra i repository.

* **File del database:** `data/techrepair.db`, percorso relativo (costante `DatabaseManager.DEFAULT\_DB\_PATH`); la cartella viene creata se manca. Sono accettati solo percorsi relativi o `:memory:` (usato dai test): un percorso vuoto, assoluto o che esce dalla cartella di lavoro (`..`) è rifiutato con `IllegalArgumentException` (RQ-06). `.gitignore` esclude `data/` e `\*.db`.
* **Importi:** interi in centesimi (`INTEGER`) e riconversione a `BigDecimal` con due decimali (RQ-01, AD-07).
* **Transazioni:** ogni salvataggio di una scheda è una sola transazione JDBC. Se un'istruzione fallisce si fa rollback e gli identificativi assegnati dal database non vengono scritti sugli oggetti di dominio: le azioni «dopo il commit» (assegnazione degli `id`) partono solo a commit riuscito e restano valide nelle transazioni annidate.
* **Errori:** un errore SQL diventa una `PersistenzaException` (non controllata, come le altre eccezioni del progetto, AD-08).

**Schema dei dati** (dieci tabelle; `PK` chiave primaria, `FK` chiave esterna)

|Tabella|Chiave|Contenuto e vincoli|
|-|-|-|
|`cliente`|`id\_cliente` (PK, autoincremento)|Nome, cognome, telefono, email; `codice\_fiscale` univoco senza distinzione di maiuscole|
|`dispositivo`|`id\_dispositivo` (PK, autoincremento)|Marca, modello; `seriale` univoco; FK `id\_cliente`|
|`ricambio`|`codice\_ricambio` (PK, testo)|Nome, qualità, `prezzo\_centesimi`, giacenza, reperibilità|
|`scheda\_riparazione`|`id\_scheda` (PK, autoincremento)|FK `id\_dispositivo`; date di ingresso e chiusura, guasto dichiarato, diagnosi, `stato\_corrente`|
|`cambio\_stato`|`id\_cambio` (PK)|FK `id\_scheda` (a cascata); stato e data del cambio: lo storico|
|`pagamento`|`id\_pagamento` (PK)|FK `id\_scheda` (a cascata); `importo\_centesimi`, tipo, data|
|`preventivo`|`id\_preventivo` (PK)|`id\_scheda` univoco (a cascata, uno per scheda); stato, date di invio e decisione, `costo\_manodopera\_centesimi`|
|`voce\_ricambio`|(`id\_preventivo`, `codice\_ricambio`)|FK a `preventivo` (a cascata) e a `ricambio`; stato della voce|
|`ordine\_acquisto`|`id\_ordine` (PK)|`id\_scheda` univoco (a cascata, uno per scheda); date di ordine e ricezione, stato|
|`ordine\_ricambio`|(`id\_ordine`, `codice\_ricambio`)|FK a `ordine\_acquisto` (a cascata) e a `ricambio`|

Le date sono salvate come testo. Il `Preventivo` ha un'associazione uno a uno con la scheda, per questo sta in una tabella a parte con `id\_scheda` univoco; gli stati della scheda sono ricostruiti dall'enumerazione `stato\_corrente` (§2.2, punto 2) e lo storico dalla tabella `cambio\_stato`.

**Cosa verificano i test** (`SqlitePersistenzaTest`, 14 test): rifiuto dei percorsi non validi, creazione della cartella e dello schema; salvataggio e rilettura di cliente, dispositivo, ricambio, scheda, preventivo, voci e ordine; vincoli di unicità del codice fiscale (senza distinzione di maiuscole) e del seriale; importi esatti in centesimi; rollback atomico su errore SQL con identificativi lasciati vuoti; rilascio della giacenza una sola volta per le schede annullate e chiuse; aggiornamento del seriale.

**Servizi** (issue #53, PR #60)

I quattro servizi hanno 49 metodi e 423 righe di codice. Ogni operazione segue lo stesso schema: carica la scheda con `SchedaService.cercaPerId` (che solleva `DatiNonValidiException` se l'identificativo è nullo ed `ElementoNonTrovatoException` se la scheda non c'è), delega l'evento al dominio (lo stato corrente decide se è ammesso e calcola l'effetto, §2.3), salva con `SchedaService.salva` (visibilità di package: aggancia l'osservatore e chiama `SchedaRepository.salva`, cioè una sola transazione, §4.5.4) e scrive un messaggio di log con Log4j. I servizi non contengono regole di stato: le regole stanno in `dominio`, la persistenza in `persistenza`.

**Cosa verificano i test dei servizi** (63 test in `ClienteServiceTest` 9, `SchedaServiceTest` 17, `PreventivoServiceTest` 23 e `MagazzinoServiceTest` 14): la classe di supporto `AmbienteServizi` monta i servizi come fa `App`, con un database SQLite in memoria, i cinque repository veri e un osservatore che registra le notifiche, quindi sono test di integrazione tra `servizi`, `dominio`, `repository` e `persistenza`. Coprono le precondizioni e le eccezioni delle tabelle del §4.5.3 e due flussi completi: `flussoCompletoRiparazioneNotificheESaldo` (dall'accettazione alla consegna, con notifiche e saldo) e `flussoCompletoOrdineRicezioneRiparazioneEConsegna` (con ricambio da ordinare); tra gli altri, `modificaPreventivoNonValidaNonAlteraNullaSuDatabase` verifica che un input non valido non lasci modifiche parziali.

### 4.6 Classi generate da StarUML

Il Project Plan chiede che il Documento 4 riporti l'elenco delle classi generate, con package e modifiche manuali successive.

**Generazione e commit** (issue #32, branch `32-generazione-del-codice-da-staruml-e-setup-maven-con-database-embedded`)

|Passo|Commit|Data|Contenuto|
|-|-|-|-|
|Generazione dal modello|`632da6a`|25/11/2026|47 file Java generati da StarUML (2.856 righe)|
|Sistemazione e SQLite|`283181a`|25/11/2026|Correzioni perché il codice compili, dipendenza `sqlite-jdbc`, `.gitignore`, `DatabaseSetupTest`|
|Fusione in `main`|`f6d71d3`|27/11/2026|Merge della pull request #43|

Il codice sta in `Codice/techrepair` (progetto Maven, Java 17).

|Package Java|Tipi|Origine (diagramma)|
|-|-|-|
|`it.unibg.techrepair.dominio`|32|`classDiagramDesignEntita`, `classDiagramDesignEnumValidatoreEccezioni`, `classDiagramDesignState`|
|`it.unibg.techrepair.saldo`|4|`classDiagramDesignStrategyObserver`|
|`it.unibg.techrepair.notifica`|1|`classDiagramDesignStrategyObserver`|
|`it.unibg.techrepair.repository`|5|`classDiagramDesignServizi`|
|`it.unibg.techrepair.servizi`|5|`classDiagramDesignServizi`|
|`it.unibg.techrepair.persistenza`|8|Scritte a mano (database SQLite), non nel modello|
|`it.unibg.techrepair.app`|1|Scritta a mano (`App`); package vuoto nel modello|
|`it.unibg.techrepair.cli`|3|Scritte a mano (`MenuPrincipale`, `MenuTecnico`, `MenuMagazzino`); package vuoto nel modello|

I 47 tipi generati coincidono con quelli del modello (controllo automatico: nessun tipo in più né in meno). Le righe `app`, `cli` e `persistenza` della tabella non fanno parte dei 47 tipi generati; al 17/12/2026 i file Java di `src/main/java` sono 59 (47 generati, 1 di `app`, 3 di `cli`, 8 di `persistenza`). Nel codice ci sono inoltre i test `AppTest` (package `app`), `MenuPrincipaleTest` (package `cli`) e `DatabaseSetupTest`.

* **`dominio`:** enumerazioni `StatoScheda`, `StatoPreventivo`, `StatoVoce`, `QualitaRicambio`, `Reperibilita`, `StatoOrdine`, `TipoPagamento`, `EventoScheda`; entità `Cliente`, `Dispositivo`, `SchedaRiparazione`, `CambioStato`, `Pagamento`, `OrdineAcquisto`, `Preventivo`, `VoceRicambio`, `Ricambio`; `Validatore`, `DatiNonValidiException`, `OperazioneNonConsentitaException`; `StatoSchedaState`, `AccettataState`, `InDiagnosiState`, `InVerificaMagazzinoState`, `InAttesaApprovazioneState`, `InAttesaRicambiState`, `InRiparazioneState`, `RiparataState`, `AnnullataState`, `NonRiparabileState`, `ChiusaState`; `SchedaObserver`.
* **`saldo`:** `CalcoloSaldoStrategy`, `SaldoRiparazioneCompletataStrategy`, `SaldoSchedaAnnullataStrategy`, `RimborsoNonRiparabileStrategy`.
* **`notifica`:** `NotificaClienteObserver`.
* **`repository`:** `ClienteRepository`, `DispositivoRepository`, `SchedaRepository`, `RicambioRepository`, `OrdineRepository`.
* **`servizi`:** `ClienteService`, `SchedaService`, `PreventivoService`, `MagazzinoService`, `ElementoNonTrovatoException`.

**Modifiche manuali dopo la generazione** (commit `283181a`)

|Dove|Modifica|Motivo|
|-|-|-|
|39 file su 47|Gli `import java.io.\*` e `import java.util.\*` generici sono sostituiti da import espliciti (per esempio `java.math.BigDecimal`, `java.time.LocalDate`)|Il generatore non importa i tipi realmente usati; serve perché il codice compili|
|Stati, strategie, osservatore|Aggiunto `@Override` ai metodi che ridefiniscono (38 occorrenze)|Controllo del compilatore sulle ridefinizioni|
|Le dieci classi di stato concrete|Tolta la dichiarazione `abstract getStato()`, ripetuta dal generatore|Nelle sottoclassi il metodo è concreto, la dichiarazione astratta impedirebbe la compilazione|
|`NotificaClienteObserver`|Tolto il metodo `aggiorna` duplicato; aggiunti gli import di Log4j; `LOGGER` reso `final`|Il generatore ripete il metodo dell'interfaccia realizzata|
|`Preventivo`|Tolto il campo `totaleCalcolato` (§2.2, punto 4)|Attributo derivato: il valore si ottiene da `calcolaTotale()`|
|`Preventivo`, `Validatore`|Tolto il costruttore predefinito vuoto generato in più|Il modello ha già il proprio costruttore (pubblico in `Preventivo`, privato in `Validatore`)|

Altri file toccati nello stesso commit: `pom.xml` (dipendenza `sqlite-jdbc`), `.gitignore` (database locale), nuovo `DatabaseSetupTest`.

**Logger dedicato e struttura `app`/`cli`** (issue #49, branch `49-configurazione-logger-dedicato-log4j-e-struttura-package-app-e-cli`)

|Passo|Commit|Data|Contenuto|
|-|-|-|-|
|Menu della console|`71d9087`|09/12/2026|`App` spostata in `it.unibg.techrepair.app`; nuovo package `cli` con `MenuPrincipale`, `MenuTecnico` e `MenuMagazzino`; `AppTest` spostato in `app` e nuovo `MenuPrincipaleTest`|
|Logger delle notifiche|`4110d62`|09/12/2026|`log4j2.xml`: logger `it.unibg.techrepair.notifica` su Console e file, root logger solo su file; test sul `log4j2.xml` in `AppTest`|
|Fusione in `main`|`9c25f44`|13/12/2026|Merge della pull request #56|

Sono modifiche manuali al codice, non a classi generate. `MenuTecnico` e `MenuMagazzino` hanno visibilità di package, mentre `MenuPrincipale` e `App` sono pubbliche. `App` e i menu non sono nel modello StarUML (che ha solo i due package vuoti, §2.7): ora che i servizi sono scritti i menu hanno tutto ciò che serve, manca solo l'avvio in `App.main`.

**Corpi dei metodi, persistenza, diagrammi, servizi** (issue #52, #51, #48 e #53)

|Passo|Commit|Data|Contenuto|
|-|-|-|-|
|Dominio e pattern|`69cca09`|15/12/2026|Corpi dei metodi di `dominio` (23 file), `saldo` (3) e `notifica` (1); 11 file di test JUnit, di cui due di supporto (issue #52)|
|Fusione in `main`|`8fd1e26`|15/12/2026|Merge della pull request #57|
|Persistenza|`71726ca`|15/12/2026|Nuovo package `persistenza`: `DatabaseManager`, `JdbcHelper`, `PersistenzaException`, cinque repository SQLite (issue #51)|
|Avvio con persistenza|`70254f0`|15/12/2026|`App.creaApplicazione` assembla database, repository, osservatore, servizi e menu|
|Controlli sui package|`8c5a892`|15/12/2026|`VerificaCicliPackageTest`: cicli, dipendenze ammesse, niente import con `\*`, `System.out`/`in`/`err` solo in `cli`|
|Transazioni annidate|`773475c`|15/12/2026|Le azioni dopo il commit si conservano nelle transazioni annidate|
|Fusione in `main`|`ad2bd89`|17/12/2026|Merge della pull request #58|
|Component e package diagram|`ad39f26`, `453ed5d`, `7dcf30f`, `2789cf3`, `5f9d26c`|15 – 16/12/2026|Diagrammi nel file `TR\_DiagramsUML.mdj` e SVG `packageDiagram` e `componentDiagram` (issue #48)|
|Fusione in `main`|`7c1caa4`|16/12/2026|Merge della pull request #59|
|Servizi|`561747c`|19/12/2026|Corpi dei metodi di `ClienteService`, `SchedaService`, `PreventivoService` e `MagazzinoService` e di `ElementoNonTrovatoException`; test di integrazione dei servizi con `AmbienteServizi` (issue #53)|
|Rifiniture|`aed245f`|20/12/2026|`inserisciRicambio` toglie gli spazi dal codice; test sulle date|
|Fusione in `main`|`b758156`|20/12/2026|Merge della pull request #60|

Nelle classi generate la PR #57 ha riempito i corpi dei metodi di `dominio`, `saldo` e `notifica` (27 file modificati su 37; nessuna classe aggiunta o tolta). Un controllo automatico sui nomi trova nel codice tutte le 154 operazioni che il modello assegna a questi tre package. In totale rispetto al 13/12/2026 cambiano 36 file in `src/main` (3.255 righe aggiunte, 315 tolte) e 14 file di test (3.483 righe aggiunte). I metodi di test erano 188 (JUnit) il 17/12/2026. Dopo la PR #60 sono 251: la PR ha toccato 5 file di `src/main` (463 righe aggiunte, 152 tolte) e aggiunto 5 file di test (1.245 righe). In totale rispetto al 13/12/2026 cambiano 41 file in `src/main` (3.718 righe aggiunte, 467 tolte) e 19 file di test (4.728 righe aggiunte).

**Da fare**

* I corpi di tutti i metodi sono scritti: nel codice non restano occorrenze di `// TODO implement here` (erano 190 il 28/11, 39 il 17/12).
* L'avvio del menu in `App.main`, che oggi stampa solo il log di avvio (`creaApplicazione` assembla già database, repository, servizi e menu).
* Pulizia dei servizi: ognuno dei quattro ha ancora il costruttore pubblico senza argomenti generato da StarUML (lascia i campi a `null`) accanto a quello vero, e restano commenti Javadoc vuoti generati; vanno tolti, con il modello aggiornato di conseguenza.
* Controlli di coerenza sul codice: i sei `setId...` e le tre factory `ricostruisci` previsti dal modello (§2.2, punto 3) sono presenti.

> \*\*DA COMPLETARE\*\* · \*Si aspetta:\* decisione e modifica sui due punti della pulizia (costruttori generati e commenti vuoti) e sull'avvio del menu; poi aggiornamento di questa tabella · \*Da:\* Responsabile sviluppo e test · \*Quando:\* sprint 4

### 4.7 Tracciabilità requisiti–design

Per gruppi funzionali, con le classi del modello. I gruppi vanno confrontati con il Documento 3 prima della consegna. L'ultima colonna elenca le classi di test JUnit presenti nel codice che verificano ogni gruppo; i singoli casi di test, collegati ai requisiti, sono nel Documento 5.

|Requisiti|Componenti|Pattern|Diagrammi|Classi di test JUnit (dettaglio nel Documento 5)|
|-|-|-|-|-|
|Accettazione: RF-01 – RF-03|`ClienteService`, `SchedaService.apriScheda` e `generaRicevutaIngresso`; `dominio` (Cliente, Dispositivo, SchedaRiparazione, Pagamento); `cli`; `persistenza`|—|Class diagram (entità, servizi), state machine (transizione 1), sequence accettazione, activity|`ClienteServiceTest`, `SchedaServiceTest`, `ValidatoreTest`, `SqlitePersistenzaTest`|
|Diagnosi e preventivo: RF-04 – RF-08|`SchedaService` (diagnosi), `PreventivoService`; `dominio` (Preventivo, VoceRicambio)|State (blocco dopo l'approvazione), Observer (notifica di invio)|Class diagram (entità, servizi, state), sequence preventivo, state machine, activity|`PreventivoServiceTest`, `PreventivoTest`, `SchedaRiparazioneTest`, `StatoSchedaStateTest`|
|Ricambi e magazzino: RF-09 – RF-11, RF-19|`MagazzinoService`; `dominio` (Ricambio, OrdineAcquisto)|State (IN\_VERIFICA\_MAGAZZINO, IN\_ATTESA\_RICAMBI)|Class diagram, sequence preventivo, sequence ordine pezzo di ricambio, communication, activity|`MagazzinoServiceTest`, `RicambioTest`|
|Consegna e pagamento: RF-12 – RF-14|`SchedaService` (`chiudiRiparazione`, `consegnaDispositivo`); `saldo`; `dominio` (Pagamento)|Strategy, Observer (riparazione completata)|Class diagram (strategy e observer), sequence consegna, activity|`CalcoloSaldoStrategyTest`, `SchedaServiceTest`, `SchedaRiparazioneTest`|
|Eccezioni: RF-15, RF-16|Classi di stato, `PreventivoService.rifiutaPreventivo`, `SchedaService.registraRinuncia`, `MagazzinoService.segnalaFuoriProduzione`|State, Observer|State machine, frammenti `alt` e `break`, activity (decisioni di eccezione)|`StatoSchedaStateTest`, `SchedaRiparazioneTest`, `PreventivoServiceTest`, `MagazzinoServiceTest`, `NotificaClienteObserverTest`|
|Consultazione: RF-17|`SchedaService` (`cercaPer...`), `MagazzinoService.consultaInventario`, repository (`trovaPer...`)|—|Class diagram (servizi)|`SchedaServiceTest`, `MagazzinoServiceTest`, `SqlitePersistenzaTest`|
|Validazione: RF-18|`Validatore`, `DatiNonValidiException`, `OperazioneNonConsentitaException`, usati dai servizi (non da `cli`)|—|Class diagram (enumerazioni, validatore, eccezioni)|`ValidatoreTest`, `ClienteServiceTest`|
|Interfacce: RI-01 – RI-03|`cli`, `persistenza`, `SchedaObserver` e `NotificaClienteObserver` (Log4j)|Observer|Class diagram (strategy e observer)|`MenuPrincipaleTest`, `AppTest`, `NotificaClienteObserverTest`, `SqlitePersistenzaTest`|
|Database: RD-01 – RD-03|`persistenza`, `repository` (cinque interfacce)|—|Class diagram (servizi)|`SqlitePersistenzaTest`, `DatabaseSetupTest`|
|Vincoli: RV-01 – RV-04|`pom.xml`, Log4j, State|State|State machine|`VerificaCicliPackageTest`, `StatoSchedaStateTest`, `AppTest`|
|Qualità: RQ-01 – RQ-06|Vedi §3.1|Strategy (RQ-01)|—|`CalcoloSaldoStrategyTest`, `VerificaCicliPackageTest`, `SqlitePersistenzaTest`|

### 4.8 Verifica del design

Come previsto dal Project Plan (§9), il design si verifica con revisioni sistematiche: ogni diagramma passa dalla review di almeno un altro membro prima del merge, e a fine sprint si controlla la coerenza tra modelli, codice e documenti. Checklist di revisione dei diagrammi (bozza, da integrare con la checklist del corso):

* **Class diagram:** visibilità di attributi e operazioni, molteplicità, nomi di ruolo, composizione e aggregazione dove hanno senso, enumerazioni, nessun ciclo tra package.
* **State machine:** stato iniziale e finale, evento, guardia ed effetto su ogni transizione, tutte le transizioni della Specifica, nessuno stato irraggiungibile.
* **Sequence diagram:** lifeline coerenti con i livelli, messaggi sincroni e di ritorno, barre di attivazione, frammenti `alt` per ogni flusso di eccezione.
* **Activity diagram:** nodo iniziale e finale, decisioni con condizioni, corsie per attore.
* **Communication diagram:** messaggi numerati nell'ordine di invio.
* **Package diagram:** dipendenze coerenti con il §3.3.1, nessun ciclo, contenuto dei package coerente con il codice.
* **Component diagram:** un componente per package, interfacce fornite e richieste coerenti con i repository e con i due pattern del class diagram, operazioni uguali a quelle del modello.
* **Trasversale:** i nomi dei diagrammi coincidono con quelli del class diagram e della Specifica; ogni flusso di eccezione ha una transizione, un frammento `alt` e almeno un test (Documento 2, §2.4).

**Esito dei controlli (diagrammi fino al 16/12/2026, codice fino al 20/12/2026)**

* **Class diagram di design:** entità, enumerazioni, nomi dei pattern, tipi degli importi, visibilità, molteplicità e assenza di cicli tra package sono conformi (§2.2). Da correggere: molteplicità dei pagamenti (`1..\*` invece di `1..2`). Da annotare: doppia rappresentazione dello stato, accesso per la persistenza, attributo derivato `totaleCalcolato`, osservatore unico.
* **State machine:** stato iniziale e finale presenti; evento, guardia ed effetto sulle transizioni; tutte le 23 righe della Specifica coperte; nessuno stato irraggiungibile; eventi coerenti con le classi di stato (§2.3). Da decidere/allineare: ricambio fuori produzione aggiunto da ACCETTATA (DA-05); effetto della transizione 5; `preventivo.riportaInBozza()` sulle transizioni 14 – 16.
* **Sequence diagram (02/12/2026, PR #44):** quattro diagrammi completati ed esportati (`sequenceAccettazione`, `sequencePreventivo`, `sequenceConsegna`, `sequenceOrdinePezzoRicambio`); `0` errori di validazione StarUML (inclusi `UML002`), firme e visibilità verificate sulle 48 classi Java di `main`, flussi di eccezione coperti con `alt` e `break`, frame `sd` e spaziature verificati. Figure collegate in §2.4 (PR #44 fusa in `main`).
* **Codice generato (28/11/2026):** 47 tipi su 47 coincidenti con il modello; sei `setId...` e tre `ricostruisci` come previsto; nessun ciclo tra package (§4.3); il package `persistenza` è vuoto e 190 metodi sono ancora da implementare.
* **Codice al 13/12/2026 (issue #49):** logger dedicato alle notifiche verificato da un test sul `log4j2.xml` (root solo su file, percorso relativo); `app` e `cli` rispettano le dipendenze del §3.3.1 (`app` → `cli`, `servizi`; `cli` → `servizi`, `dominio`). Compilazione ed esecuzione dei test con Maven da verificare in locale (`mvn test`).
* **Activity diagram (07/12/2026, issue #34):** nodo iniziale e finale presenti; tre corsie (Tecnico Riparatore, Sistema, Responsabile Magazzino); 12 decisioni con condizione su ogni arco; 27 transizioni su 29 della state machine disegnate (la 13 solo in nota, la 3 volutamente assente, DA-05, la 29 è il nodo finale); le tre notifiche Observer presenti; flussi di eccezione di RF-15 e RF-16 disegnati. Non disegnata la consegna in stato non ammesso (è nel sequence `sequenceConsegna`).
* **Communication diagram (07/12/2026, issue #34):** 17 lifeline e 76 messaggi con numerazione gerarchica da 1 a 9.1.4, completa e senza duplicati; 64 messaggi su 76 legati a operazioni del class diagram (gli altri 12 sono le 9 azioni degli attori, i 2 getter non nel modello e la notifica Log4j); le 49 coppie (tipo, operazione) sono tutte presenti in `sequencePreventivo` e `sequenceOrdinePezzoRicambio`; stati e transizioni coerenti con la state machine (§2.6).
* **Package diagram (16/12/2026, issue #48):** 8 package e 13 dipendenze, coincidenti con la tabella del §3.3.1; grafo aciclico; nessun ciclo neppure negli `import` del codice, che aggiungono solo `app` → `repository` (§2.7.1, §4.3). Figura collegata in §2.7.
* **Component diagram (16/12/2026, issue #48):** 9 componenti, 7 interfacce, 7 realizzazioni e 18 dipendenze; le operazioni delle interfacce coincidono con il class diagram; coerente con il package diagram e con il codice (§2.7.2). Figura collegata in §2.7.
* **Codice al 17/12/2026 (issue #52, #51):** `dominio`, `saldo`, `notifica` e `persistenza` scritti, 188 metodi di test; `VerificaCicliPackageTest` controlla cicli, dipendenze ammesse, import senza `\*` e uso di `System.out`/`in`/`err` solo in `cli`; restano da scrivere i corpi dei quattro servizi (39 occorrenze di `TODO`). Compilazione ed esecuzione dei test con Maven non verificate da me: da lanciare in locale (`mvn test`).
* **Codice al 20/12/2026 (issue #53):** corpi dei quattro servizi scritti, nessun `TODO` rimasto, 251 metodi di test (63 nuovi, di integrazione sui servizi); `java.sql` solo in `persistenza`, `System.out`/`in`/`err` solo in `cli`, grafo dei package aciclico con 14 dipendenze (§4.3). Trovato dalle misure: 5 metodi con complessità ciclomatica stimata sopra 10 (limite del §4.2), da semplificare o giustificare. Compilazione ed esecuzione dei test con Maven non verificate da me: da lanciare in locale (`mvn test`).
* **Diagrammi ancora da verificare:** nessuno. Se cambiano le classi del modello, vanno ricontrollati package e component diagram.

La checklist sopra è quella adottata dal team (Project Plan, §9) e vale per tutti i diagrammi del capitolo 2.

