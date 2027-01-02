# Documento 5 – Testing

*Team Tech Repair, Corso di Ingegneria del Software AA 2026/27.*

## Versioni

|Versione|Data|Modifiche|
|-|-|-|
|0.1|30/12/2026|Prima bozza (issue #67): strategia di testing, ambiente, catalogo dei casi di test, tracciabilità con il Documento 3|
|1.0|30/12/2026|Versione finale: risultati di copertura e metriche dal report della issue #70, lacune, difetti corretti e limiti residui|

## 1. Introduzione e strategia di testing

### 1.1 Scopo

Il Documento 5 descrive come è stato verificato Tech Repair: quali test esistono, quali requisiti coprono e che cosa resta scoperto. Corrisponde al work package WP6 (Testing) del Project Plan e si riferisce al codice di `main` al commit `abc6367`.

In sintesi:

* la suite ha 286 metodi di test in 23 classi, che producono **385 casi eseguiti, tutti superati**;
* la copertura è del **94,63%** delle istruzioni, **93,16%** delle righe e **82,49%** dei branch;
* ogni requisito funzionale e ogni flusso alternativo del Documento 3 ha almeno un caso di test; un punto del flusso D di *Invia Preventivo* è coperto solo in parte (§4.5);
* nessun metodo supera la complessità ciclomatica 10 e non ci sono cicli tra package.

### 1.2 Riferimenti

* Documento 1 (Project Plan, versione 1.1.3), §8 (un test per ogni flusso alternativo) e §10 (WP6)
* Documento 3 (Requisiti, versione 1.0), §3, §4.2 e §6
* Documento 4 (Design), §2.3 (state machine), §3.3.1 (dipendenze tra package), §4.3 (metriche) e §4.7 (tracciabilità requisiti–design)
* `Codice/techrepair/METRICHE_E_COPERTURA.md`, report della issue #70 da cui vengono i valori dei capitoli 5 e 6

### 1.3 Strategia

I test seguono una piramide: molti test di unità sulle regole di dominio, meno test di integrazione, pochi scenari completi da console. Le regole dell'officina stanno quasi tutte in `dominio`: verificarle lì, senza database né console, rende i test veloci e gli errori facili da localizzare.

|Livello|Che cosa verifica|Classi|Metodi|Casi eseguiti|
|-|-|-:|-:|-:|
|Unità: dominio|Entità, preventivo, ricambi, state machine, validazioni, ricostruzione dal database|7|151|239|
|Unità: Strategy e Observer|Calcolo del saldo e testo delle notifiche simulate|2|13|24|
|Integrazione: persistenza|Schema SQLite, vincoli, repository, transazioni e rollback|2|15|15|
|Integrazione: servizi|Servizi applicativi con repository reali su SQLite `:memory:`|4|63|63|
|Regressione|Difetti trovati nell'audit del codice|1|8|8|
|CLI con input simulato|Lettura dell'input, menu, messaggi di errore|4|22|22|
|End-to-end|Scenari completi da console|1|5|5|
|App|Avvio, assemblaggio dei componenti, configurazione dei log|1|6|6|
|Architettura|Cicli tra package, dipendenze ammesse, uso di `System.out`|1|3|3|
|**Totale**||**23**|**286**|**385**|

Le scelte principali:

* **Una regola del Project Plan guida la suite.** Ogni flusso alternativo di uno use case deve avere almeno un test (§4.4).
* **I test di integrazione usano repository reali.** Servizi, CLI ed end-to-end lavorano su SQLite `:memory:`, non su mock. L'unica eccezione è `notificheNonVengonoInviateSeIlSalvataggioSuDbFallisce` (REG-005), che avvolge il repository per simulare un errore di salvataggio.
* **I test negativi controllano anche gli effetti.** Oltre all'eccezione, di norma si verifica che stato, giacenze e pagamenti siano rimasti invariati.
* **La CLI si prova con input simulato.** `Scanner` e `PrintStream` si passano dall'esterno, quindi un test scrive le scelte dell'operatore e legge l'output.
* **Anche l'architettura ha un test.** `VerificaCicliPackageTest` legge i sorgenti e fallisce se compare un ciclo, una dipendenza non ammessa o un `System.out` fuori da `cli`.

### 1.4 Fixture

Tre classi di supporto preparano i dati, senza contenere test:

|Classe|Package|A che cosa serve|
|-|-|-|
|`FixtureDominio`|`dominio`|Crea clienti, dispositivi, ricambi e schede validi secondo RF-18|
|`OsservatoreRegistratore`|`dominio`|Osservatore che registra gli eventi ricevuti e lo stato della scheda al momento della notifica|
|`AmbienteServizi`|`servizi`|Database `:memory:`, cinque repository reali e quattro servizi collegati come in `App`, più un osservatore che registra le notifiche|

Ogni test crea i propri dati, quindi l'ordine di esecuzione non conta.

### 1.5 Log e file usati dai test

La configurazione `src/test/resources/log4j2-test.xml` sostituisce quella dell'applicazione durante i test: i log, dal livello `INFO`, vanno solo sulla console e non si scrive `logs/techrepair.log`. La configurazione reale (`log4j2.xml`) è verificata a parte da `mainLog4j2ConfigShouldIsolateConsoleToNotificaLoggerWithRelativePath` (APP-006).

Tre test creano file su disco, sempre con percorsi relativi, e li cancellano alla fine: `databaseManagerShouldCreateParentDirectoriesForRelativeFilePath` (PER-003), `databaseManagerRifiutaUriFileENormalizzaPercorsoENormalizzazioneServizi` (REG-008) e `appMainShouldRunWithoutErrors` (APP-002). L'ultimo apre il database predefinito `data/techrepair.db`: se il file esiste già, lo lascia al suo posto.

### 1.6 Come rieseguire i test

Servono solo un JDK 17 o successivo e Maven. Alla prima esecuzione Maven scarica le dipendenze.

```bash
cd Codice/techrepair
mvn test                                # suite completa e report di copertura
mvn test -Dtest=RegressioneAuditTest    # una sola classe
```

Il report JaCoCo viene generato in `Codice/techrepair/target/site/jacoco/` (HTML, CSV e XML).

## 2. Ambiente e strumenti

|Strumento|Versione|Uso|
|-|-|-|
|Java|17 (`maven.compiler.release`)|Linguaggio e bytecode|
|Maven|Non fissata dal `pom.xml`|Build ed esecuzione dei test|
|Maven Surefire|3.3.0|Avvio di JUnit nella fase `test`|
|JUnit Jupiter|5.11.0 (`api`, `engine`, `params`)|Test, test parametrizzati e classi `@Nested`|
|SQLite JDBC|3.54.1.0|Database embedded, `:memory:` e su file temporanei|
|Log4j 2|2.26.1 (`api`, `core`)|Log e notifiche simulate|
|JaCoCo|0.8.16|Copertura e complessità ciclomatica sul bytecode|
|CK|0.7.0|Metriche di classe e di metodo sui sorgenti|
|`jdeps` e `javap`|JDK 27, con `--multi-release 17`|Metriche di package sul bytecode|
|JDepend|2.9.1|Controllo aggiuntivo dei cicli|

> **Limite di JDepend 2.9.1.** Lo strumento è fermo al formato bytecode di Java 5 e non riconosce `CONSTANT_InvokeDynamic` (tag 18 del constant pool), che Java 17 usa per lambda e concatenazione di stringhe. Salta quindi le classi che lo contengono: tutto `cli` e parte di `persistenza`, `servizi` e `dominio`. Per questo le metriche di package complete sono state calcolate con `jdeps` e `javap`. Anche JDepend, sulle classi che riesce a leggere, trova 0 cicli.

## 3. Catalogo dei casi di test

Ogni riga è un metodo di test reale, con identificativo `<gruppo>-<numero>` (per esempio `DOM-001`). I gruppi sono `DOM` (dominio), `STR` (Strategy), `OBS` (Observer), `PER` (persistenza), `SRV` (servizi), `REG` (regressione), `CLI`, `E2E` (end-to-end), `APP` e `ARC` (architettura).

La colonna Esito riporta il risultato dell'esecuzione registrata nel report della issue #70: 385 casi su 385 superati. Un metodo parametrizzato conta come un solo test nel catalogo ma viene eseguito più volte: per questo i metodi sono 286 e i casi 385.

### 3.1 Riepilogo per classe

|Classe di test|Metodi|Parametrizzati|Casi eseguiti|ID|
|-|-:|-:|-:|-|
|`EntitaTest`|12|0|12|DOM-001 – 012|
|`PreventivoTest`|27|0|27|DOM-013 – 039|
|`RicambioTest`|16|2|20|DOM-040 – 055|
|`RicostruzioneTest`|15|0|15|DOM-056 – 070|
|`SchedaRiparazioneTest`|54|1|58|DOM-071 – 124|
|`StatoSchedaStateTest`|6|3|33|DOM-125 – 130|
|`ValidatoreTest`|21|14|74|DOM-131 – 151|
|`CalcoloSaldoStrategyTest`|6|3|17|STR-001 – 006|
|`NotificaClienteObserverTest`|7|0|7|OBS-001 – 007|
|`DatabaseSetupTest`|1|0|1|PER-001|
|`SqlitePersistenzaTest`|14|0|14|PER-002 – 015|
|`ClienteServiceTest`|9|0|9|SRV-001 – 009|
|`MagazzinoServiceTest`|14|0|14|SRV-010 – 023|
|`PreventivoServiceTest`|23|0|23|SRV-024 – 046|
|`SchedaServiceTest`|17|0|17|SRV-047 – 063|
|`RegressioneAuditTest`|8|0|8|REG-001 – 008|
|`ConsoleIOTest`|9|0|9|CLI-001 – 009|
|`MenuPrincipaleTest`|3|0|3|CLI-010 – 012|
|`MenuTecnicoTest`|5|0|5|CLI-013 – 017|
|`MenuMagazzinoTest`|5|0|5|CLI-018 – 022|
|`CliFlussiEndToEndTest`|5|0|5|E2E-001 – 005|
|`AppTest`|6|0|6|APP-001 – 006|
|`VerificaCicliPackageTest`|3|0|3|ARC-001 – 003|
|**Totale**|**286**|**23**|**385**||

### 3.2 Dominio

#### EntitaTest

Package `dominio`: 12 metodi, 12 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|DOM-001|`EntitaTest` / `clienteMemorizzaIDatiAnagrafici`|Costruzione di un `Cliente` con dati validi|I getter restituiscono i dati inseriti; `idCliente` nullo e nessun dispositivo collegato|Superato|
|DOM-002|`EntitaTest` / `clienteRifiutaDatiNonValidi`|Nome vuoto, cognome nullo, codice fiscale corto, telefono con trattino, email senza `@`|`DatiNonValidiException` in tutti e cinque i casi|Superato|
|DOM-003|`EntitaTest` / `dispositivoSiCollegaAlProprietario`|Due dispositivi creati per lo stesso cliente|Collegamento cliente-dispositivi nei due versi, nessuna scheda attiva, collezione non modificabile dall'esterno|Superato|
|DOM-004|`EntitaTest` / `dispositivoRifiutaDatiNonValidi`|Seriale vuoto, marca vuota, modello nullo, proprietario nullo|`DatiNonValidiException`; nessun dispositivo aggiunto al cliente|Superato|
|DOM-005|`EntitaTest` / `unClienteHaSchedeAttiveSuDispositiviDiversi`|Un cliente apre una scheda su ciascuno dei suoi due dispositivi|Ogni dispositivo ha la propria scheda attiva|Superato|
|DOM-006|`EntitaTest` / `pagamentoMemorizzaLImportoADueDecimali`|`Pagamento` di 15 € di tipo `SALDO_FINALE`|Importo `15.00` con scala 2, tipo e data conservati, `idPagamento` nullo|Superato|
|DOM-007|`EntitaTest` / `pagamentoRifiutaImportiConPiuDiDueDecimaliEDatiMancanti`|Importo `1.005`; importo, tipo o data nulli|`DatiNonValidiException` per i tre decimali, `NullPointerException` per i dati mancanti|Superato|
|DOM-008|`EntitaTest` / `cambioStatoConservaStatoEDataOra`|`CambioStato` creato con stato `RIPARATA` e data e ora correnti|Stato e data e ora restituiti invariati|Superato|
|DOM-009|`EntitaTest` / `ordineAcquistoNasceInCorsoESiRiceveUnaSolaVolta`|Creazione di un ordine, ricezione dopo due giorni, seconda ricezione|Ordine `IN_CORSO`, poi ricevuto con data; la seconda ricezione solleva `OperazioneNonConsentitaException`|Superato|
|DOM-010|`EntitaTest` / `ordineAcquistoRifiutaDatiNonValidi`|Ricambi assenti (insieme vuoto o nullo), scheda nulla, data di ricezione precedente alla data dell'ordine|Rispettivamente `OperazioneNonConsentitaException`, `NullPointerException` e `DatiNonValidiException`; l'ordine resta non ricevuto|Superato|
|DOM-011|`EntitaTest` / `voceRicambioEsponeStatoRicambioEPrezzo`|Voce `DA_ORDINARE` poi segnata come impegnata|Stato da `DA_ORDINARE` a `IMPEGNATO`, prezzo del ricambio esposto, giacenza invariata|Superato|
|DOM-012|`EntitaTest` / `leEccezioniDiDominioSonoNonControllateEConservanoIlMessaggio`|Creazione di `DatiNonValidiException` e `OperazioneNonConsentitaException` con un messaggio|Entrambe sono `RuntimeException` e conservano il messaggio|Superato|

#### PreventivoTest

Package `dominio`: 27 metodi, 27 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|DOM-013|`PreventivoTest` / `nuovoPreventivoEInBozzaSenzaVociEConManodoperaZero`|Preventivo appena creato|Stato `BOZZA`, nessuna voce, manodopera e totale `0.00`, date di invio e decisione nulle|Superato|
|DOM-014|`PreventivoTest` / `impostaCostoManodoperaMemorizzaDueDecimaliERifiutaValoriNonValidi`|Manodopera `15.5`, poi `-1.00`, `1.234` e valore nullo|Il primo valore diventa `15.50`; gli altri sollevano `DatiNonValidiException` senza modificarlo|Superato|
|DOM-015|`PreventivoTest` / `aggiungiVoceImpegnaUnRicambioDisponibile`|Aggiunta di un ricambio con giacenza 1|Voce `IMPEGNATO`, giacenza 0, reperibilità `DA_VERIFICARE`|Superato|
|DOM-016|`PreventivoTest` / `aggiungiVoceMarcaDaOrdinareUnRicambioEsauritoSenzaToccareLaGiacenza`|Aggiunta di un ricambio con giacenza 0|Voce `DA_ORDINARE`, giacenza ancora 0, ricambio presente tra quelli da ordinare|Superato|
|DOM-017|`PreventivoTest` / `aggiungiVoceRifiutaRicambiDuplicatiAncheSeIstanzeDiverse`|Stesso codice ricambio aggiunto due volte, anche con un'altra istanza|`DatiNonValidiException`; una sola voce e una sola unità impegnata|Superato|
|DOM-018|`PreventivoTest` / `aggiungiVoceRifiutaUnRicambioFuoriProduzione`|Aggiunta diretta di un ricambio `FUORI_PRODUZIONE`|`OperazioneNonConsentitaException`; nessuna voce aggiunta|Superato|
|DOM-019|`PreventivoTest` / `rimuoviVoceRilasciaSoloIRicambiImpegnati`|Rimozione di una voce impegnata e di una da ordinare|+1 e `DISPONIBILE` solo per il ricambio impegnato; l'altro resta a 0|Superato|
|DOM-020|`PreventivoTest` / `rimuoviVoceIndividuaLaVocePerCodiceERilasciaLIstanzaPassata`|Rimozione con un'istanza del ricambio ricaricata dal database|Voce trovata per codice e rimossa; +1 sull'istanza passata|Superato|
|DOM-021|`PreventivoTest` / `rimuoviVoceDiUnRicambioAssenteSollevaDatiNonValidi`|Rimozione di un ricambio non presente nel preventivo|`DatiNonValidiException`|Superato|
|DOM-022|`PreventivoTest` / `calcolaTotaleSommaManodoperaEPrezziDelleVoci`|Manodopera `15.00`, ricambi da `20.10` (disponibile) e `4.95` (esaurito)|Totale `40.05`|Superato|
|DOM-023|`PreventivoTest` / `isInviabileConSolaManodoperaPositiva`|Preventivo vuoto, poi con manodopera `5.00`|Non inviabile, poi inviabile|Superato|
|DOM-024|`PreventivoTest` / `isInviabileConRicambiImpegnatiAncheSenzaManodopera`|Un ricambio impegnato e manodopera zero|Preventivo inviabile|Superato|
|DOM-025|`PreventivoTest` / `isInviabileSoloQuandoIRicambiDaOrdinareSonoOrdinabili`|Ricambio esaurito, prima e dopo `segnaOrdinabile`|Non inviabile, poi inviabile|Superato|
|DOM-026|`PreventivoTest` / `inviaPortaInInviatoConData`|Invio di un preventivo di sola manodopera|Stato `INVIATO`, data di invio registrata, non più inviabile|Superato|
|DOM-027|`PreventivoTest` / `inviaSenzaRicambiEConManodoperaZeroSollevaDatiNonValidi`|Invio di un preventivo vuoto con manodopera zero|`DatiNonValidiException`; resta in `BOZZA`|Superato|
|DOM-028|`PreventivoTest` / `inviaConRicambiDaOrdinareNonVerificatiSollevaOperazioneNonConsentita`|Invio con un ricambio esaurito non ancora verificato|`OperazioneNonConsentitaException`; resta in `BOZZA`|Superato|
|DOM-029|`PreventivoTest` / `inviaUnPreventivoGiaInviatoSollevaOperazioneNonConsentita`|Secondo invio dello stesso preventivo|`OperazioneNonConsentitaException`|Superato|
|DOM-030|`PreventivoTest` / `riportaInBozzaRendeDiNuovoInviabile`|Preventivo inviato riportato in bozza|Stato `BOZZA`, di nuovo inviabile|Superato|
|DOM-031|`PreventivoTest` / `approvaERegistraLaDataDellaDecisione`|Approvazione di un preventivo inviato|Stato `APPROVATO` e data della decisione registrata|Superato|
|DOM-032|`PreventivoTest` / `rifiutaERegistraLaDataDellaDecisione`|Rifiuto di un preventivo inviato|Stato `RIFIUTATO` e data della decisione registrata|Superato|
|DOM-033|`PreventivoTest` / `laDecisioneRichiedeUnPreventivoInviato`|Approvazione o rifiuto di una bozza|`OperazioneNonConsentitaException`; resta in `BOZZA`|Superato|
|DOM-034|`PreventivoTest` / `unPreventivoApprovatoEBloccato`|Sette tentativi di modifica, invio o decisione dopo l'approvazione|`OperazioneNonConsentitaException` ogni volta; stato `APPROVATO` e giacenza invariati|Superato|
|DOM-035|`PreventivoTest` / `unPreventivoRifiutatoEBloccato`|Gli stessi sette tentativi dopo il rifiuto|`OperazioneNonConsentitaException` ogni volta; stato `RIFIUTATO` invariato|Superato|
|DOM-036|`PreventivoTest` / `assegnaRicambiOrdinatiPortaLeVociAImpegnatoSenzaToccareLaGiacenza`|Assegnazione dei ricambi ordinati a un preventivo approvato|Voci da `DA_ORDINARE` a `IMPEGNATO`, giacenza libera ancora 0|Superato|
|DOM-037|`PreventivoTest` / `assegnaRicambiOrdinatiRichiedeUnPreventivoApprovato`|Assegnazione dei ricambi ordinati su una bozza|`OperazioneNonConsentitaException`; la voce resta `DA_ORDINARE`|Superato|
|DOM-038|`PreventivoTest` / `rilasciaRicambiImpegnatiNonIncrementaMaiIDaOrdinare`|Rilascio globale con una voce impegnata e una da ordinare|+1 solo per il ricambio impegnato|Superato|
|DOM-039|`PreventivoTest` / `leVociNonSonoModificabiliDallEsterno`|Tentativo di svuotare la lista restituita da `getVociRicambio`|`UnsupportedOperationException`|Superato|

#### RicambioTest

Package `dominio`: 16 metodi, di cui 2 parametrizzati, 20 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|DOM-040|`RicambioTest` / `costruttoreMemorizzaIDatiConPrezzoADueDecimali`|Ricambio compatibile con prezzo `39.9` e giacenza 4|Dati conservati, prezzo `39.90`|Superato|
|DOM-041|`RicambioTest` / `costruttoreRifiutaCombinazioniIncoerentiTraGiacenzaEReperibilita`|Giacenza 0 e `DISPONIBILE`; 2 e `FUORI_PRODUZIONE`; 2 e `ORDINABILE`; -1 e `DA_VERIFICARE` (parametrizzato, 4 casi)|`DatiNonValidiException` per ogni combinazione|Superato|
|DOM-042|`RicambioTest` / `costruttoreRifiutaDatiObbligatoriMancantiOPrezzoNonValido`|Codice o nome vuoti, qualità nulla, prezzo `0.00` o `9.999`|`DatiNonValidiException` in tutti i casi|Superato|
|DOM-043|`RicambioTest` / `impegnaDecrementaLaGiacenzaELasciaDisponibileSeResta`|Impegno con giacenza 2|Giacenza 1, ancora `DISPONIBILE`|Superato|
|DOM-044|`RicambioTest` / `impegnaPortaADaVerificareQuandoLaGiacenzaScendeAZero`|Impegno dell'ultima unità|Giacenza 0, reperibilità `DA_VERIFICARE`|Superato|
|DOM-045|`RicambioTest` / `impegnaConGiacenzaZeroSollevaOperazioneNonConsentita`|Impegno di un ricambio esaurito|`OperazioneNonConsentitaException`; giacenza e reperibilità invariate|Superato|
|DOM-046|`RicambioTest` / `rilasciaIncrementaLaGiacenzaERiportaADisponibile`|Rilascio partendo da `DA_VERIFICARE` e da `ORDINABILE` (parametrizzato, 2 casi)|Giacenza 1, reperibilità `DISPONIBILE`|Superato|
|DOM-047|`RicambioTest` / `impegnoERilascioSonoSimmetrici`|Impegno e rilascio dell'unica unità|Giacenza 1 e `DISPONIBILE`, come all'inizio|Superato|
|DOM-048|`RicambioTest` / `rifornisciIncrementaLaGiacenzaRiportaADisponibileEMantieneIlPrezzo`|Rifornimento di 5 unità di un ricambio `FUORI_PRODUZIONE`|Giacenza 5, `DISPONIBILE`, prezzo `12.50` invariato|Superato|
|DOM-049|`RicambioTest` / `rifornisciRifiutaQuantitaNonPositive`|Rifornimento con quantità 0, -3 e nulla|`DatiNonValidiException`; giacenza invariata|Superato|
|DOM-050|`RicambioTest` / `segnaOrdinabileMarcaUnRicambioEsaurito`|`segnaOrdinabile` su un ricambio esaurito|Reperibilità `ORDINABILE`|Superato|
|DOM-051|`RicambioTest` / `segnaOrdinabileNonAlteraUnRicambioDisponibile`|`segnaOrdinabile` su un ricambio con giacenza 2|Resta `DISPONIBILE`|Superato|
|DOM-052|`RicambioTest` / `segnaFuoriProduzioneMarcaUnRicambioEsaurito`|`segnaFuoriProduzione` su un ricambio esaurito|Reperibilità `FUORI_PRODUZIONE`, non ordinabile|Superato|
|DOM-053|`RicambioTest` / `segnaFuoriProduzioneRifiutaUnRicambioConGiacenza`|`segnaFuoriProduzione` su un ricambio con giacenza 2|`OperazioneNonConsentitaException`; resta `DISPONIBILE`|Superato|
|DOM-054|`RicambioTest` / `dueRicambiConLoStessoCodiceSonoUguali`|Confronto tra ricambi con codice uguale, diverso e nullo|Uguaglianza e `hashCode` basati sul solo codice|Superato|
|DOM-055|`RicambioTest` / `prezzoUnitarioRestaInvariatoDopoImpegnoERifornimento`|Impegno e poi rifornimento di 3 unità|Prezzo `20.00` invariato|Superato|

#### RicostruzioneTest

Package `dominio`: 15 metodi, 15 casi eseguiti. Copre l'accesso riservato alla persistenza (Documento 4, §2.2).

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|DOM-056|`RicostruzioneTest` / `iSeiSetIdAssegnanoLIdentificativoGeneratoDalDatabase`|Chiamata dei sei metodi `setId...` delle entità|Ogni entità restituisce l'identificativo assegnato|Superato|
|DOM-057|`RicostruzioneTest` / `ricostruisciSchedaNonRegistraPagamentiStatiNotificheNeToccaLeGiacenze`|Ricostruzione di una scheda `IN_DIAGNOSI` con preventivo e un pagamento|Dati, storico e pagamenti identici a quelli passati; giacenza invariata; scheda collegata al dispositivo|Superato|
|DOM-058|`RicostruzioneTest` / `loStatoRicostruitoDaStatoCorrenteGovernaLeOperazioni`|Scheda ricostruita `IN_DIAGNOSI`: `avviaDiagnosi`, poi `inviaPreventivo`|La prima operazione è rifiutata; la seconda porta a `IN_ATTESA_APPROVAZIONE` con una notifica|Superato|
|DOM-059|`RicostruzioneTest` / `ricostruisciNonApplicaIlControlloSullaSchedaAttiva`|Ricostruzione di altre schede su un dispositivo che ha già una scheda attiva|Storico completo ricostruito; una nuova apertura resta vietata|Superato|
|DOM-060|`RicostruzioneTest` / `ricostruireDueVolteLaStessaSchedaNonLaDuplicaNelloStorico`|Stessa scheda (id 9) ricostruita due volte|Una sola scheda nello storico del dispositivo|Superato|
|DOM-061|`RicostruzioneTest` / `ricostruisciCopiaLeListeRicevute`|Modifica delle liste originali dopo la ricostruzione|Storico e pagamenti della scheda invariati|Superato|
|DOM-062|`RicostruzioneTest` / `ricostruisciAccettaListeNulle`|Storico e pagamenti nulli|Liste vuote, nessun errore|Superato|
|DOM-063|`RicostruzioneTest` / `ricostruisciRichiedeDispositivoEStatoCorrente`|Dispositivo nullo o stato corrente nullo|`NullPointerException`|Superato|
|DOM-064|`RicostruzioneTest` / `ordinePrimaDellaSchedaIlCollegamentoSiCompletaInSchedaRicostruisci`|Ordine ricostruito prima della scheda, poi registrazione della ricezione|Collegamento nei due versi; scheda `IN_RIPARAZIONE`, voce `IMPEGNATO`, giacenza ancora 0|Superato|
|DOM-065|`RicostruzioneTest` / `schedaPrimaDellOrdineIlCollegamentoSiCompletaInOrdineRicostruisci`|Scheda ricostruita prima dell'ordine già ricevuto|Collegamento nei due versi, dati dell'ordine conservati, giacenza invariata|Superato|
|DOM-066|`RicostruzioneTest` / `unaSchedaRiparataRicostruitaSiConsegnaConLaStrategiaDelSaldo`|Consegna di una scheda `RIPARATA` ricostruita, con totale di 45,00 €|Saldo `35.00` di tipo `SALDO_FINALE`, scheda `CHIUSA`, due pagamenti|Superato|
|DOM-067|`RicostruzioneTest` / `preventivoRicostruisciConservaIDatiSenzaToccareLeGiacenze`|Ricostruzione di un preventivo approvato con due voci|Date, voci e totale `40.50` conservati, giacenze invariate, preventivo bloccato|Superato|
|DOM-068|`RicostruzioneTest` / `preventivoRicostruisciAccettaVociNulleERichiedeStatoECosto`|Voci nulle; stato nullo; costo nullo|Elenco voci vuoto nel primo caso, `NullPointerException` negli altri due|Superato|
|DOM-069|`RicostruzioneTest` / `ordineRicostruisciNonPassaDalCostruttoreDiCreazione`|Ordine ricostruito senza scheda e senza ricambi; poi con stato nullo|Ordine `IN_CORSO` accettato; `NullPointerException` se manca lo stato|Superato|
|DOM-070|`RicostruzioneTest` / `unaSchedaCaricataNonEreditaGliOsservatori`|Chiusura della riparazione su una scheda ricostruita|Scheda `RIPARATA`; l'osservatore di un'altra scheda non riceve eventi|Superato|

#### SchedaRiparazioneTest

Package `dominio`: 54 metodi, di cui 1 parametrizzato, 58 casi eseguiti. È la classe più ampia: copre le transizioni della state machine (Documento 4, §2.3). I nomi delle classi `@Nested` (`CreazioneT1`, `DaAccettataT2T3T4`...) richiamano i numeri delle transizioni.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|DOM-071|`SchedaRiparazioneTest` / `CreazioneT1` / `creaLaSchedaInAccettataConIlPagamentoDiDiagnosi`|Creazione di una scheda per un dispositivo libero|Stato `ACCETTATA`, un pagamento `DIAGNOSI_INIZIALE` da `10.00`, scheda attiva collegata al dispositivo|Superato|
|DOM-072|`SchedaRiparazioneTest` / `CreazioneT1` / `rifiutaUnaSecondaSchedaAttivaSulloStessoDispositivo`|Seconda scheda su un dispositivo con scheda attiva|`OperazioneNonConsentitaException`; una sola scheda nello storico|Superato|
|DOM-073|`SchedaRiparazioneTest` / `CreazioneT1` / `consenteUnaNuovaSchedaDopoLaChiusuraDellaPrecedente`|Nuova scheda dopo rinuncia e consegna della precedente|Nuova scheda attiva, entrambe nello storico|Superato|
|DOM-074|`SchedaRiparazioneTest` / `CreazioneT1` / `rifiutaDatiObbligatoriMancanti`|Guasto vuoto; dispositivo nullo|`DatiNonValidiException`|Superato|
|DOM-075|`SchedaRiparazioneTest` / `DaAccettataT2T3T4` / `t2AvviaDiagnosi`|`avviaDiagnosi` da `ACCETTATA`|Stato `IN_DIAGNOSI`, passaggio registrato nello storico|Superato|
|DOM-076|`SchedaRiparazioneTest` / `DaAccettataT2T3T4` / `t3ImpostaCostoManodoperaCreaLaBozzaEPrendeInCarico`|Manodopera di 12,00 € impostata da `ACCETTATA`|Stato `IN_DIAGNOSI`, preventivo in `BOZZA` con il costo inserito|Superato|
|DOM-077|`SchedaRiparazioneTest` / `DaAccettataT2T3T4` / `t3CostoNonValidoLasciaLaSchedaInAccettata`|Manodopera negativa da `ACCETTATA`|`DatiNonValidiException`; scheda ancora `ACCETTATA`, nessun preventivo|Superato|
|DOM-078|`SchedaRiparazioneTest` / `DaAccettataT2T3T4` / `t3AggiungiRicambioDisponibileLoImpegnaEPrendeInCarico`|Ricambio disponibile aggiunto da `ACCETTATA`|Stato `IN_DIAGNOSI`, voce impegnata, giacenza da 2 a 1|Superato|
|DOM-079|`SchedaRiparazioneTest` / `DaAccettataT2T3T4` / `t3RicambioFuoriProduzionePassaDaInDiagnosiANonRiparabile`|Ricambio `FUORI_PRODUZIONE` aggiunto da `ACCETTATA`|Stati `ACCETTATA`, `IN_DIAGNOSI`, `NON_RIPARABILE`; notifica `RICAMBIO_FUORI_PRODUZIONE`|Superato|
|DOM-080|`SchedaRiparazioneTest` / `DaAccettataT2T3T4` / `t4RinunciaAnnullaLaScheda`|Rinuncia da `ACCETTATA`|Stato `ANNULLATA`, scheda ancora attiva fino alla consegna, nessuna notifica|Superato|
|DOM-081|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t5RegistraDiagnosiRestaInDiagnosi`|Diagnosi valida, poi diagnosi vuota|Resta `IN_DIAGNOSI` con la diagnosi valida; `DatiNonValidiException` per quella vuota|Superato|
|DOM-082|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t5ImpostaCostoManodoperaAggiornaLaBozza`|Manodopera impostata due volte in diagnosi|Vale l'ultimo importo (`18.00`), nessun cambio di stato|Superato|
|DOM-083|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t5RimuoviRicambioRilasciaSoloGliImpegnati`|Rimozione dalla bozza di un ricambio impegnato e di uno da ordinare|+1 e `DISPONIBILE` solo per l'impegnato; bozza senza voci|Superato|
|DOM-084|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t5RimuoviRicambioSenzaPreventivoSollevaDatiNonValidi`|Rimozione di un ricambio senza preventivo|`DatiNonValidiException`|Superato|
|DOM-085|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t6AggiungiRicambioImpegnaIDisponibiliEMarcaDaOrdinareGliEsauriti`|Aggiunta di un ricambio disponibile e di uno esaurito|Voci `IMPEGNATO` (giacenza da 3 a 2) e `DA_ORDINARE` (giacenza 0)|Superato|
|DOM-086|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t6RicambioDuplicatoSollevaDatiNonValidi`|Stesso ricambio aggiunto due volte|`DatiNonValidiException`; una sola unità impegnata|Superato|
|DOM-087|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t7RichiediVerificaMagazzinoConRicambiDaOrdinare`|Richiesta di verifica con un ricambio da ordinare|Stato `IN_VERIFICA_MAGAZZINO`|Superato|
|DOM-088|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t7RichiediVerificaMagazzinoSenzaRicambiDaOrdinareNonEConsentita`|Richiesta di verifica senza ricambi o con soli ricambi disponibili|`OperazioneNonConsentitaException`; resta `IN_DIAGNOSI`|Superato|
|DOM-089|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t9RicambioFuoriProduzioneRilasciaGliImpegnatiENotifica`|Ricambio `FUORI_PRODUZIONE` aggiunto con un altro già impegnato e uno da ordinare|Stato `NON_RIPARABILE`, +1 per l'impegnato, notifica inviata nello stato finale|Superato|
|DOM-090|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t10InviaPreventivoNotificaEPortaInAttesaDiApprovazione`|Invio con manodopera di 15,00 € e ricambio di 20,00 €|Stato `IN_ATTESA_APPROVAZIONE`, preventivo `INVIATO` con data, totale `35.00`, notifica `PREVENTIVO_INVIATO`|Superato|
|DOM-091|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t10InviaPreventivoDiSolaManodopera`|Invio di un preventivo con sola manodopera|Stato `IN_ATTESA_APPROVAZIONE`|Superato|
|DOM-092|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t10GuardiaIsInviabileLasciaLaSchedaInDiagnosi`|Invio senza preventivo, con manodopera zero, con ricambio non verificato|Eccezione in ogni caso; resta `IN_DIAGNOSI`, nessuna notifica|Superato|
|DOM-093|`SchedaRiparazioneTest` / `DaInDiagnosiT5T11` / `t11RinunciaRilasciaGliImpegnatiMaNonIDaOrdinare`|Rinuncia in diagnosi con un ricambio impegnato e uno da ordinare|Stato `ANNULLATA`, +1 solo per l'impegnato, nessuna notifica|Superato|
|DOM-094|`SchedaRiparazioneTest` / `DaInVerificaMagazzinoT8T12T13` / `t8ConfermaRicambiOrdinabiliTornaInDiagnosiProntaPerLInvio`|Conferma del magazzino e invio del preventivo|Ricambio `ORDINABILE`, ritorno in `IN_DIAGNOSI`, poi `IN_ATTESA_APPROVAZIONE`|Superato|
|DOM-095|`SchedaRiparazioneTest` / `DaInVerificaMagazzinoT8T12T13` / `t12SegnalaFuoriProduzioneRilasciaGliImpegnatiENotifica`|Ricambio segnalato fuori produzione durante la verifica|Stato `NON_RIPARABILE`, +1 per l'impegnato, notifica `RICAMBIO_FUORI_PRODUZIONE`|Superato|
|DOM-096|`SchedaRiparazioneTest` / `DaInVerificaMagazzinoT8T12T13` / `t12SegnalaFuoriProduzioneAggiornaAncheLIstanzaDellaVoce`|Segnalazione con un'istanza del ricambio diversa da quella della voce|Entrambe le istanze diventano `FUORI_PRODUZIONE`|Superato|
|DOM-097|`SchedaRiparazioneTest` / `DaInVerificaMagazzinoT8T12T13` / `t12IlRicambioDeveEssereTraIDaOrdinareDellaScheda`|Segnalazione di un ricambio impegnato o estraneo alla scheda|`OperazioneNonConsentitaException`; resta `IN_VERIFICA_MAGAZZINO`|Superato|
|DOM-098|`SchedaRiparazioneTest` / `DaInVerificaMagazzinoT8T12T13` / `t13RinunciaRilasciaGliImpegnati`|Rinuncia durante la verifica del magazzino|Stato `ANNULLATA`, +1 solo per il ricambio impegnato|Superato|
|DOM-099|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t15ModificaConRicambiDisponibiliReinviaENotificaDiNuovo`|Sostituzione di un ricambio con uno disponibile e nuova manodopera|Resta `IN_ATTESA_APPROVAZIONE`, vecchio ricambio rilasciato e nuovo impegnato, totale `55.00`, seconda notifica|Superato|
|DOM-100|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t15ModificaDelSoloCostoDiManodopera`|Modifica della sola manodopera (insiemi nulli)|Totale `9.00`, preventivo reinviato con seconda notifica|Superato|
|DOM-101|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t15CambioQualitaDaOriginaleACompatibile`|Ricambio originale sostituito con il compatibile|Originale rilasciato, compatibile impegnato, totale `45.00`|Superato|
|DOM-102|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t16ModificaConRicambioEsauritoRetrocedeInVerificaMagazzino`|Aggiunta di un ricambio esaurito a un preventivo inviato con un ricambio già verificato|Stato `IN_VERIFICA_MAGAZZINO`, preventivo in `BOZZA`; dopo la conferma il reinvio genera la seconda notifica|Superato|
|DOM-103|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t17ModificaConRicambioFuoriProduzioneRilasciaTuttiGliImpegnati`|Modifica che aggiunge un ricambio `FUORI_PRODUZIONE`, uno disponibile e ne rimuove uno|Stato `NON_RIPARABILE`, tutti gli impegnati rilasciati, notifica inviata|Superato|
|DOM-104|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t14ModificaNonValidaNonHaEffetti`|Rimozione di un ricambio assente, aggiunta di uno già presente, manodopera negativa, preventivo svuotato|`DatiNonValidiException` in tutti i casi; stato, totale e giacenze invariati|Superato|
|DOM-105|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t18RifiutoAnnullaERilasciaSoloGliImpegnati`|Rifiuto di un preventivo con un ricambio impegnato e uno da ordinare|Stato `ANNULLATA`, preventivo `RIFIUTATO` con data, +1 solo per l'impegnato|Superato|
|DOM-106|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t20ApprovazioneSenzaRicambiDaOrdinarePassaInRiparazione`|Approvazione con ricambi tutti impegnati|Stato `IN_RIPARAZIONE`, preventivo `APPROVATO` con data|Superato|
|DOM-107|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `t21ApprovazioneConRicambiDaOrdinarePassaInAttesaRicambi`|Approvazione con un ricambio da ordinare|Stato `IN_ATTESA_RICAMBI`|Superato|
|DOM-108|`SchedaRiparazioneTest` / `DaInAttesaApprovazioneT14T21` / `dopoLApprovazioneIlPreventivoNonSiModificaNeSiAnnulla`|Modifica, rifiuto, rinuncia e cambio di manodopera dopo l'approvazione|`OperazioneNonConsentitaException` ogni volta; resta `IN_RIPARAZIONE`|Superato|
|DOM-109|`SchedaRiparazioneTest` / `DaInAttesaRicambiT22T23` / `t22RegistraOrdineRestaInAttesaRicambi`|Registrazione dell'ordine per i ricambi da ordinare|Ordine `IN_CORSO` collegato alla scheda, che resta `IN_ATTESA_RICAMBI`|Superato|
|DOM-110|`SchedaRiparazioneTest` / `DaInAttesaRicambiT22T23` / `t22UnSoloOrdinePerSchedaEAssociatoAQuellaScheda`|Secondo ordine sulla stessa scheda; ordine di un'altra scheda|`OperazioneNonConsentitaException`; resta il primo ordine|Superato|
|DOM-111|`SchedaRiparazioneTest` / `DaInAttesaRicambiT22T23` / `t23RicezioneAssegnaIRicambiSenzaToccareLaGiacenzaEPassaInRiparazione`|Ricezione dell'ordine|Stato `IN_RIPARAZIONE`, ordine ricevuto con data, voci impegnate, giacenza libera 0|Superato|
|DOM-112|`SchedaRiparazioneTest` / `DaInAttesaRicambiT22T23` / `t23RicezioneSenzaOrdineNonEConsentita`|Ricezione senza ordine registrato|`OperazioneNonConsentitaException`; resta `IN_ATTESA_RICAMBI`|Superato|
|DOM-113|`SchedaRiparazioneTest` / `DaInRiparazioneT24T25` / `t24AggiornaSerialeRestaInRiparazione`|Nuovo seriale valido, poi seriale vuoto|Seriale aggiornato senza cambio di stato; `DatiNonValidiException` per quello vuoto|Superato|
|DOM-114|`SchedaRiparazioneTest` / `DaInRiparazioneT24T25` / `t25ChiudiRiparazioneNotificaIlCompletamento`|Chiusura della riparazione|Stato `RIPARATA`, notifica `RIPARAZIONE_COMPLETATA`|Superato|
|DOM-115|`SchedaRiparazioneTest` / `ConsegnaT26T28` / `t26RiparataSaldoMaxZeroTotaleMenoDieci`|Consegna con totali di 25,00, 10,00, 7,00, 10,00 e 10,01 € (parametrizzato, 5 casi)|Saldi `15.00`, `0.00`, `0.00`, `0.00`, `0.01`; scheda `CHIUSA` con data|Superato|
|DOM-116|`SchedaRiparazioneTest` / `ConsegnaT26T28` / `t27AnnullataSaldoZero`|Consegna dopo il rifiuto del preventivo|Pagamento `SALDO_FINALE` da `0.00`, scheda `CHIUSA`|Superato|
|DOM-117|`SchedaRiparazioneTest` / `ConsegnaT26T28` / `t27AnnullataSenzaPreventivoSaldoZero`|Consegna dopo la rinuncia, senza preventivo|Saldo `0.00`, scheda `CHIUSA`|Superato|
|DOM-118|`SchedaRiparazioneTest` / `ConsegnaT26T28` / `t28NonRiparabileRimborsoDiDieciEuro`|Consegna di una scheda `NON_RIPARABILE`|Pagamento `RIMBORSO` da `-10.00`, scheda `CHIUSA`|Superato|
|DOM-119|`SchedaRiparazioneTest` / `ConsegnaT26T28` / `laConsegnaNonEConsentitaNegliStatiNonConclusi`|Consegna in `IN_ATTESA_APPROVAZIONE`|`OperazioneNonConsentitaException` con lo stato attuale nel messaggio; nessun pagamento aggiunto|Superato|
|DOM-120|`SchedaRiparazioneTest` / `ConsegnaT26T28` / `t29UnaSchedaChiusaNonAccettaAltriEventi`|Consegna, avvio diagnosi e rinuncia su una scheda `CHIUSA`|`OperazioneNonConsentitaException`; restano due pagamenti|Superato|
|DOM-121|`SchedaRiparazioneTest` / `Osservatori` / `unOsservatoreRimossoNonRiceveNotifiche`|Invio del preventivo dopo la rimozione di uno dei due osservatori|Solo l'osservatore rimasto riceve `PREVENTIVO_INVIATO`|Superato|
|DOM-122|`SchedaRiparazioneTest` / `Osservatori` / `percorsoCompletoConLeTreNotifiche`|Una riparazione completa e una scheda non riparabile|Le tre notifiche nell'ordine previsto e sei stati attraversati fino a `CHIUSA`|Superato|
|DOM-123|`SchedaRiparazioneTest` / `leCollezioniEsposteNonSonoModificabili`|Tentativo di svuotare pagamenti, storico stati e storico schede|`UnsupportedOperationException`|Superato|
|DOM-124|`SchedaRiparazioneTest` / `ilCostoDiDiagnosiEDiDieciEuro`|Lettura del primo pagamento di una nuova scheda|Importo `10.00`|Superato|

#### StatoSchedaStateTest

Package `dominio`: 6 metodi, di cui 3 parametrizzati, 33 casi eseguiti. Controlla in modo sistematico quali delle 18 operazioni sono ammesse in ognuno dei 10 stati.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|DOM-125|`StatoSchedaStateTest` / `leOperazioniDiEventoSonoDiciotto`|Conteggio delle operazioni di evento della scheda|18 operazioni|Superato|
|DOM-126|`StatoSchedaStateTest` / `leOperazioniNonAmmesseSollevanoOperazioneNonConsentitaSenzaEffetti`|Per ognuno dei dieci stati, tutte le operazioni non ammesse (parametrizzato, 10 casi)|`OperazioneNonConsentitaException` con operazione e stato nel messaggio; stato, storico e pagamenti invariati|Superato|
|DOM-127|`StatoSchedaStateTest` / `ogniStatoConcretoRidefinisceSoloLeOperazioniAmmesse`|Per ognuno dei dieci stati, confronto tra metodi ridefiniti e operazioni ammesse (parametrizzato, 10 casi)|I due insiemi coincidono|Superato|
|DOM-128|`StatoSchedaStateTest` / `daStatoRicostruisceLOggettoStatoCorrispondente`|`daStato` per ognuno dei dieci valori di `StatoScheda` (parametrizzato, 10 casi)|Oggetto della classe di stato corrispondente|Superato|
|DOM-129|`StatoSchedaStateTest` / `daStatoRifiutaIlValoreNullo`|`daStato` con valore nullo|`NullPointerException`|Superato|
|DOM-130|`StatoSchedaStateTest` / `ilMessaggioIndicaOperazioneEStatoCorrente`|Eccezione costruita con stato `IN_DIAGNOSI` e operazione `consegna`|Il messaggio riporta operazione e stato|Superato|

#### ValidatoreTest

Package `dominio`: 21 metodi, di cui 14 parametrizzati, 74 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|DOM-131|`ValidatoreTest` / `validaObbligatorioAccettaUnValoreNonVuoto`|Campo con testo|Nessuna eccezione|Superato|
|DOM-132|`ValidatoreTest` / `validaObbligatorioRifiutaValoriNulliVuotiOSoloSpazi`|Valore nullo, vuoto, uno o più spazi, tabulazione (parametrizzato, 5 casi)|`DatiNonValidiException` con il nome del campo nel messaggio|Superato|
|DOM-133|`ValidatoreTest` / `validaCodiceFiscaleAccetta16CaratteriAlfanumerici`|Tre codici di 16 caratteri alfanumerici, in maiuscolo e in minuscolo (parametrizzato, 3 casi)|Nessuna eccezione|Superato|
|DOM-134|`ValidatoreTest` / `validaCodiceFiscaleRifiutaFormatiNonValidi`|Nullo, vuoto, 15 o 17 caratteri, trattino, spazio interno o iniziale (parametrizzato, 7 casi)|`DatiNonValidiException`|Superato|
|DOM-135|`ValidatoreTest` / `validaTelefonoAccettaCifreConEventualePiuIniziale`|Sole cifre, `+` iniziale, una sola cifra (parametrizzato, 3 casi)|Nessuna eccezione|Superato|
|DOM-136|`ValidatoreTest` / `validaTelefonoRifiutaFormatiNonValidi`|Nullo, vuoto, solo `+`, spazi, trattini, lettere, `+` interno o doppio (parametrizzato, 8 casi)|`DatiNonValidiException`|Superato|
|DOM-137|`ValidatoreTest` / `validaEmailAccettaIndirizziConChiocciolaEDominio`|Tre indirizzi validi, anche con `+` e sottodominio (parametrizzato, 3 casi)|Nessuna eccezione|Superato|
|DOM-138|`ValidatoreTest` / `validaEmailRifiutaFormatiNonValidi`|Nullo, vuoto e otto formati errati (senza `@`, senza dominio, con spazi, con punto finale...) (parametrizzato, 10 casi)|`DatiNonValidiException`|Superato|
|DOM-139|`ValidatoreTest` / `validaPrezzoUnitarioAccettaImportiPositiviConAlPiuDueDecimali`|`0.01`, `10`, `10.5`, `10.50`, `10.500` (parametrizzato, 5 casi)|Nessuna eccezione|Superato|
|DOM-140|`ValidatoreTest` / `validaPrezzoUnitarioRifiutaImportiNonPositiviOConPiuDiDueDecimali`|`0`, `0.00`, `-1.00`, `10.001` (parametrizzato, 4 casi)|`DatiNonValidiException`|Superato|
|DOM-141|`ValidatoreTest` / `validaPrezzoUnitarioRifiutaIlValoreNullo`|Prezzo nullo|`DatiNonValidiException`|Superato|
|DOM-142|`ValidatoreTest` / `validaCostoManodoperaAccettaImportiNonNegativiConAlPiuDueDecimali`|`0`, `0.00`, `5.00`, `35.9` (parametrizzato, 4 casi)|Nessuna eccezione|Superato|
|DOM-143|`ValidatoreTest` / `validaCostoManodoperaRifiutaImportiNegativiOConPiuDiDueDecimali`|`-0.01`, `-10`, `5.005` (parametrizzato, 3 casi)|`DatiNonValidiException`|Superato|
|DOM-144|`ValidatoreTest` / `validaCostoManodoperaRifiutaIlValoreNullo`|Costo nullo|`DatiNonValidiException`|Superato|
|DOM-145|`ValidatoreTest` / `validaIncrementoGiacenzaAccettaUnaQuantitaPositiva`|Incremento 1|Nessuna eccezione|Superato|
|DOM-146|`ValidatoreTest` / `validaIncrementoGiacenzaRifiutaQuantitaNonPositive`|Incrementi 0 e -1 (parametrizzato, 2 casi)|`DatiNonValidiException`|Superato|
|DOM-147|`ValidatoreTest` / `validaIncrementoGiacenzaRifiutaIlValoreNullo`|Incremento nullo|`DatiNonValidiException`|Superato|
|DOM-148|`ValidatoreTest` / `validaCoerenzaGiacenzaAccettaLeCombinazioniCoerenti`|Giacenza positiva con `DISPONIBILE`; giacenza 0 con le altre tre reperibilità (parametrizzato, 5 casi)|Nessuna eccezione|Superato|
|DOM-149|`ValidatoreTest` / `validaCoerenzaGiacenzaRifiutaLeCombinazioniIncoerenti`|Giacenza 0 e `DISPONIBILE`; giacenza 3 con le altre tre reperibilità; giacenza -1 (parametrizzato, 5 casi)|`DatiNonValidiException`|Superato|
|DOM-150|`ValidatoreTest` / `validaCoerenzaGiacenzaRifiutaValoriNulli`|Giacenza nulla; reperibilità nulla|`DatiNonValidiException`|Superato|
|DOM-151|`ValidatoreTest` / `validatoreNonEIstanziabile`|Chiamata del costruttore privato tramite reflection|`AssertionError`: la classe di utilità non si istanzia|Superato|

### 3.3 Strategy e Observer

#### CalcoloSaldoStrategyTest

Package `saldo`: 6 metodi, di cui 3 parametrizzati, 17 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|STR-001|`CalcoloSaldoStrategyTest` / `ilCostoDiDiagnosiEDiDieciEuro`|Lettura della costante `COSTO_DIAGNOSI`|`10.00`|Superato|
|STR-002|`CalcoloSaldoStrategyTest` / `riparazioneCompletataSaldoMaxZeroTotaleMenoDieci`|Totali `25.00`, `25`, `10.00`, `10.01`, `7.00`, `0.00`, `123.45` (parametrizzato, 7 casi)|Saldi `15.00`, `15.00`, `0.00`, `0.01`, `0.00`, `0.00`, `113.45`, sempre con due decimali|Superato|
|STR-003|`CalcoloSaldoStrategyTest` / `riparazioneCompletataRichiedeIlTotale`|Totale nullo per una riparazione completata|`NullPointerException`|Superato|
|STR-004|`CalcoloSaldoStrategyTest` / `schedaAnnullataSaldoZero`|Totale nullo, `0.00`, `25.00`, `7.00` per una scheda annullata (parametrizzato, 4 casi)|Saldo `0.00` in ogni caso|Superato|
|STR-005|`CalcoloSaldoStrategyTest` / `nonRiparabileRimborsoDiDieciEuro`|Totale nullo, `0.00`, `25.00` per una scheda non riparabile (parametrizzato, 3 casi)|Rimborso `-10.00` in ogni caso|Superato|
|STR-006|`CalcoloSaldoStrategyTest` / `leStrategieSonoIntercambiabili`|Le tre strategie usate tramite l'interfaccia con totale `40.00`|`30.00`, `0.00`, `-10.00`|Superato|

#### NotificaClienteObserverTest

Package `notifica`: 7 metodi, 7 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|OBS-001|`NotificaClienteObserverTest` / `ilLoggerAppartieneAlLoggerDedicatoAlleNotifiche`|Lettura del nome del logger dell'osservatore|Appartiene a `it.unibg.techrepair.notifica`|Superato|
|OBS-002|`NotificaClienteObserverTest` / `notificaInvioPreventivoConTotaleEDatiDelCliente`|Invio di un preventivo da 45,00 € per la scheda 42|Un solo messaggio `INFO` con evento, cliente, scheda, dispositivo, seriale e totale|Superato|
|OBS-003|`NotificaClienteObserverTest` / `notificaRicambioFuoriProduzioneConRimborso`|Evento `RICAMBIO_FUORI_PRODUZIONE`|Il messaggio indica il motivo e il rimborso di 10,00 EUR|Superato|
|OBS-004|`NotificaClienteObserverTest` / `notificaRiparazioneCompletata`|Evento `RIPARAZIONE_COMPLETATA`|Il messaggio indica che il dispositivo è pronto per il ritiro|Superato|
|OBS-005|`NotificaClienteObserverTest` / `unaSchedaNonAncoraSalvataNonMostraLIdentificativo`|Notifica per una scheda senza `idScheda`|Messaggio senza `n. null`|Superato|
|OBS-006|`NotificaClienteObserverTest` / `percorsoCompletoProduceLeTreNotifichePrevisteNellOrdine`|Una riparazione completa e una scheda non riparabile|Tre messaggi nell'ordine: preventivo inviato, riparazione completata, fuori produzione|Superato|
|OBS-007|`NotificaClienteObserverTest` / `schedaOEventoMancantiNonSollevanoEccezioni`|Scheda nulla; evento nullo|Nessuna eccezione, due eventi di log a livello `WARN`|Superato|

### 3.4 Persistenza e setup del database

#### DatabaseSetupTest

Package radice `it.unibg.techrepair`: 1 metodo, 1 caso eseguito.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|PER-001|`DatabaseSetupTest` / `sqliteInMemoryConnectionShouldWorkAndPreserveCents`|Connessione SQLite `:memory:`, scrittura e lettura di `10.00` come centesimi|Connessione aperta, importo riletto identico|Superato|

#### SqlitePersistenzaTest

Package `persistenza`: 14 metodi, 14 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|PER-002|`SqlitePersistenzaTest` / `databaseManagerShouldRejectInvalidPathsReopenMemoryAndInitializeSchema`|Otto percorsi non ammessi (assoluti, vuoti, con `..`, con spazi esterni); apertura e riapertura di `:memory:`|`IllegalArgumentException` per i percorsi; chiavi esterne attive, dieci tabelle create, schema ricreato alla riapertura|Superato|
|PER-003|`SqlitePersistenzaTest` / `databaseManagerShouldCreateParentDirectoriesForRelativeFilePath`|Database su file in una cartella relativa inesistente, chiuso e riaperto|Cartella e file creati; il cliente salvato si rilegge dopo la riapertura|Superato|
|PER-004|`SqlitePersistenzaTest` / `clienteAndDispositivoRepositoriesShouldPersistReloadAndEnforceUniqueConstraints`|Salvataggio di cliente, dispositivo e scheda; duplicati di codice fiscale e seriale|`PersistenzaException` sui duplicati; il dispositivo riletto risulta con scheda attiva|Superato|
|PER-005|`SqlitePersistenzaTest` / `ricambioRepositoryShouldSaveFindAndListOrderedWithExactCents`|Due ricambi salvati, riletti, elencati e poi uno rifornito|Prezzi esatti al centesimo, elenco ordinato per codice, giacenza e reperibilità aggiornate|Superato|
|PER-006|`SqlitePersistenzaTest` / `schedaRepositoryShouldPersistFullLifecycleReleaseRemovedImpegnatoAndUpdateSeriale`|Ciclo di vita completo con rimozione di un ricambio impegnato, ordine, nuovo seriale e consegna, con salvataggio e rilettura a ogni passo|Stati, giacenze, ordine, seriale e pagamenti corretti a ogni rilettura; saldo `160.00`; ricerche per stato, codice fiscale e seriale|Superato|
|PER-007|`SqlitePersistenzaTest` / `schedaRepositorySalvaShouldRollbackAtomicallyOnSqlFailure`|Salvataggio con seriale già usato da un altro dispositivo|`PersistenzaException` e rollback completo: stato, seriale e giacenza restano quelli precedenti|Superato|
|PER-008|`SqlitePersistenzaTest` / `ordineRepositorySalvaShouldUpdateExistingOrderAndPersistItems`|Ordine salvato, ricevuto e risalvato; ricerca di id inesistenti|Stato `RICEVUTO` con data; `null` per gli id inesistenti|Superato|
|PER-009|`SqlitePersistenzaTest` / `codiceFiscaleLookupAndUniquenessShouldBeCaseInsensitive`|Codice fiscale salvato in minuscolo e cercato in maiuscolo; duplicato con maiuscole diverse|Ricerca riuscita in entrambi i casi; duplicato rifiutato con `PersistenzaException`|Superato|
|PER-010|`SqlitePersistenzaTest` / `salvaSchedaShouldNotOverwriteConcurrentRifornimentoAndShouldReleaseOnAnnullataOnlyOnce`|Rifornimento a catalogo mentre una scheda è in memoria; rinuncia e consegna di una seconda scheda|Il rifornimento non viene sovrascritto; un solo rilascio (+1) per la scheda annullata|Superato|
|PER-011|`SqlitePersistenzaTest` / `rollbackOnNewEntitiesShouldKeepInMemoryIdsNullAndRejectCrossOwnerSerialeHijack`|Nuovo cliente e nuova scheda con il seriale di un altro proprietario|`PersistenzaException`; id in memoria ancora nulli, cliente non salvato, proprietario originale invariato|Superato|
|PER-012|`SqlitePersistenzaTest` / `trovaPerIdOnClosedSchedaShouldPreserveDispositivoHaSchedaAttiva`|Lettura di una scheda chiusa di un dispositivo che ha anche una scheda attiva|Storico completo del dispositivo e stessa istanza condivisa nei risultati|Superato|
|PER-013|`SqlitePersistenzaTest` / `directTransitionThroughAnnullataToChiusaShouldReleaseStockAndKeepPaymentIdStable`|Rinuncia e consegna eseguite in memoria prima di un unico salvataggio|Ricambio rilasciato (+1, `DISPONIBILE`); id del pagamento di diagnosi stabile|Superato|
|PER-014|`SqlitePersistenzaTest` / `concurrentLastItemEngagementShouldFailSecondSaveAndPreventDoubleAllocation`|Due schede impegnano in memoria la stessa ultima unità|Il secondo salvataggio fallisce con `PersistenzaException`; nessuna doppia assegnazione|Superato|
|PER-015|`SqlitePersistenzaTest` / `closingSchedaShouldNotOverwriteCatalogReperibilitaAndUnknownIdUpdateShouldFail`|Ricambio segnato `FUORI_PRODUZIONE` a catalogo prima della chiusura della scheda; aggiornamento di un cliente con id inesistente|La reperibilità a catalogo non viene sovrascritta; `PersistenzaException` per l'id inesistente|Superato|

### 3.5 Servizi e regressione

#### ClienteServiceTest

Package `servizi`: 9 metodi, 9 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|SRV-001|`ClienteServiceTest` / `costruttoreRifiutaRepositoryNulli`|Servizio creato con un repository nullo|`NullPointerException`|Superato|
|SRV-002|`ClienteServiceTest` / `registraClientePersisteEPermetteLaRicercaPerCodiceFiscale`|Registrazione e ricerca con codice fiscale in minuscolo|Cliente salvato e ritrovato con gli stessi dati|Superato|
|SRV-003|`ClienteServiceTest` / `cercaPerCodiceFiscaleRestituisceNullSeIlClienteNonEsiste`|Ricerca di un codice fiscale valido ma non registrato|`null` (la CLI propone la registrazione)|Superato|
|SRV-004|`ClienteServiceTest` / `cercaPerCodiceFiscaleRifiutaCodiciMalformati`|Codice nullo, vuoto o di 6 caratteri|`DatiNonValidiException`|Superato|
|SRV-005|`ClienteServiceTest` / `registraClienteRifiutaCodiceFiscaleDuplicato`|Secondo cliente con lo stesso codice fiscale in minuscolo|`DatiNonValidiException`; resta il cliente originale|Superato|
|SRV-006|`ClienteServiceTest` / `registraClienteRifiutaDatiNonValidiSenzaPersistere`|Nome vuoto, telefono con trattino, email senza `@`|`DatiNonValidiException`; nessun cliente salvato|Superato|
|SRV-007|`ClienteServiceTest` / `registraDispositivoPersisteECollegaAlCliente`|Registrazione di un dispositivo per un cliente esistente|Dispositivo salvato, riletto e collegato al proprietario|Superato|
|SRV-008|`ClienteServiceTest` / `registraDispositivoRifiutaSerialeDuplicato`|Stesso seriale registrato per un altro cliente|`DatiNonValidiException` con il seriale nel messaggio; proprietario invariato|Superato|
|SRV-009|`ClienteServiceTest` / `registraDispositivoRifiutaDatiMancanti`|Cliente nullo, seriale vuoto, marca nulla, modello vuoto|`DatiNonValidiException`; nessun dispositivo salvato|Superato|

#### MagazzinoServiceTest

Package `servizi`: 14 metodi, 14 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|SRV-010|`MagazzinoServiceTest` / `costruttoreRifiutaDipendenzeNulle`|Servizio creato con una dipendenza nulla|`NullPointerException`|Superato|
|SRV-011|`MagazzinoServiceTest` / `inserisciRicambioPersisteEConsultaInventarioOrdinaPerCodice`|Inserimento di due ricambi (uno con spazi nel codice), rifornimento e consultazione|Codice senza spazi, inventario ordinato per codice, prezzo `12.50`, giacenza 5|Superato|
|SRV-012|`MagazzinoServiceTest` / `inserisciRicambioRifiutaDuplicatiEDatiIncoerenti`|Codice duplicato, giacenza e reperibilità incoerenti, prezzo zero, qualità nulla, codice vuoto|`DatiNonValidiException` in tutti i casi; catalogo invariato|Superato|
|SRV-013|`MagazzinoServiceTest` / `rifornisciRicambioIncrementaGiacenzaERipristinaDisponibile`|Rifornimento di 4 unità di un ricambio esaurito|Giacenza 4, `DISPONIBILE`, prezzo invariato|Superato|
|SRV-014|`MagazzinoServiceTest` / `rifornisciRicambioRifiutaCodiceInesistenteEQuantitaNonPositiva`|Codice inesistente; quantità 0, -2 o nulla; codice nullo|`ElementoNonTrovatoException` o `DatiNonValidiException`; giacenza invariata|Superato|
|SRV-015|`MagazzinoServiceTest` / `rifornimentoIntermedioNonVieneSovrascrittoDalRilascioDellaScheda`|Rifornimento di 5 unità tra l'impegno e la rimozione di un ricambio|Giacenza finale 7: impegno, rifornimento e rilascio si sommano|Superato|
|SRV-016|`MagazzinoServiceTest` / `confermaRicambiOrdinabiliRiportaInDiagnosiEPersisteLaReperibilita`|Conferma dei ricambi di una scheda in verifica, poi seconda conferma|Scheda `IN_DIAGNOSI`, ricambio `ORDINABILE`, elenco delle verifiche vuoto; seconda conferma rifiutata|Superato|
|SRV-017|`MagazzinoServiceTest` / `confermaNonConsentitaSeLaSchedaNonEInVerifica`|Conferma su una scheda in diagnosi e su una inesistente|`OperazioneNonConsentitaException` e `ElementoNonTrovatoException`|Superato|
|SRV-018|`MagazzinoServiceTest` / `segnalaFuoriProduzioneRendeNonRiparabileERilasciaGliImpegnati`|Segnalazione di fuori produzione con un altro ricambio impegnato, poi consegna|Scheda `NON_RIPARABILE`, impegnato rilasciato una sola volta, notifica inviata, pagamento `RIMBORSO`|Superato|
|SRV-019|`MagazzinoServiceTest` / `segnalaFuoriProduzioneRifiutaRicambiNonValidiOStatoNonAmmesso`|Ricambio inesistente, non da ordinare, oppure scheda non più in verifica|Eccezione in ogni caso; stato e reperibilità invariati|Superato|
|SRV-020|`MagazzinoServiceTest` / `rinunciaDuranteLaVerificaAnnullaLaScheda`|Rinuncia del cliente mentre il magazzino verifica|Scheda `ANNULLATA`, nessuna scheda in verifica, ricambio ancora `DA_VERIFICARE`|Superato|
|SRV-021|`MagazzinoServiceTest` / `flussoCompletoOrdineRicezioneRiparazioneEConsegna`|Ordine, ricezione, riparazione e consegna; secondo ordine e seconda ricezione|Ordine `IN_CORSO` poi `RICEVUTO`, voce `IMPEGNATO`, giacenza libera 0, saldo `170.00`; i doppioni sono rifiutati|Superato|
|SRV-022|`MagazzinoServiceTest` / `emettiOrdineNonConsentitoFuoriDaInAttesaRicambi`|Ordine per una scheda in verifica, inesistente o con id nullo|Eccezione in ogni caso; nessun ordine salvato|Superato|
|SRV-023|`MagazzinoServiceTest` / `registraRicezioneOrdineSegnalaOrdiniInesistenti`|Ricezione di un ordine inesistente o con id nullo|`ElementoNonTrovatoException` e `DatiNonValidiException`|Superato|

#### PreventivoServiceTest

Package `servizi`: 23 metodi, 23 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|SRV-024|`PreventivoServiceTest` / `costruttoreRifiutaDipendenzeNulle`|Servizio creato con una dipendenza nulla|`NullPointerException`|Superato|
|SRV-025|`PreventivoServiceTest` / `impostaCostoManodoperaDaAccettataCreaLaBozzaEPortaInDiagnosi`|Manodopera di 35,50 € su una scheda appena accettata|Scheda `IN_DIAGNOSI` e bozza salvate sul database|Superato|
|SRV-026|`PreventivoServiceTest` / `impostaCostoManodoperaRifiutaImportiNonValidi`|Importo negativo, con tre decimali, nullo; scheda inesistente|Eccezione in ogni caso; scheda ancora `ACCETTATA`, senza preventivo|Superato|
|SRV-027|`PreventivoServiceTest` / `aggiungiRicambioDisponibileImpegnaUnaSolaUnita`|Aggiunta di un ricambio (giacenza 3), poi un altro salvataggio della scheda|Giacenza 2 dopo entrambi i salvataggi, voce `IMPEGNATO`|Superato|
|SRV-028|`PreventivoServiceTest` / `aggiungiUltimaUnitaPortaIlRicambioInDaVerificare`|Aggiunta dell'ultima unità|Giacenza 0 e `DA_VERIFICARE` sul database|Superato|
|SRV-029|`PreventivoServiceTest` / `aggiungiRicambioEsauritoCreaVoceDaOrdinareSenzaToccareLaGiacenza`|Aggiunta di un ricambio esaurito|Voce `DA_ORDINARE`, giacenza 0|Superato|
|SRV-030|`PreventivoServiceTest` / `aggiungiRicambioRifiutaDuplicatiCodiciInesistentiOVuoti`|Ricambio duplicato, codice inesistente, codice vuoto, scheda inesistente|Eccezione in ogni caso; una sola voce e giacenza invariata|Superato|
|SRV-031|`PreventivoServiceTest` / `rimuoviRicambioImpegnatoLoRilasciaUnaSolaVolta`|Rimozione di un ricambio impegnato, ripetuta due volte|Rilascio di una sola unità; seconda rimozione rifiutata|Superato|
|SRV-032|`PreventivoServiceTest` / `rimuoviRicambioDaOrdinareNonToccaLaGiacenza`|Rimozione di un ricambio da ordinare|Voce eliminata, giacenza ancora 0|Superato|
|SRV-033|`PreventivoServiceTest` / `rimuoviRicambioNonConsentitoFuoriDallaDiagnosi`|Rimozione da una scheda `ACCETTATA`; codice inesistente|`OperazioneNonConsentitaException` e `ElementoNonTrovatoException`|Superato|
|SRV-034|`PreventivoServiceTest` / `ricambioFuoriProduzioneRendeLaSchedaNonRiparabileERilasciaGliImpegnati`|Ricambio già `FUORI_PRODUZIONE` a catalogo aggiunto in diagnosi, poi consegna|Scheda `NON_RIPARABILE`, impegnato rilasciato una sola volta, notifica inviata, rimborso `-10.00`|Superato|
|SRV-035|`PreventivoServiceTest` / `richiediVerificaMagazzinoRichiedeVociDaOrdinare`|Verifica senza voci, con soli ricambi disponibili, poi con uno esaurito|Rifiutata nei primi due casi, poi `IN_VERIFICA_MAGAZZINO`|Superato|
|SRV-036|`PreventivoServiceTest` / `inviaPreventivoRifiutaPreventiviNonInviabili`|Invio senza preventivo, con manodopera zero, con ricambio non verificato|Eccezione in ogni caso; resta `IN_DIAGNOSI`, nessuna notifica|Superato|
|SRV-037|`PreventivoServiceTest` / `inviaPreventivoNotificaIlClienteEBloccaLaBozza`|Invio di un preventivo da 35,00 €, poi aggiunta di un ricambio e nuovo invio|`IN_ATTESA_APPROVAZIONE`, data di invio odierna, una notifica; operazioni successive rifiutate|Superato|
|SRV-038|`PreventivoServiceTest` / `approvaPreventivoSenzaVociDaOrdinarePortaInRiparazione`|Approvazione, poi seconda approvazione e rifiuto|`IN_RIPARAZIONE`, preventivo `APPROVATO` con data; operazioni successive rifiutate|Superato|
|SRV-039|`PreventivoServiceTest` / `rifiutaPreventivoAnnullaLaSchedaERilasciaUnaSolaVolta`|Rifiuto e successiva consegna|`ANNULLATA`, preventivo `RIFIUTATO`, un solo rilascio, saldo `0.00`|Superato|
|SRV-040|`PreventivoServiceTest` / `decisioneNonConsentitaPrimaDellInvio`|Approvazione, rifiuto e modifica di un preventivo non inviato|`OperazioneNonConsentitaException`|Superato|
|SRV-041|`PreventivoServiceTest` / `modificaPreventivoConRicambiDisponibiliReinviaIlPreventivo`|Sostituzione di un ricambio con uno disponibile e nuova manodopera|Preventivo reinviato, vecchio ricambio rilasciato e nuovo impegnato una sola volta, seconda notifica|Superato|
|SRV-042|`PreventivoServiceTest` / `modificaPreventivoSoloManodoperaConInsiemiNulli`|Modifica della sola manodopera|Costo aggiornato, preventivo `INVIATO`, giacenze invariate|Superato|
|SRV-043|`PreventivoServiceTest` / `modificaPreventivoConRicambioEsauritoTornaInVerificaMagazzino`|Aggiunta di un ricambio esaurito a un preventivo inviato|`IN_VERIFICA_MAGAZZINO`, preventivo in `BOZZA` con due voci|Superato|
|SRV-044|`PreventivoServiceTest` / `modificaPreventivoConRicambioFuoriProduzioneRendeNonRiparabile`|Aggiunta di un ricambio `FUORI_PRODUZIONE` a un preventivo inviato|`NON_RIPARABILE`, impegnato rilasciato, notifica `RICAMBIO_FUORI_PRODUZIONE`|Superato|
|SRV-045|`PreventivoServiceTest` / `modificaPreventivoNonValidaNonAlteraNullaSuDatabase`|Codice inesistente, preventivo svuotato, ricambio già presente, manodopera negativa|Eccezione in ogni caso; stato, costo e giacenze invariati sul database|Superato|
|SRV-046|`PreventivoServiceTest` / `rinunciaInDiagnosiRilasciaIRicambiImpegnati`|Rinuncia in diagnosi con un ricambio impegnato|Scheda `ANNULLATA`, giacenza ripristinata a 3|Superato|

#### SchedaServiceTest

Package `servizi`: 17 metodi, 17 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|SRV-047|`SchedaServiceTest` / `costruttoreRifiutaDipendenzeNulle`|Servizio creato con una dipendenza nulla|`NullPointerException`|Superato|
|SRV-048|`SchedaServiceTest` / `apriSchedaCreaSchedaAccettataConAnticipoEPersiste`|Apertura di una scheda per un dispositivo registrato|Scheda `ACCETTATA` con id e data odierna, pagamento `DIAGNOSI_INIZIALE` da `10.00` salvato|Superato|
|SRV-049|`SchedaServiceTest` / `generaRicevutaIngressoRiportaSchedaClienteDispositivoEAnticipo`|Ricevuta di una scheda esistente e di una inesistente|La ricevuta contiene numero scheda, cliente, codice fiscale, dispositivo, seriale, guasto e 10,00 EUR; `ElementoNonTrovatoException` nel secondo caso|Superato|
|SRV-050|`SchedaServiceTest` / `apriSchedaRifiutaSecondaSchedaAttivaAncheConIstanzeDiverseDelDispositivo`|Seconda scheda con la stessa istanza, con una ricaricata e con una caricata prima dell'apertura|`OperazioneNonConsentitaException` in tutti i casi; una sola scheda salvata|Superato|
|SRV-051|`SchedaServiceTest` / `apriSchedaConsenteUnaNuovaSchedaDopoLaChiusura`|Nuova scheda dopo rinuncia e consegna|Due schede nello storico: `CHIUSA` e `ACCETTATA`|Superato|
|SRV-052|`SchedaServiceTest` / `apriSchedaRifiutaDatiMancanti`|Dispositivo nullo; guasto vuoto o nullo|`DatiNonValidiException`; nessuna scheda salvata|Superato|
|SRV-053|`SchedaServiceTest` / `cercaPerIdSegnalaIdMancanteOInesistente`|Id nullo; id 42 inesistente per ricerca, diagnosi e consegna|`DatiNonValidiException` e `ElementoNonTrovatoException`|Superato|
|SRV-054|`SchedaServiceTest` / `avviaERegistraDiagnosiVengonoPersistite`|Avvio e registrazione della diagnosi|`IN_DIAGNOSI`, diagnosi e due cambi di stato salvati|Superato|
|SRV-055|`SchedaServiceTest` / `diagnosiNonConsentitaONonValidaNonModificaLaScheda`|Diagnosi prima dell'avvio, secondo avvio, diagnosi vuota|Eccezione in ogni caso; nessuna diagnosi salvata|Superato|
|SRV-056|`SchedaServiceTest` / `rinunciaEConsegnaChiudonoLaSchedaSenzaSaldo`|Rinuncia, consegna, poi seconda consegna e seconda rinuncia|Saldo `0.00`, scheda `CHIUSA` con data odierna; operazioni successive rifiutate|Superato|
|SRV-057|`SchedaServiceTest` / `consegnaNonConsentitaPrimaDellaRiparazione`|Consegna e chiusura riparazione su una scheda `ACCETTATA`|`OperazioneNonConsentitaException`; stato e pagamenti invariati|Superato|
|SRV-058|`SchedaServiceTest` / `flussoCompletoRiparazioneNotificheESaldo`|Riparazione completa con manodopera di 50,00 € e ricambio di 40,00 €|Saldo `80.00`, scheda `CHIUSA`, una sola unità scalata, due notifiche|Superato|
|SRV-059|`SchedaServiceTest` / `osservatoreRiagganciatoDopoIlRiavvioDelServizio`|Chiusura della riparazione con un nuovo `SchedaService` sullo stesso repository|La notifica arriva al nuovo osservatore e non al precedente|Superato|
|SRV-060|`SchedaServiceTest` / `aggiornaSerialeInRiparazioneAggiornaIlDispositivo`|Nuovo seriale durante la riparazione|Dispositivo ritrovato solo con il nuovo seriale, stato invariato|Superato|
|SRV-061|`SchedaServiceTest` / `aggiornaSerialeRifiutaSerialeEsistenteVuotoOStatoNonAmmesso`|Aggiornamento in diagnosi; seriale già registrato; seriale vuoto|Eccezione in ogni caso; seriale originale invariato|Superato|
|SRV-062|`SchedaServiceTest` / `ricercheRestituisconoSchedeConOsservatoreAgganciato`|Ricerche per codice fiscale, seriale e stato, con e senza risultati|Risultati corretti o lista vuota; le schede restituite notificano l'osservatore|Superato|
|SRV-063|`SchedaServiceTest` / `ricercheRifiutanoCriteriMancanti`|Stato nullo, codice fiscale vuoto, seriale nullo|`DatiNonValidiException`|Superato|

#### RegressioneAuditTest

Package `servizi`: 8 metodi, 8 casi eseguiti. Ogni metodo riproduce un difetto trovato nell'audit del codice: i difetti sono descritti nel §7.1.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|REG-001|`RegressioneAuditTest` / `modificaPreventivoRifiutaStessoRicambioInAggiunteERimozioniEPreservaGiacenze`|Stesso ricambio sia tra le aggiunte sia tra le rimozioni, poi rifiuto|`DatiNonValidiException`; stato e giacenza invariati; il rifiuto rilascia una sola unità|Superato|
|REG-002|`RegressioneAuditTest` / `ricambioDaOrdinareRifornitoNonBloccaInvioOModificaPreventivo`|Ricambio da ordinare rifornito prima della conferma del magazzino|Invio, modifica e approvazione riescono; il ricambio viene impegnato all'invio (giacenza da 3 a 2) e la scheda passa direttamente a `IN_RIPARAZIONE`|Superato|
|REG-003|`RegressioneAuditTest` / `confermaOrdinabiliNonResuscitaFuoriProduzioneEBloccaApprovazioneEOrdine`|Due schede in verifica sullo stesso ricambio: la prima lo segnala fuori produzione, la seconda prova a confermarlo|`OperazioneNonConsentitaException`; il ricambio resta `FUORI_PRODUZIONE`|Superato|
|REG-004|`RegressioneAuditTest` / `rinunciaInVerificaMagazzinoNonSovrascriveReperibilitaSuDb`|Rinuncia su una scheda dopo che un'altra ha segnalato il ricambio fuori produzione|La reperibilità sul database resta `FUORI_PRODUZIONE`|Superato|
|REG-005|`RegressioneAuditTest` / `notificheNonVengonoInviateSeIlSalvataggioSuDbFallisce`|Chiusura della riparazione con un errore di salvataggio simulato, poi riuscita|Nessuna notifica nel primo caso, una nel secondo|Superato|
|REG-006|`RegressioneAuditTest` / `apriSchedaBloccaSecondaSchedaAttivaAncheConNuovaIstanzaDispositivoEDaTrovaPerStato`|Seconda scheda con una nuova istanza del dispositivo senza id; ricerca delle schede chiuse|`OperazioneNonConsentitaException`; il dispositivo della scheda chiusa risulta con scheda attiva|Superato|
|REG-007|`RegressioneAuditTest` / `validazioniDominioOverflowSegniDateEOrdineIncoerente`|Overflow di giacenza e importo, segno dei pagamenti, totale negativo, decisione precedente all'invio, doppio rilascio, ordine con ricambio nullo, modifica con ricambio fuori produzione|Ogni valore incoerente è rifiutato; il rilascio è idempotente; le voci restano nello storico del preventivo|Superato|
|REG-008|`RegressioneAuditTest` / `databaseManagerRifiutaUriFileENormalizzaPercorsoENormalizzazioneServizi`|URI `file:`, parametri `?mode`, `:resource:`; percorso con `..` interno; dati con spazi esterni|`IllegalArgumentException` per gli URI; percorso normalizzato; codice fiscale in maiuscolo e campi senza spazi esterni|Superato|

### 3.6 CLI ed end-to-end

#### ConsoleIOTest

Package `cli`: 9 metodi, 9 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|CLI-001|`ConsoleIOTest` / `leggiRigaDovrebbeTrimmareEGestireEof`|Riga con spazi esterni, poi fine dell'input|Testo senza spazi esterni, poi `null`; prompt stampato|Superato|
|CLI-002|`ConsoleIOTest` / `leggiInteroDovrebbeParsareValidareEGestireEof`|`42`, `abc`, fine dell'input|42, `DatiNonValidiException`, `null`|Superato|
|CLI-003|`ConsoleIOTest` / `leggiImportoDovrebbeAccettareVirgolaEPuntoERifiutareTestoNonNumerico`|`25,50`, `10.00`, `nonvalido`, fine dell'input|Importi letti con entrambi i separatori, `DatiNonValidiException`, `null`|Superato|
|CLI-004|`ConsoleIOTest` / `leggiImportoOpzionaleDovrebbeGestireRigaVuotaValoreEdEof`|Riga vuota, `15,25`, `err`, fine dell'input|`null`, `15.25`, `DatiNonValidiException`, `null`|Superato|
|CLI-005|`ConsoleIOTest` / `leggiCodiciOpzionaliDovrebbeParsareElencoSeparatoDaVirgolaEVuoto`|Elenco di codici con spazi, voci vuote e duplicati; riga vuota; fine dell'input|Insieme `R1`, `R2`, poi insiemi vuoti|Superato|
|CLI-006|`ConsoleIOTest` / `leggiEnumDovrebbeRisolverePerIndicePerNomeERifiutareValoriNonValidi`|Scelta per numero, per nome in minuscolo, `0`, `99`, nome inesistente|Valori corretti nei primi due casi, `DatiNonValidiException` negli altri, `null` a fine input|Superato|
|CLI-007|`ConsoleIOTest` / `formattaImportoDovrebbeFormattareConVirgolaEGestireNull`|Importo nullo, `125.5`, `-10.00`|`0,00 EUR`, `125,50 EUR`, `-10,00 EUR`|Superato|
|CLI-008|`ConsoleIOTest` / `stampaElencoEDettaglioSchedaERicambioDovrebberoScrivereOutputAtteso`|Stampa di elenco vuoto, elenco con una scheda, dettaglio scheda e ricambio|L'output contiene i testi attesi, compreso `Nessuna scheda trovata.`|Superato|
|CLI-009|`ConsoleIOTest` / `costruttoreDovrebbeRifiutareArgomentiNulli`|Scanner o stream di output nulli|`NullPointerException`|Superato|

#### MenuPrincipaleTest

Package `cli`: 3 metodi, 3 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|CLI-010|`MenuPrincipaleTest` / `dovrebbeNavigareTraMenuTecnicoMagazzinoEUscita`|Scelta non valida, menu Tecnico, menu Magazzino, uscita|Messaggio di errore, entrambi i menu mostrati senza password, `Chiusura Tech Repair.`|Superato|
|CLI-011|`MenuPrincipaleTest` / `dovrebbeTerminareSenzaErroriSuFineStreamInattesa`|Input vuoto|Menu mostrato e uscita senza errori|Superato|
|CLI-012|`MenuPrincipaleTest` / `costruttoreDovrebbeRifiutareStreamNulli`|Scanner o stream di output nulli|`NullPointerException`|Superato|

#### MenuTecnicoTest

Package `cli`: 5 metodi, 5 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|CLI-013|`MenuTecnicoTest` / `dovrebbeGestireAccettazioneNuovoClienteClienteEsistenteEdErrori`|Accettazione di un nuovo cliente; dispositivo fuori elenco; dispositivo con scheda attiva; secondo dispositivo|Due schede create, messaggi `Errore:` per i casi non validi, menu ancora utilizzabile|Superato|
|CLI-014|`MenuTecnicoTest` / `dovrebbeCoprireOperazioniDiagnosiPreventivoAggiuntaRimozioneModificaERifiuto`|Id non numerico e inesistente; diagnosi, ricambi, invio, due modifiche e rifiuto|Totali 50,50 e 110,50 EUR mostrati, scheda `ANNULLATA`, errori segnalati a console|Superato|
|CLI-015|`MenuTecnicoTest` / `dovrebbeCoprireRiparazioneConsegnaRistampaRicevutaEConsultazione`|Nuovo seriale, ricevuta, chiusura, consegna, chiusura ripetuta; ricerche per id, codice fiscale, seriale e stato|Scheda `CHIUSA`, saldo di 40,00 EUR, storico e pagamenti mostrati, `Nessuna scheda trovata.` ed errore per lo stato inesistente|Superato|
|CLI-016|`MenuTecnicoTest` / `dovrebbeConsultareInventarioEAnnullareModificaVuotaOSuEof`|Consultazione dell'inventario; modifica vuota; modifica interrotta dalla fine dell'input|Inventario mostrato; nessuna modifica eseguita, giacenze invariate|Superato|
|CLI-017|`MenuTecnicoTest` / `dovrebbeTerminarePulitamenteSuEofDuranteAccettazione`|Fine dell'input durante la registrazione del cliente|Uscita senza errori, nessuna scheda creata|Superato|

#### MenuMagazzinoTest

Package `cli`: 5 metodi, 5 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|CLI-018|`MenuMagazzinoTest` / `dovrebbeGestireCatalogoRifornimentoInventarioEdErrori`|Inserimento di due ricambi, codice duplicato, rifornimento valido e di un codice inesistente, consultazione dell'inventario|Due ricambi a catalogo, giacenza 5 dopo il rifornimento, messaggi di errore per i casi non validi|Superato|
|CLI-019|`MenuMagazzinoTest` / `dovrebbeGestireVerificaReperibilitaVuotaAnnullataSceltaNonValidaEOk`|Verifica senza schede, annullata, con scelta non valida, poi confermata|Messaggi corretti; scheda di nuovo `IN_DIAGNOSI` dopo la conferma|Superato|
|CLI-020|`MenuMagazzinoTest` / `dovrebbeSegnalareRicambioFuoriProduzioneEGestireOrdini`|Ordine per scheda inesistente, ricezione di ordine inesistente, segnalazione di fuori produzione|Errori segnalati; scheda `NON_RIPARABILE`|Superato|
|CLI-021|`MenuMagazzinoTest` / `dovrebbeVisualizzareOrdineAssociatoETerminareSuEof`|Emissione e ricezione di un ordine, poi fine dell'input|Ordine mostrato come `IN_CORSO`, ricezione registrata, scheda `IN_RIPARAZIONE`, uscita senza errori|Superato|
|CLI-022|`MenuMagazzinoTest` / `dovrebbeRifiutareIdNonInVerificaEConsultareSchedeEGestireOverflow`|Id non in verifica, prezzo `1e20`, rifornimento oltre il limite degli interi, consultazione di una scheda|Tre messaggi di errore, giacenza invariata, dettaglio e storico della scheda mostrati|Superato|

#### CliFlussiEndToEndTest

Package `cli`: 5 metodi, 5 casi eseguiti. Ogni test esegue un percorso completo solo tramite i menu dei due ruoli. I primi quattro corrispondono agli scenari S1 – S4 del Documento 3 (Parte A, §A.3).

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|E2E-001|`CliFlussiEndToEndTest` / `flussoCompletoRiparazioneConRicambioDisponibileESaldoFinale`|Scenario S1 da console: catalogo, accettazione, diagnosi, preventivo da 130,00 €, approvazione, nuovo seriale, riparazione, consegna|Scheda `CHIUSA`, saldo di 120,00 EUR, giacenza da 2 a 1, dettaglio consultabile|Superato|
|E2E-002|`CliFlussiEndToEndTest` / `flussoCompletoConRicambioEsauritoVerificaOrdineERicezione`|Scenario S2 da console: ricambio esaurito, verifica, approvazione, ordine, ricezione, consegna|Scheda `CHIUSA`, ordine `RICEVUTO` con data, saldo di 60,00 EUR|Superato|
|E2E-003|`CliFlussiEndToEndTest` / `flussoConRicambioFuoriProduzioneERimborsoCaparra`|Scenario S4 da console: ricambio segnalato fuori produzione durante la verifica|Scheda `CHIUSA`, pagamento `RIMBORSO` di -10,00 EUR|Superato|
|E2E-004|`CliFlussiEndToEndTest` / `flussoConRifiutoPreventivoConsegnaZeroERilascioScorta`|Scenario S3 da console: preventivo inviato, modificato nella manodopera e rifiutato|Scheda `CHIUSA`, saldo di 0,00 EUR, giacenza ripristinata a 1|Superato|
|E2E-005|`CliFlussiEndToEndTest` / `flussoConRinunciaInDiagnosiERiaccettazioneStessoDispositivo`|Rinuncia in diagnosi, consegna e nuova accettazione dello stesso dispositivo|Prima scheda `CHIUSA` con saldo di 0,00 EUR, seconda `ACCETTATA` sullo stesso seriale|Superato|

### 3.7 App e architettura

#### AppTest

Package `app`: 6 metodi, 6 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|APP-001|`AppTest` / `log4jShouldBeConfiguredAtInfoLevel`|Lettura dei logger di `App` e `NotificaClienteObserver`|Livello `INFO` abilitato per entrambi|Superato|
|APP-002|`AppTest` / `appMainShouldRunWithoutErrors`|`App.main` con input simulato: menu Tecnico, menu Magazzino, uscita|Nessuna eccezione; i tre menu e il messaggio di chiusura nell'output|Superato|
|APP-003|`AppTest` / `creaApplicazioneSoloDbPathShouldWireAllComponents`|`creaApplicazione(":memory:")`|Database, quattro servizi e menu principale presenti|Superato|
|APP-004|`AppTest` / `defaultDbPathShouldBeRelative`|Lettura di `App.DEFAULT_DB_PATH`|Percorso non vuoto e relativo|Superato|
|APP-005|`AppTest` / `creaApplicazioneShouldWireAllComponentsAndCloseCleanly`|`creaApplicazione` con database in memoria, scanner e stream di output|Tutti i componenti presenti, chiusura senza errori|Superato|
|APP-006|`AppTest` / `mainLog4j2ConfigShouldIsolateConsoleToNotificaLoggerWithRelativePath`|Lettura di `log4j2.xml` delle risorse principali|File di log con percorso relativo; il logger `it.unibg.techrepair.notifica` scrive su console e file; il root logger scrive solo su file|Superato|

#### VerificaCicliPackageTest

Package `architettura`: 3 metodi, 3 casi eseguiti.

|ID|Classe / Metodo di test|Scenario / Input|Esito atteso|Esito|
|-|-|-|-|-|
|ARC-001|`VerificaCicliPackageTest` / `mainPackagesShouldBeAcyclicAndRespectLayerBoundaries`|Grafo dei package ricavato dagli `import` di `src/main/java`|Nessun ciclo e solo le dipendenze ammesse dal Documento 4 (§3.3.1)|Superato|
|ARC-002|`VerificaCicliPackageTest` / `mainSourcesShouldNotUseWildcardImports`|Ricerca di `import` con `*` in `src/main/java`|Nessuna occorrenza|Superato|
|ARC-003|`VerificaCicliPackageTest` / `systemIoShouldBeRestrictedToCliPackage`|Ricerca di `System.out`, `System.in` e `System.err` fuori da `cli`|Nessuna occorrenza|Superato|

## 4. Tracciabilità con il Documento 3

Le tabelle collegano requisiti e flussi ai casi di test del capitolo 3. Per ogni requisito si citano i test più significativi, non tutti quelli che lo toccano.

### 4.1 Requisiti funzionali

|Requisito|Contenuto|Casi di test|
|-|-|-|
|RF-01|Ricerca e registrazione di cliente e dispositivo|`ClienteServiceTest`: `registraClientePersisteEPermetteLaRicercaPerCodiceFiscale` (SRV-002), `cercaPerCodiceFiscaleRestituisceNullSeIlClienteNonEsiste` (SRV-003), `registraDispositivoPersisteECollegaAlCliente` (SRV-007)<br>`EntitaTest`: `clienteMemorizzaIDatiAnagrafici` (DOM-001), `dispositivoSiCollegaAlProprietario` (DOM-003)<br>`MenuTecnicoTest`: `dovrebbeGestireAccettazioneNuovoClienteClienteEsistenteEdErrori` (CLI-013)|
|RF-02|Creazione della scheda, una sola scheda attiva per dispositivo|`SchedaServiceTest`: `apriSchedaCreaSchedaAccettataConAnticipoEPersiste` (SRV-048), `apriSchedaRifiutaSecondaSchedaAttivaAncheConIstanzeDiverseDelDispositivo` (SRV-050), `apriSchedaConsenteUnaNuovaSchedaDopoLaChiusura` (SRV-051)<br>`SchedaRiparazioneTest`: `creaLaSchedaInAccettataConIlPagamentoDiDiagnosi` (DOM-071), `rifiutaUnaSecondaSchedaAttivaSulloStessoDispositivo` (DOM-072)<br>`RegressioneAuditTest`: `apriSchedaBloccaSecondaSchedaAttivaAncheConNuovaIstanzaDispositivoEDaTrovaPerStato` (REG-006)|
|RF-03|Pagamento anticipato di 10 € e ricevuta di ingresso|`SchedaServiceTest`: `apriSchedaCreaSchedaAccettataConAnticipoEPersiste` (SRV-048), `generaRicevutaIngressoRiportaSchedaClienteDispositivoEAnticipo` (SRV-049)<br>`SchedaRiparazioneTest`: `creaLaSchedaInAccettataConIlPagamentoDiDiagnosi` (DOM-071), `ilCostoDiDiagnosiEDiDieciEuro` (DOM-124)<br>`CalcoloSaldoStrategyTest`: `ilCostoDiDiagnosiEDiDieciEuro` (STR-001)|
|RF-04|Registrazione della diagnosi|`SchedaServiceTest`: `avviaERegistraDiagnosiVengonoPersistite` (SRV-054), `diagnosiNonConsentitaONonValidaNonModificaLaScheda` (SRV-055)<br>`SchedaRiparazioneTest`: `t2AvviaDiagnosi` (DOM-075), `t5RegistraDiagnosiRestaInDiagnosi` (DOM-081)|
|RF-05|Preventivo in bozza, totale e modifica prima dell'approvazione|`PreventivoTest`: `nuovoPreventivoEInBozzaSenzaVociEConManodoperaZero` (DOM-013), `calcolaTotaleSommaManodoperaEPrezziDelleVoci` (DOM-022)<br>`SchedaRiparazioneTest`: `t3ImpostaCostoManodoperaCreaLaBozzaEPrendeInCarico` (DOM-076), `t15ModificaConRicambiDisponibiliReinviaENotificaDiNuovo` (DOM-099), `t15CambioQualitaDaOriginaleACompatibile` (DOM-101), `t16ModificaConRicambioEsauritoRetrocedeInVerificaMagazzino` (DOM-102), `t17ModificaConRicambioFuoriProduzioneRilasciaTuttiGliImpegnati` (DOM-103)<br>`PreventivoServiceTest`: `impostaCostoManodoperaDaAccettataCreaLaBozzaEPortaInDiagnosi` (SRV-025), `modificaPreventivoConRicambiDisponibiliReinviaIlPreventivo` (SRV-041), `modificaPreventivoConRicambioEsauritoTornaInVerificaMagazzino` (SRV-043), `modificaPreventivoConRicambioFuoriProduzioneRendeNonRiparabile` (SRV-044)|
|RF-06|Invio del preventivo e notifica, anche dopo una modifica|`PreventivoTest`: `isInviabileConSolaManodoperaPositiva` (DOM-023), `isInviabileSoloQuandoIRicambiDaOrdinareSonoOrdinabili` (DOM-025), `inviaPortaInInviatoConData` (DOM-026)<br>`PreventivoServiceTest`: `inviaPreventivoNotificaIlClienteEBloccaLaBozza` (SRV-037), `inviaPreventivoRifiutaPreventiviNonInviabili` (SRV-036)<br>`SchedaRiparazioneTest`: `t10InviaPreventivoNotificaEPortaInAttesaDiApprovazione` (DOM-090), `t10GuardiaIsInviabileLasciaLaSchedaInDiagnosi` (DOM-092)<br>`NotificaClienteObserverTest`: `notificaInvioPreventivoConTotaleEDatiDelCliente` (OBS-002)|
|RF-07|Decisione del cliente con data|`PreventivoTest`: `approvaERegistraLaDataDellaDecisione` (DOM-031), `rifiutaERegistraLaDataDellaDecisione` (DOM-032), `laDecisioneRichiedeUnPreventivoInviato` (DOM-033)<br>`PreventivoServiceTest`: `approvaPreventivoSenzaVociDaOrdinarePortaInRiparazione` (SRV-038), `rifiutaPreventivoAnnullaLaSchedaERilasciaUnaSolaVolta` (SRV-039), `decisioneNonConsentitaPrimaDellInvio` (SRV-040)|
|RF-08|Blocco dopo l'approvazione; riparazione solo dopo approvazione e arrivo dei ricambi|`PreventivoTest`: `unPreventivoApprovatoEBloccato` (DOM-034)<br>`SchedaRiparazioneTest`: `dopoLApprovazioneIlPreventivoNonSiModificaNeSiAnnulla` (DOM-108), `t20ApprovazioneSenzaRicambiDaOrdinarePassaInRiparazione` (DOM-106), `t21ApprovazioneConRicambiDaOrdinarePassaInAttesaRicambi` (DOM-107), `t23RicezioneSenzaOrdineNonEConsentita` (DOM-112)<br>`StatoSchedaStateTest`: `leOperazioniNonAmmesseSollevanoOperazioneNonConsentitaSenzaEffetti` (DOM-126)|
|RF-09|Impegno (-1) e rilascio (+1) dei ricambi, richiesta di verifica|`PreventivoTest`: `aggiungiVoceImpegnaUnRicambioDisponibile` (DOM-015), `aggiungiVoceMarcaDaOrdinareUnRicambioEsauritoSenzaToccareLaGiacenza` (DOM-016), `rimuoviVoceRilasciaSoloIRicambiImpegnati` (DOM-019)<br>`RicambioTest`: `impegnaPortaADaVerificareQuandoLaGiacenzaScendeAZero` (DOM-044), `rilasciaIncrementaLaGiacenzaERiportaADisponibile` (DOM-046)<br>`PreventivoServiceTest`: `aggiungiRicambioDisponibileImpegnaUnaSolaUnita` (SRV-027), `aggiungiUltimaUnitaPortaIlRicambioInDaVerificare` (SRV-028), `rimuoviRicambioImpegnatoLoRilasciaUnaSolaVolta` (SRV-031), `richiediVerificaMagazzinoRichiedeVociDaOrdinare` (SRV-035)<br>`SqlitePersistenzaTest`: `concurrentLastItemEngagementShouldFailSecondSaveAndPreventDoubleAllocation` (PER-014)|
|RF-10|Verifica della reperibilità da parte del magazzino|`MagazzinoServiceTest`: `confermaRicambiOrdinabiliRiportaInDiagnosiEPersisteLaReperibilita` (SRV-016), `confermaNonConsentitaSeLaSchedaNonEInVerifica` (SRV-017), `segnalaFuoriProduzioneRendeNonRiparabileERilasciaGliImpegnati` (SRV-018)<br>`SchedaRiparazioneTest`: `t7RichiediVerificaMagazzinoConRicambiDaOrdinare` (DOM-087), `t8ConfermaRicambiOrdinabiliTornaInDiagnosiProntaPerLInvio` (DOM-094)<br>`MenuMagazzinoTest`: `dovrebbeGestireVerificaReperibilitaVuotaAnnullataSceltaNonValidaEOk` (CLI-019)|
|RF-11|Ordine di acquisto, ricezione e assegnazione alla scheda|`MagazzinoServiceTest`: `flussoCompletoOrdineRicezioneRiparazioneEConsegna` (SRV-021), `emettiOrdineNonConsentitoFuoriDaInAttesaRicambi` (SRV-022), `registraRicezioneOrdineSegnalaOrdiniInesistenti` (SRV-023)<br>`SchedaRiparazioneTest`: `t22RegistraOrdineRestaInAttesaRicambi` (DOM-109), `t23RicezioneAssegnaIRicambiSenzaToccareLaGiacenzaEPassaInRiparazione` (DOM-111)<br>`PreventivoTest`: `assegnaRicambiOrdinatiPortaLeVociAImpegnatoSenzaToccareLaGiacenza` (DOM-036)<br>`CliFlussiEndToEndTest`: `flussoCompletoConRicambioEsauritoVerificaOrdineERicezione` (E2E-002)|
|RF-12|Chiusura della riparazione, nuovo seriale, notifica|`SchedaRiparazioneTest`: `t24AggiornaSerialeRestaInRiparazione` (DOM-113), `t25ChiudiRiparazioneNotificaIlCompletamento` (DOM-114)<br>`SchedaServiceTest`: `aggiornaSerialeInRiparazioneAggiornaIlDispositivo` (SRV-060), `flussoCompletoRiparazioneNotificheESaldo` (SRV-058)<br>`NotificaClienteObserverTest`: `notificaRiparazioneCompletata` (OBS-004)|
|RF-13|Consegna solo da `RIPARATA`, `ANNULLATA` o `NON_RIPARABILE`|`StatoSchedaStateTest`: `leOperazioniNonAmmesseSollevanoOperazioneNonConsentitaSenzaEffetti` (DOM-126)<br>`SchedaRiparazioneTest`: `laConsegnaNonEConsentitaNegliStatiNonConclusi` (DOM-119), `t26RiparataSaldoMaxZeroTotaleMenoDieci` (DOM-115), `t27AnnullataSaldoZero` (DOM-116), `t28NonRiparabileRimborsoDiDieciEuro` (DOM-118)<br>`SchedaServiceTest`: `consegnaNonConsentitaPrimaDellaRiparazione` (SRV-057)|
|RF-14|Saldo o rimborso con data, chiusura della scheda|`CalcoloSaldoStrategyTest`: `riparazioneCompletataSaldoMaxZeroTotaleMenoDieci` (STR-002), `schedaAnnullataSaldoZero` (STR-004), `nonRiparabileRimborsoDiDieciEuro` (STR-005)<br>`SchedaRiparazioneTest`: `t26RiparataSaldoMaxZeroTotaleMenoDieci` (DOM-115), `t27AnnullataSaldoZero` (DOM-116), `t28NonRiparabileRimborsoDiDieciEuro` (DOM-118)<br>`SchedaServiceTest`: `flussoCompletoRiparazioneNotificheESaldo` (SRV-058), `rinunciaEConsegnaChiudonoLaSchedaSenzaSaldo` (SRV-056)<br>`CliFlussiEndToEndTest`: `flussoCompletoRiparazioneConRicambioDisponibileESaldoFinale` (E2E-001)|
|RF-15|Rifiuto o rinuncia: scheda annullata e ricambi rilasciati|`SchedaRiparazioneTest`: `t4RinunciaAnnullaLaScheda` (DOM-080), `t11RinunciaRilasciaGliImpegnatiMaNonIDaOrdinare` (DOM-093), `t13RinunciaRilasciaGliImpegnati` (DOM-098), `t18RifiutoAnnullaERilasciaSoloGliImpegnati` (DOM-105)<br>`PreventivoServiceTest`: `rifiutaPreventivoAnnullaLaSchedaERilasciaUnaSolaVolta` (SRV-039), `rinunciaInDiagnosiRilasciaIRicambiImpegnati` (SRV-046)<br>`CliFlussiEndToEndTest`: `flussoConRifiutoPreventivoConsegnaZeroERilascioScorta` (E2E-004), `flussoConRinunciaInDiagnosiERiaccettazioneStessoDispositivo` (E2E-005)|
|RF-16|Ricambio fuori produzione: rilascio, notifica, scheda non riparabile|`SchedaRiparazioneTest`: `t9RicambioFuoriProduzioneRilasciaGliImpegnatiENotifica` (DOM-089), `t12SegnalaFuoriProduzioneRilasciaGliImpegnatiENotifica` (DOM-095)<br>`PreventivoServiceTest`: `ricambioFuoriProduzioneRendeLaSchedaNonRiparabileERilasciaGliImpegnati` (SRV-034)<br>`MagazzinoServiceTest`: `segnalaFuoriProduzioneRendeNonRiparabileERilasciaGliImpegnati` (SRV-018)<br>`NotificaClienteObserverTest`: `notificaRicambioFuoriProduzioneConRimborso` (OBS-003)<br>`CliFlussiEndToEndTest`: `flussoConRicambioFuoriProduzioneERimborsoCaparra` (E2E-003)|
|RF-17|Consultazione di schede, storico e inventario|`SchedaServiceTest`: `ricercheRestituisconoSchedeConOsservatoreAgganciato` (SRV-062), `cercaPerIdSegnalaIdMancanteOInesistente` (SRV-053), `ricercheRifiutanoCriteriMancanti` (SRV-063)<br>`MagazzinoServiceTest`: `inserisciRicambioPersisteEConsultaInventarioOrdinaPerCodice` (SRV-011)<br>`MenuTecnicoTest`: `dovrebbeCoprireRiparazioneConsegnaRistampaRicevutaEConsultazione` (CLI-015), `dovrebbeConsultareInventarioEAnnullareModificaVuotaOSuEof` (CLI-016)<br>`MenuMagazzinoTest`: `dovrebbeRifiutareIdNonInVerificaEConsultareSchedeEGestireOverflow` (CLI-022)|
|RF-18|Validazione dell'input|Una regola per riga nella tabella del §4.2|
|RF-19|Catalogo ricambi: inserimento e rifornimento|`MagazzinoServiceTest`: `inserisciRicambioPersisteEConsultaInventarioOrdinaPerCodice` (SRV-011), `inserisciRicambioRifiutaDuplicatiEDatiIncoerenti` (SRV-012), `rifornisciRicambioIncrementaGiacenzaERipristinaDisponibile` (SRV-013), `rifornisciRicambioRifiutaCodiceInesistenteEQuantitaNonPositiva` (SRV-014)<br>`RicambioTest`: `rifornisciIncrementaLaGiacenzaRiportaADisponibileEMantieneIlPrezzo` (DOM-048), `prezzoUnitarioRestaInvariatoDopoImpegnoERifornimento` (DOM-055)<br>`MenuMagazzinoTest`: `dovrebbeGestireCatalogoRifornimentoInventarioEdErrori` (CLI-018)|

### 4.2 Regole di validazione (RF-18)

|Regola di RF-18|Casi di test|
|-|-|
|Campi obbligatori vuoti|`ValidatoreTest`: `validaObbligatorioRifiutaValoriNulliVuotiOSoloSpazi` (DOM-132)<br>`EntitaTest`: `clienteRifiutaDatiNonValidi` (DOM-002), `dispositivoRifiutaDatiNonValidi` (DOM-004)<br>`SchedaServiceTest`: `apriSchedaRifiutaDatiMancanti` (SRV-052)|
|Codice fiscale non di 16 caratteri alfanumerici|`ValidatoreTest`: `validaCodiceFiscaleRifiutaFormatiNonValidi` (DOM-134)<br>`ClienteServiceTest`: `cercaPerCodiceFiscaleRifiutaCodiciMalformati` (SRV-004)|
|Codice fiscale già registrato|`ClienteServiceTest`: `registraClienteRifiutaCodiceFiscaleDuplicato` (SRV-005)<br>`SqlitePersistenzaTest`: `codiceFiscaleLookupAndUniquenessShouldBeCaseInsensitive` (PER-009)|
|Telefono non valido|`ValidatoreTest`: `validaTelefonoRifiutaFormatiNonValidi` (DOM-136)<br>`ClienteServiceTest`: `registraClienteRifiutaDatiNonValidiSenzaPersistere` (SRV-006)|
|Email non valida|`ValidatoreTest`: `validaEmailRifiutaFormatiNonValidi` (DOM-138)<br>`ClienteServiceTest`: `registraClienteRifiutaDatiNonValidiSenzaPersistere` (SRV-006)|
|Seriale duplicato|`ClienteServiceTest`: `registraDispositivoRifiutaSerialeDuplicato` (SRV-008)<br>`SchedaServiceTest`: `aggiornaSerialeRifiutaSerialeEsistenteVuotoOStatoNonAmmesso` (SRV-061)|
|Codice ricambio duplicato a catalogo|`MagazzinoServiceTest`: `inserisciRicambioRifiutaDuplicatiEDatiIncoerenti` (SRV-012)|
|Ricambio duplicato nello stesso preventivo|`PreventivoTest`: `aggiungiVoceRifiutaRicambiDuplicatiAncheSeIstanzeDiverse` (DOM-017)<br>`PreventivoServiceTest`: `aggiungiRicambioRifiutaDuplicatiCodiciInesistentiOVuoti` (SRV-030)|
|Prezzo unitario non maggiore di zero|`ValidatoreTest`: `validaPrezzoUnitarioRifiutaImportiNonPositiviOConPiuDiDueDecimali` (DOM-140)<br>`RicambioTest`: `costruttoreRifiutaDatiObbligatoriMancantiOPrezzoNonValido` (DOM-042)|
|Manodopera negativa|`ValidatoreTest`: `validaCostoManodoperaRifiutaImportiNegativiOConPiuDiDueDecimali` (DOM-143)<br>`PreventivoServiceTest`: `impostaCostoManodoperaRifiutaImportiNonValidi` (SRV-026)|
|Giacenza negativa|`ValidatoreTest`: `validaCoerenzaGiacenzaRifiutaLeCombinazioniIncoerenti` (DOM-149)<br>`RicambioTest`: `costruttoreRifiutaCombinazioniIncoerentiTraGiacenzaEReperibilita` (DOM-041)|
|Incremento di giacenza non maggiore di zero|`ValidatoreTest`: `validaIncrementoGiacenzaRifiutaQuantitaNonPositive` (DOM-146)<br>`MagazzinoServiceTest`: `rifornisciRicambioRifiutaCodiceInesistenteEQuantitaNonPositiva` (SRV-014)|
|Manodopera nulla senza ricambi|`PreventivoTest`: `inviaSenzaRicambiEConManodoperaZeroSollevaDatiNonValidi` (DOM-027)<br>`PreventivoServiceTest`: `inviaPreventivoRifiutaPreventiviNonInviabili` (SRV-036), `modificaPreventivoNonValidaNonAlteraNullaSuDatabase` (SRV-045)|
|Giacenza e reperibilità incoerenti|`ValidatoreTest`: `validaCoerenzaGiacenzaRifiutaLeCombinazioniIncoerenti` (DOM-149)<br>`MagazzinoServiceTest`: `inserisciRicambioRifiutaDuplicatiEDatiIncoerenti` (SRV-012)|

`Validatore` è più severo di RF-18 su un punto: con giacenza maggiore di zero accetta solo `DISPONIBILE`, quindi rifiuta anche `ORDINABILE` e `DA_VERIFICARE`. È la regola della Specifica Logica (§1 e §7).

### 4.3 Interfacce, database, vincoli e qualità

|Requisito|Contenuto|Casi di test|Note|
|-|-|-|-|
|RI-01|Menu iniziale con scelta del ruolo, senza password|`MenuPrincipaleTest`: `dovrebbeNavigareTraMenuTecnicoMagazzinoEUscita` (CLI-010), `dovrebbeTerminareSenzaErroriSuFineStreamInattesa` (CLI-011)<br>`AppTest`: `appMainShouldRunWithoutErrors` (APP-002)|—|
|RI-02|Dati persistiti in un database embedded|`DatabaseSetupTest`: `sqliteInMemoryConnectionShouldWorkAndPreserveCents` (PER-001)<br>`SqlitePersistenzaTest`: `databaseManagerShouldCreateParentDirectoriesForRelativeFilePath` (PER-003), `schedaRepositoryShouldPersistFullLifecycleReleaseRemovedImpegnatoAndUpdateSeriale` (PER-006)|—|
|RI-03|Notifiche simulate su console e log|`NotificaClienteObserverTest`: `notificaInvioPreventivoConTotaleEDatiDelCliente` (OBS-002), `percorsoCompletoProduceLeTreNotifichePrevisteNellOrdine` (OBS-006)<br>`AppTest`: `mainLog4j2ConfigShouldIsolateConsoleToNotificaLoggerWithRelativePath` (APP-006)<br>`RegressioneAuditTest`: `notificheNonVengonoInviateSeIlSalvataggioSuDbFallisce` (REG-005)|—|
|RD-01|Persistenza di tutte le entità, delle voci e dello storico|`SqlitePersistenzaTest`: `databaseManagerShouldRejectInvalidPathsReopenMemoryAndInitializeSchema` (PER-002), `schedaRepositoryShouldPersistFullLifecycleReleaseRemovedImpegnatoAndUpdateSeriale` (PER-006), `ordineRepositorySalvaShouldUpdateExistingOrderAndPersistItems` (PER-008), `ricambioRepositoryShouldSaveFindAndListOrderedWithExactCents` (PER-005)|—|
|RD-02|Codice fiscale e seriale univoci, una sola scheda attiva|`SqlitePersistenzaTest`: `clienteAndDispositivoRepositoriesShouldPersistReloadAndEnforceUniqueConstraints` (PER-004), `codiceFiscaleLookupAndUniquenessShouldBeCaseInsensitive` (PER-009), `trovaPerIdOnClosedSchedaShouldPreserveDispositivoHaSchedaAttiva` (PER-012)<br>`SchedaServiceTest`: `apriSchedaRifiutaSecondaSchedaAttivaAncheConIstanzeDiverseDelDispositivo` (SRV-050)|Parziale per l'indice unico sul database (§4.5, L3)|
|RD-03|Ricambi impegnati e da ordinare distinti, importi con due decimali|`SqlitePersistenzaTest`: `schedaRepositoryShouldPersistFullLifecycleReleaseRemovedImpegnatoAndUpdateSeriale` (PER-006), `ricambioRepositoryShouldSaveFindAndListOrderedWithExactCents` (PER-005)<br>`EntitaTest`: `pagamentoMemorizzaLImportoADueDecimali` (DOM-006), `voceRicambioEsponeStatoRicambioEPrezzo` (DOM-011)|—|
|RV-01|Java con Maven, test con JUnit|Nessun metodo dedicato|Verificato dalla build stessa (`pom.xml`, `mvn test`)|
|RV-02|Log4j per eventi e notifiche, console solo per la CLI|`VerificaCicliPackageTest`: `systemIoShouldBeRestrictedToCliPackage` (ARC-003)<br>`AppTest`: `log4jShouldBeConfiguredAtInfoLevel` (APP-001), `mainLog4j2ConfigShouldIsolateConsoleToNotificaLoggerWithRelativePath` (APP-006)<br>`NotificaClienteObserverTest`: `ilLoggerAppartieneAlLoggerDedicatoAlleNotifiche` (OBS-001)|—|
|RV-03|Nessun percorso assoluto né servizio locale|`SqlitePersistenzaTest`: `databaseManagerShouldRejectInvalidPathsReopenMemoryAndInitializeSchema` (PER-002)<br>`RegressioneAuditTest`: `databaseManagerRifiutaUriFileENormalizzaPercorsoENormalizzazioneServizi` (REG-008)<br>`AppTest`: `defaultDbPathShouldBeRelative` (APP-004), `mainLog4j2ConfigShouldIsolateConsoleToNotificaLoggerWithRelativePath` (APP-006)|—|
|RV-04|Stati e transizioni secondo la state machine|`StatoSchedaStateTest`: `leOperazioniDiEventoSonoDiciotto` (DOM-125), `leOperazioniNonAmmesseSollevanoOperazioneNonConsentitaSenzaEffetti` (DOM-126), `ogniStatoConcretoRidefinisceSoloLeOperazioniAmmesse` (DOM-127), `daStatoRicostruisceLOggettoStatoCorrispondente` (DOM-128)<br>`SchedaRiparazioneTest`: `percorsoCompletoConLeTreNotifiche` (DOM-122), `t29UnaSchedaChiusaNonAccettaAltriEventi` (DOM-120)|Le singole transizioni sono nei test `t2...` – `t29...` di `SchedaRiparazioneTest`|
|RQ-01|Correttezza dei calcoli monetari nei tre esiti|`CalcoloSaldoStrategyTest`: `riparazioneCompletataSaldoMaxZeroTotaleMenoDieci` (STR-002), `schedaAnnullataSaldoZero` (STR-004), `nonRiparabileRimborsoDiDieciEuro` (STR-005)<br>`PreventivoTest`: `calcolaTotaleSommaManodoperaEPrezziDelleVoci` (DOM-022)<br>`DatabaseSetupTest`: `sqliteInMemoryConnectionShouldWorkAndPreserveCents` (PER-001)|—|
|RQ-02|Integrità dei dati, anche dopo il riavvio|`SqlitePersistenzaTest`: `schedaRepositorySalvaShouldRollbackAtomicallyOnSqlFailure` (PER-007), `salvaSchedaShouldNotOverwriteConcurrentRifornimentoAndShouldReleaseOnAnnullataOnlyOnce` (PER-010), `concurrentLastItemEngagementShouldFailSecondSaveAndPreventDoubleAllocation` (PER-014), `databaseManagerShouldCreateParentDirectoriesForRelativeFilePath` (PER-003)<br>`MagazzinoServiceTest`: `rifornimentoIntermedioNonVieneSovrascrittoDalRilascioDellaScheda` (SRV-015)|Riavvio provato su file solo per il cliente (§4.5, L4)|
|RQ-03|Usabilità della console|`MenuTecnicoTest`: `dovrebbeGestireAccettazioneNuovoClienteClienteEsistenteEdErrori` (CLI-013)<br>`MenuMagazzinoTest`: `dovrebbeRifiutareIdNonInVerificaEConsultareSchedeEGestireOverflow` (CLI-022)<br>`ConsoleIOTest`: `leggiEnumDovrebbeRisolverePerIndicePerNomeERifiutareValoriNonValidi` (CLI-006)|Menu e messaggi verificati in automatico; la chiarezza per l'operatore richiede una prova manuale (§8)|
|RQ-04|Package coesi, senza cicli, information hiding|`VerificaCicliPackageTest`: `mainPackagesShouldBeAcyclicAndRespectLayerBoundaries` (ARC-001), `mainSourcesShouldNotUseWildcardImports` (ARC-002)<br>`PreventivoTest`: `leVociNonSonoModificabiliDallEsterno` (DOM-039)<br>`SchedaRiparazioneTest`: `leCollezioniEsposteNonSonoModificabili` (DOM-123)|Metriche nel §6|
|RQ-05|Un test per ogni requisito e flusso di eccezione|Nessun metodo dedicato|Dimostrato da questo capitolo: ogni requisito funzionale e ogni flusso ha almeno un caso di test|
|RQ-06|Portabilità|`AppTest`: `defaultDbPathShouldBeRelative` (APP-004)<br>`SqlitePersistenzaTest`: `databaseManagerShouldCreateParentDirectoriesForRelativeFilePath` (PER-003)<br>`RegressioneAuditTest`: `databaseManagerRifiutaUriFileENormalizzaPercorsoENormalizzazioneServizi` (REG-008)|Manca la prova manuale su un altro PC (§8)|

RP-01 non fissa soglie di prestazione, quindi non ha test. RA-01 riguarda il processo di modifica dei requisiti e si verifica su GitHub (issue, pull request, approvazioni).

### 4.4 Flussi alternativi e di eccezione degli use case

La tabella riporta tutti i flussi alternativi del Documento 3 (§4.2). Quando un flusso contiene più condizioni, ognuna ha la sua riga.

|N.|Use case|Flusso alternativo o di eccezione|Casi di test|Copertura|
|-|-|-|-|-|
|FA-01|Accetta Dispositivo e Crea Scheda|Dati obbligatori mancanti: errore, scheda non creata|`SchedaServiceTest`: `apriSchedaRifiutaDatiMancanti` (SRV-052)<br>`ClienteServiceTest`: `registraDispositivoRifiutaDatiMancanti` (SRV-009)|Coperto|
|FA-02|Accetta Dispositivo e Crea Scheda|Dati non validi (formati, codice fiscale o seriale duplicati)|`ClienteServiceTest`: `registraClienteRifiutaDatiNonValidiSenzaPersistere` (SRV-006), `registraClienteRifiutaCodiceFiscaleDuplicato` (SRV-005), `registraDispositivoRifiutaSerialeDuplicato` (SRV-008)|Coperto|
|FA-03|Accetta Dispositivo e Crea Scheda|Dispositivo con scheda già attiva|`SchedaServiceTest`: `apriSchedaRifiutaSecondaSchedaAttivaAncheConIstanzeDiverseDelDispositivo` (SRV-050)<br>`MenuTecnicoTest`: `dovrebbeGestireAccettazioneNuovoClienteClienteEsistenteEdErrori` (CLI-013)|Coperto|
|FA-04|Invia Preventivo|**A.** Ricambio esaurito in bozza: voce da ordinare, invio bloccato fino alla verifica|`PreventivoServiceTest`: `aggiungiRicambioEsauritoCreaVoceDaOrdinareSenzaToccareLaGiacenza` (SRV-029), `inviaPreventivoRifiutaPreventiviNonInviabili` (SRV-036), `richiediVerificaMagazzinoRichiedeVociDaOrdinare` (SRV-035)|Coperto|
|FA-05|Invia Preventivo|**A.** Il magazzino conferma il ricambio ordinabile: il preventivo si può inviare|`SchedaRiparazioneTest`: `t8ConfermaRicambiOrdinabiliTornaInDiagnosiProntaPerLInvio` (DOM-094)<br>`MagazzinoServiceTest`: `confermaRicambiOrdinabiliRiportaInDiagnosiEPersisteLaReperibilita` (SRV-016)<br>`CliFlussiEndToEndTest`: `flussoCompletoConRicambioEsauritoVerificaOrdineERicezione` (E2E-002)|Coperto|
|FA-06|Invia Preventivo|**B.** Preventivo rifiutato: ricambi rilasciati, scheda annullata|`SchedaRiparazioneTest`: `t18RifiutoAnnullaERilasciaSoloGliImpegnati` (DOM-105)<br>`PreventivoServiceTest`: `rifiutaPreventivoAnnullaLaSchedaERilasciaUnaSolaVolta` (SRV-039)<br>`CliFlussiEndToEndTest`: `flussoConRifiutoPreventivoConsegnaZeroERilascioScorta` (E2E-004)|Coperto|
|FA-07|Invia Preventivo|**B.** Rinuncia prima dell'approvazione (da `ACCETTATA`, `IN_DIAGNOSI`, `IN_VERIFICA_MAGAZZINO`)|`SchedaRiparazioneTest`: `t4RinunciaAnnullaLaScheda` (DOM-080), `t11RinunciaRilasciaGliImpegnatiMaNonIDaOrdinare` (DOM-093), `t13RinunciaRilasciaGliImpegnati` (DOM-098)<br>`MagazzinoServiceTest`: `rinunciaDuranteLaVerificaAnnullaLaScheda` (SRV-020)|Coperto|
|FA-08|Invia Preventivo|**C.** Ricambio già fuori produzione a catalogo|`SchedaRiparazioneTest`: `t9RicambioFuoriProduzioneRilasciaGliImpegnatiENotifica` (DOM-089)<br>`PreventivoServiceTest`: `ricambioFuoriProduzioneRendeLaSchedaNonRiparabileERilasciaGliImpegnati` (SRV-034)|Coperto|
|FA-09|Invia Preventivo|**C.** Ricambio fuori produzione rilevato durante la verifica|`SchedaRiparazioneTest`: `t12SegnalaFuoriProduzioneRilasciaGliImpegnatiENotifica` (DOM-095)<br>`MagazzinoServiceTest`: `segnalaFuoriProduzioneRendeNonRiparabileERilasciaGliImpegnati` (SRV-018)<br>`CliFlussiEndToEndTest`: `flussoConRicambioFuoriProduzioneERimborsoCaparra` (E2E-003)|Coperto|
|FA-10|Invia Preventivo|**D.** Modifica con ricambi disponibili: rilascio dei sostituiti, impegno dei nuovi, nuova notifica|`SchedaRiparazioneTest`: `t15ModificaConRicambiDisponibiliReinviaENotificaDiNuovo` (DOM-099)<br>`PreventivoServiceTest`: `modificaPreventivoConRicambiDisponibiliReinviaIlPreventivo` (SRV-041)|Coperto|
|FA-11|Invia Preventivo|**D.** Modifica con ricambio esaurito: preventivo in bozza, scheda in verifica|`SchedaRiparazioneTest`: `t16ModificaConRicambioEsauritoRetrocedeInVerificaMagazzino` (DOM-102)<br>`PreventivoServiceTest`: `modificaPreventivoConRicambioEsauritoTornaInVerificaMagazzino` (SRV-043)|Coperto|
|FA-12|Invia Preventivo|**D.** I ricambi già verificati e mantenuti non richiedono una nuova verifica|`SchedaRiparazioneTest`: `t16ModificaConRicambioEsauritoRetrocedeInVerificaMagazzino` (DOM-102)|**Parziale** (§4.5, L1)|
|FA-13|Invia Preventivo|**D.** Modifica con ricambio fuori produzione: si applica il flusso C|`SchedaRiparazioneTest`: `t17ModificaConRicambioFuoriProduzioneRilasciaTuttiGliImpegnati` (DOM-103)<br>`PreventivoServiceTest`: `modificaPreventivoConRicambioFuoriProduzioneRendeNonRiparabile` (SRV-044)|Coperto|
|FA-14|Invia Preventivo|**D.** Modifica vietata dopo l'approvazione|`SchedaRiparazioneTest`: `dopoLApprovazioneIlPreventivoNonSiModificaNeSiAnnulla` (DOM-108)<br>`PreventivoTest`: `unPreventivoApprovatoEBloccato` (DOM-034)|Coperto|
|FA-15|Ordina Pezzo di Ricambio|Nessun flusso alternativo nel Documento 3. Si verificano comunque le operazioni fuori sequenza: ordine doppio, fuori stato o inesistente, ricezione senza ordine o ripetuta|`SchedaRiparazioneTest`: `t22UnSoloOrdinePerSchedaEAssociatoAQuellaScheda` (DOM-110), `t23RicezioneSenzaOrdineNonEConsentita` (DOM-112)<br>`MagazzinoServiceTest`: `flussoCompletoOrdineRicezioneRiparazioneEConsegna` (SRV-021), `emettiOrdineNonConsentitoFuoriDaInAttesaRicambi` (SRV-022), `registraRicezioneOrdineSegnalaOrdiniInesistenti` (SRV-023)|Coperto (in più)|
|FA-16|Consegna Dispositivo Riparato|**A.** Scheda annullata: saldo di 0 €|`SchedaRiparazioneTest`: `t27AnnullataSaldoZero` (DOM-116), `t27AnnullataSenzaPreventivoSaldoZero` (DOM-117)<br>`SchedaServiceTest`: `rinunciaEConsegnaChiudonoLaSchedaSenzaSaldo` (SRV-056)|Coperto|
|FA-17|Consegna Dispositivo Riparato|**A.** Scheda non riparabile: rimborso di -10 €|`SchedaRiparazioneTest`: `t28NonRiparabileRimborsoDiDieciEuro` (DOM-118)<br>`CliFlussiEndToEndTest`: `flussoConRicambioFuoriProduzioneERimborsoCaparra` (E2E-003)|Coperto|
|FA-18|Consegna Dispositivo Riparato|**B.** Stato che non consente la consegna: rifiuto con lo stato attuale nel messaggio|`StatoSchedaStateTest`: `leOperazioniNonAmmesseSollevanoOperazioneNonConsentitaSenzaEffetti` (DOM-126)<br>`SchedaRiparazioneTest`: `laConsegnaNonEConsentitaNegliStatiNonConclusi` (DOM-119)<br>`SchedaServiceTest`: `consegnaNonConsentitaPrimaDellaRiparazione` (SRV-057)|Coperto (per la console: §4.5, L6)|
|FA-19|Consegna Dispositivo Riparato|**C.** Nuovo seriale già presente su un altro dispositivo|`SchedaServiceTest`: `aggiornaSerialeRifiutaSerialeEsistenteVuotoOStatoNonAmmesso` (SRV-061)<br>`SqlitePersistenzaTest`: `schedaRepositorySalvaShouldRollbackAtomicallyOnSqlFailure` (PER-007)|Coperto|
|FA-20|Consultazione|Identificativo inesistente: messaggio di errore|`SchedaServiceTest`: `cercaPerIdSegnalaIdMancanteOInesistente` (SRV-053)|Coperto (per la console: §4.5, L6)|
|FA-21|Consultazione|Criterio non valido o senza risultati|`SchedaServiceTest`: `ricercheRifiutanoCriteriMancanti` (SRV-063)<br>`MenuTecnicoTest`: `dovrebbeCoprireRiparazioneConsegnaRistampaRicevutaEConsultazione` (CLI-015)|Coperto|
|FA-22|Gestisci Catalogo Ricambi|**A.** Rifornimento di un ricambio esistente|`MagazzinoServiceTest`: `rifornisciRicambioIncrementaGiacenzaERipristinaDisponibile` (SRV-013)<br>`RicambioTest`: `rifornisciIncrementaLaGiacenzaRiportaADisponibileEMantieneIlPrezzo` (DOM-048)<br>`MenuMagazzinoTest`: `dovrebbeGestireCatalogoRifornimentoInventarioEdErrori` (CLI-018)|Coperto|
|FA-23|Gestisci Catalogo Ricambi|**B.** Dati non validi, combinazione incoerente o codice duplicato in creazione|`MagazzinoServiceTest`: `inserisciRicambioRifiutaDuplicatiEDatiIncoerenti` (SRV-012)<br>`RicambioTest`: `costruttoreRifiutaCombinazioniIncoerentiTraGiacenzaEReperibilita` (DOM-041)|Coperto|
|FA-24|Gestisci Catalogo Ricambi|**B.** Codice inesistente in aggiornamento|`MagazzinoServiceTest`: `rifornisciRicambioRifiutaCodiceInesistenteEQuantitaNonPositiva` (SRV-014)|Coperto|

Gli use case inclusi non hanno flussi alternativi propri nel Documento 3. Le verifiche previste dalla sua tabella di tracciabilità (§6) sono queste:

|Use case incluso|Che cosa si verifica|Casi di test|
|-|-|-|
|Genera Ricevuta di Ingresso|Contenuto della ricevuta; scheda inesistente|`SchedaServiceTest`: `generaRicevutaIngressoRiportaSchedaClienteDispositivoEAnticipo` (SRV-049)|
|Registra Pagamento|Diagnosi 10 €, saldo, saldo zero, rimborso; segno incoerente con il tipo|`SchedaRiparazioneTest`: `creaLaSchedaInAccettataConIlPagamentoDiDiagnosi` (DOM-071), `t26RiparataSaldoMaxZeroTotaleMenoDieci` (DOM-115), `t27AnnullataSaldoZero` (DOM-116), `t28NonRiparabileRimborsoDiDieciEuro` (DOM-118)<br>`RegressioneAuditTest`: `validazioniDominioOverflowSegniDateEOrdineIncoerente` (REG-007)|

### 4.5 Lacune

Nessun flusso è privo di test. Restano però sei punti coperti solo in parte o per nulla, emersi confrontando requisiti, codice e test. L1 e L6 riguardano flussi del Documento 3; gli altri riguardano guardie difensive o verifiche fatte su un livello e non su un altro.

|N.|Punto|Situazione attuale|Test da aggiungere|
|-|-|-|-|
|L1|Flusso D di *Invia Preventivo*: i ricambi già verificati e mantenuti non richiedono una nuova verifica|`t16ModificaConRicambioEsauritoRetrocedeInVerificaMagazzino` (DOM-102) parte da un ricambio già verificato, ma non controlla che resti `ORDINABILE` prima della nuova conferma. Dalla lettura di `InAttesaApprovazioneState` il comportamento è quello richiesto|Modifica che mantiene un ricambio `ORDINABILE` e ne aggiunge uno disponibile: la scheda deve restare `IN_ATTESA_APPROVAZIONE`|
|L2|Ricambio diventato `FUORI_PRODUZIONE` dopo la verifica|Le guardie in `InAttesaApprovazioneState.approvaPreventivo` e `MagazzinoService.emettiOrdine` non hanno un test. `confermaOrdinabiliNonResuscitaFuoriProduzioneEBloccaApprovazioneEOrdine` (REG-003) le cita nel nome, ma verifica solo la conferma. Per l'assunzione 2.5 del Documento 3 il caso non dovrebbe presentarsi|Approvazione e ordine rifiutati dopo la segnalazione da un'altra scheda|
|L3|RD-02: una sola scheda attiva garantita anche dal database|La regola è verificata su dominio e servizi. L'indice unico `idx_scheda_attiva_unica` e i vincoli `CHECK` dello schema non hanno un test diretto|Inserimento diretto di una seconda scheda attiva: errore SQL|
|L4|RQ-02: dati conservati dopo il riavvio|`databaseManagerShouldCreateParentDirectoriesForRelativeFilePath` (PER-003) riapre il file e rilegge solo un cliente. La scheda completa si rilegge, ma sulla stessa connessione `:memory:`|Riapertura del file con una scheda completa di preventivo, ordine e pagamenti|
|L5|`DatabaseManager`: errori durante e dopo il commit|Il fix della issue #70 sulle azioni successive al commit, i fallimenti di rollback e chiusura, le transazioni annidate e il controllo dei link simbolici non hanno test|Test con una connessione che fallisce al rollback o al ripristino dell'auto-commit|
|L6|Messaggi della console per consegna non consentita e identificativo inesistente in *Consultazione*|L'eccezione e il suo messaggio sono verificati su dominio e servizi. La CLI stampa `Errore:` seguito dal messaggio, ma nessun test lo controlla per questi due casi|Due casi in `MenuTecnicoTest`|

## 5. Risultati di esecuzione e copertura

I valori vengono da `METRICHE_E_COPERTURA.md`. Il codice misurato è lo stesso del commit `abc6367`: sorgenti, test e `pom.xml` non sono cambiati dopo la misura.

### 5.1 Esecuzione della suite

|Voce|Valore|
|-|-:|
|Casi eseguiti|385|
|Superati|385|
|Falliti|0|
|Saltati|0|
|Container JUnit|56|

I 56 container sono il motore Jupiter (1), le classi di test (23), le classi `@Nested` di `SchedaRiparazioneTest` (9) e i metodi parametrizzati (23).

### 5.2 Copertura globale (JaCoCo 0.8.16)

|Contatore|Coperti / totali|Copertura|
|-|-:|-:|
|Istruzioni|10.492 / 11.087|**94,63%**|
|Righe|2.615 / 2.807|**93,16%**|
|Branch|876 / 1.062|**82,49%**|
|Metodi|564 / 585|**96,41%**|

L'analisi riguarda 57 classi eseguibili. Le cinque interfacce di `repository` e `SchedaObserver` non hanno istruzioni da eseguire.

### 5.3 Copertura per package

|Package|Istruzioni|Branch|Righe|Metodi|Righe coperte / totali|Branch coperti / totali|
|-|-:|-:|-:|-:|-:|-:|
|`app`|83,94%|75,00%|73,33%|83,33%|44 / 60|3 / 4|
|`cli`|96,16%|81,20%|93,05%|97,20%|629 / 676|203 / 250|
|`dominio`|96,57%|91,04%|96,52%|97,32%|832 / 862|315 / 346|
|`notifica`|91,75%|64,29%|95,12%|100,00%|39 / 41|18 / 28|
|`persistenza`|91,91%|75,57%|90,30%|94,92%|801 / 887|266 / 352|
|`saldo`|100,00%|100,00%|100,00%|100,00%|13 / 13|2 / 2|
|`servizi`|96,12%|86,25%|95,90%|96,97%|257 / 268|69 / 80|
|**Totale**|**94,63%**|**82,49%**|**93,16%**|**96,41%**|**2615 / 2807**|**876 / 1062**|

`saldo`, che contiene i calcoli monetari di RQ-01, è coperto al 100%. `dominio` e `servizi`, dove stanno le regole dell'officina, superano il 95% delle righe. Il valore più basso è quello di `app` (73,33% delle righe), che ha solo 60 righe: ne bastano 16 scoperte.

### 5.4 Che cosa resta scoperto

Le righe scoperte sono 192 su 2.807, i branch 186 su 1.062. I conteggi si ricavano dalla tabella precedente. La descrizione viene dal report della issue #70 e dalla lettura dei sorgenti: per l'elenco riga per riga vale il report HTML di JaCoCo.

|Package|Righe scoperte|Branch scoperti|Di che cosa si tratta|
|-|-:|-:|-|
|`app`|16|1|Il `catch` dell'errore fatale in `main`, la chiusura di emergenza `chiudiSilenziosamente` e la variante `creaApplicazione(Scanner, PrintStream)`, che nessun test chiama|
|`cli`|47|47|Uscite per fine dell'input a metà di un inserimento (`if (... == null) return`) e `catch (RuntimeException)` che stampa `Errore di sistema`|
|`dominio`|30|31|Costruttori senza argomenti di alcune entità ed eccezioni, guardie difensive senza un test|
|`notifica`|2|10|Messaggio predefinito e dati del cliente o del dispositivo mancanti|
|`persistenza`|86|86|`catch (SQLException)` su rollback, chiusura e ripristino dell'auto-commit, transazioni annidate, controllo dei link simbolici|
|`saldo`|0|0|Nessuna riga scoperta|
|`servizi`|11|11|`SchedaService.salva`, che nessuno chiama più, e guardie difensive (per esempio l'ordine di un ricambio diventato fuori produzione)|
|**Totale**|**192**|**186**||

* **Errori fatali.** `persistenza` e `app` hanno insieme 102 righe scoperte su 192. Sono soprattutto rami che scattano solo se SQLite fallisce durante rollback o chiusura, o se l'applicazione termina per un errore imprevisto. Provarli richiede una connessione simulata che fallisca a comando (§4.5, L5).
* **Codice senza chiamanti.** In `servizi` il metodo `SchedaService.salva` non è più usato da quando i servizi passano da `eseguiSuScheda`: si può eliminare nel refactoring finale.
* **Fine dell'input nella CLI.** Ogni campo letto da console gestisce la chiusura dell'input. I test provano alcuni punti rappresentativi, non tutti.
* **Branch più bassi delle righe.** Molte condizioni difensive stanno su una sola riga con più casi (`a == null || b == null`): la riga risulta coperta anche se un caso non è mai stato provato. `notifica` è l'esempio più chiaro: 95,12% delle righe, 64,29% dei branch.

## 6. Metriche statiche e qualità del codice

Le misure riguardano `src/main/java` (60 file sorgenti, 66 tipi compilati comprese le classi interne) e sono riprese da `METRICHE_E_COPERTURA.md`. Aggiornano le stime del Documento 4 (§4.3), fatte con uno script sul codice del 20/12/2026.

### 6.1 Complessità ciclomatica

|Strumento|Metodi|Media|Massimo|Metodi sopra 10|
|-|-:|-:|-:|-:|
|JaCoCo 0.8.16 (bytecode)|585|1,91|10|**0**|
|CK 0.7.0 (sorgenti)|530|2,00|10|**0**|

La soglia di 10 per metodo, fissata nel Documento 4 (§4.2), è rispettata ovunque. I metodi più complessi sono:

|Classe|Metodo|CC (JaCoCo)|CC (CK)|LOC (CK)|
|-|-|-:|-:|-:|
|`persistenza.SqliteSchedaRepository`|`salvaPreventivoERicambi`|10|10|57|
|`dominio.InAttesaApprovazioneState`|`modificaPreventivo`|10|10|29|
|`cli.MenuTecnico`|`selezionaORegistraDispositivo`|8|8|24|
|`dominio.InVerificaMagazzinoState`|`segnalaFuoriProduzione`|8|8|17|
|`dominio.Validatore`|`validaCoerenzaGiacenza`|8|8|14|
|`persistenza.DatabaseManager`|`eseguiInTransazione`|4|7|43|
|`cli.MenuMagazzino`|`inserisciRicambio`|7|7|31|
|`cli.MenuTecnico`|`modificaPreventivo`|7|7|23|
|`persistenza.SqliteSchedaRepository`|`applicaImpegniERilasci`|7|7|22|
|`dominio.Pagamento`|`validaCoerenzaSegno`|7|7|11|

### 6.2 Metriche di package

`Nc` è il numero di tipi del package e `Na` quello di interfacce e classi astratte; `A = Na / Nc`. `Ca` conta le classi esterne che dipendono dal package, `Ce` quelle da cui il package dipende; `I = Ce / (Ca + Ce)` e `D = |A + I - 1|`.

|Package|Nc|Na|A|Ca (classi)|Ce (classi)|I|D|Dipendenze verso altri package|
|-|-:|-:|-:|-:|-:|-:|-:|-|
|`app`|1|0|0,00|0|18|1,00|0,00|`cli`, `dominio`, `notifica`, `persistenza`, `repository`, `servizi`|
|`cli`|4|0|0,00|1|23|0,96|0,04|`dominio`, `servizi`|
|`dominio`|32|2|0,06|20|4|0,17|0,77|`saldo`|
|`notifica`|1|0|0,00|1|6|0,86|0,14|`dominio`|
|`persistenza`|8|0|0,00|1|21|0,95|0,05|`dominio`, `repository`|
|`repository`|5|5|1,00|10|6|0,38|0,38|`dominio`|
|`saldo`|4|1|0,25|5|0|0,00|0,75|*(nessuna)*|
|`servizi`|5|0|0,00|5|21|0,81|0,19|`dominio`, `repository`|

* **Cicli tra package: 0**, confermato da `jdeps`, da JDepend 2.9.1 (con il limite descritto nel capitolo 2) e da `VerificaCicliPackageTest`.
* **Dipendenze:** 15 archi tra package, tutti ammessi dal Documento 4 (§3.3.1). `java.sql` compare solo in `persistenza`.
* **Stabilità:** `saldo` (I = 0,00) e `dominio` (I = 0,17) sono i package più stabili, `app` è il più instabile (I = 1,00). Le dipendenze vanno quindi verso le regole di business, come richiede l'architettura.
* **Distanza:** `dominio` (D = 0,77) e `saldo` (D = 0,75) sono stabili ma poco astratti, quindi una modifica alle loro classi può propagarsi. Per `dominio` è una scelta: contiene entità concrete, che cambiano solo con i requisiti. Le parti variabili passano da astrazioni (`StatoSchedaState`, `SchedaObserver`, `CalcoloSaldoStrategy`).

La stessa analisi contando i package invece delle classi, prima solo quelli del progetto e poi anche JDK e librerie:

|Package|Ca (pkg prog.)|Ce (pkg prog.)|I (prog.)|Ce (tutti i pkg)|I (completo)|Librerie esterne / JDK principali|
|-|-:|-:|-:|-:|-:|-|
|`app`|0|6|1,00|10|1,00|`java.*`, `org.apache.logging.log4j`|
|`cli`|1|2|0,67|10|0,91|`java.*`, `org.apache.logging.log4j`|
|`dominio`|6|1|0,14|9|0,60|solo `java.*`|
|`notifica`|1|1|0,50|6|0,86|`java.*`, `org.apache.logging.log4j`|
|`persistenza`|1|2|0,67|11|0,92|`java.sql`, `java.nio.file`, `java.*`|
|`repository`|3|1|0,25|3|0,50|solo `java.*`|
|`saldo`|1|0|0,00|3|0,75|solo `java.*`|
|`servizi`|2|2|0,50|10|0,83|`java.*`, `org.apache.logging.log4j`|

### 6.3 Dimensioni per package

|Package|File|LOC (CK, incluse inner class)|Max CBO|Max RFC|
|-|-:|-:|-:|-:|
|`app`|1|141|20|15|
|`cli`|4|922|14|88|
|`dominio`|32|1386|15|43|
|`notifica`|1|57|8|23|
|`persistenza`|8|1235|21|139|
|`repository`|5|26|2|0|
|`saldo`|4|29|1|5|
|`servizi`|5|396|16|62|
|**Totale**|**60**|**4192**|**21**|**139**|

### 6.4 Metriche CK per classe

In CK, `WMC` è la somma delle complessità dei metodi, `LCOM` è la versione di Chidamber e Kemerer (LCOM1) e `LCOM*` quella normalizzata di Henderson-Sellers, tra 0 e 1. Per entrambe un valore basso indica una classe più coesa. `LOC` qui esclude le classi interne, che la tabella precedente include.

|Classe|Tipo|CBO|WMC|DIT|NOC|RFC|LCOM|LCOM*|LOC|
|-|-|-:|-:|-:|-:|-:|-:|-:|-:|
|`app.App`|class|20|14|1|0|15|26|0,81|104|
|`cli.ConsoleIO`|class|14|68|1|0|88|143|0,78|223|
|`cli.MenuMagazzino`|class|11|68|1|0|58|0|0,69|277|
|`cli.MenuPrincipale`|class|8|11|1|0|15|0|0,56|57|
|`cli.MenuTecnico`|class|13|74|1|0|86|0|0,73|365|
|`dominio.AccettataState`|class|7|6|2|0|5|15|0,00|25|
|`dominio.AnnullataState`|class|5|4|2|0|2|6|0,00|13|
|`dominio.CambioStato`|class|1|4|1|0|2|0|0,25|16|
|`dominio.ChiusaState`|class|3|3|2|0|2|3|0,00|10|
|`dominio.Cliente`|class|2|11|1|0|6|21|0,73|50|
|`dominio.DatiNonValidiException`|class|0|2|4|0|0|1|1,00|8|
|`dominio.Dispositivo`|class|6|25|1|0|15|41|0,75|85|
|`dominio.EventoScheda`|enum|0|0|1|0|0|0|0,00|1|
|`dominio.InAttesaApprovazioneState`|class|15|34|2|0|31|45|0,00|103|
|`dominio.InAttesaRicambiState`|class|7|12|2|0|16|6|0,00|40|
|`dominio.InDiagnosiState`|class|12|13|2|0|14|36|0,00|44|
|`dominio.InRiparazioneState`|class|5|4|2|0|3|6|0,00|13|
|`dominio.InVerificaMagazzinoState`|class|10|20|2|0|14|21|0,00|53|
|`dominio.NonRiparabileState`|class|5|4|2|0|3|6|0,00|14|
|`dominio.OperazioneNonConsentitaException`|class|1|3|4|0|0|3|1,00|11|
|`dominio.OrdineAcquisto`|class|6|23|1|0|8|4|0,64|75|
|`dominio.Pagamento`|class|4|15|1|0|9|0|0,56|47|
|`dominio.Preventivo`|class|7|76|1|0|37|118|0,78|242|
|`dominio.QualitaRicambio`|enum|0|0|1|0|0|0|0,00|1|
|`dominio.Reperibilita`|enum|0|0|1|0|0|0|0,00|1|
|`dominio.Ricambio`|class|6|34|1|0|12|24|0,72|110|
|`dominio.RiparataState`|class|5|4|2|0|2|6|0,00|13|
|`dominio.SchedaObserver`|interface|2|1|1|0|0|0|0,00|3|
|`dominio.SchedaRiparazione`|class|15|56|1|0|43|897|0,91|195|
|`dominio.StatoOrdine`|enum|0|0|1|0|0|0|0,00|1|
|`dominio.StatoPreventivo`|enum|0|0|1|0|0|0|0,00|1|
|`dominio.StatoScheda`|enum|0|0|1|0|0|0|0,00|1|
|`dominio.StatoSchedaState`|class|11|29|1|10|13|323|0,92|101|
|`dominio.StatoVoce`|enum|0|0|1|0|0|0|0,00|1|
|`dominio.TipoPagamento`|enum|0|0|1|0|0|0|0,00|1|
|`dominio.Validatore`|class|3|31|1|0|12|55|0,91|82|
|`dominio.VoceRicambio`|class|2|8|1|0|3|0|0,36|25|
|`notifica.NotificaClienteObserver`|class|8|22|1|0|23|19|0,71|57|
|`persistenza.DatabaseManager`|class|5|72|1|0|57|258|0,91|301|
|`persistenza.JdbcHelper`|class|7|25|1|0|50|91|0,00|161|
|`persistenza.PersistenzaException`|class|0|2|4|0|0|1|1,00|9|
|`persistenza.SqliteClienteRepository`|class|7|7|1|0|17|0|0,25|43|
|`persistenza.SqliteDispositivoRepository`|class|6|7|1|0|17|0|0,00|48|
|`persistenza.SqliteOrdineRepository`|class|10|18|1|0|36|15|0,57|104|
|`persistenza.SqliteRicambioRepository`|class|4|7|1|0|14|0|0,00|41|
|`persistenza.SqliteSchedaRepository`|class|21|118|1|0|139|677|0,89|522|
|`repository.ClienteRepository`|interface|1|2|1|0|0|1|0,00|4|
|`repository.DispositivoRepository`|interface|1|3|1|0|0|3|0,00|5|
|`repository.OrdineRepository`|interface|1|3|1|0|0|3|0,00|5|
|`repository.RicambioRepository`|interface|1|3|1|0|0|3|0,00|5|
|`repository.SchedaRepository`|interface|2|5|1|0|0|10|0,00|7|
|`saldo.CalcoloSaldoStrategy`|interface|0|1|1|0|0|0|1,00|4|
|`saldo.RimborsoNonRiparabileStrategy`|class|1|2|1|0|2|1|0,00|7|
|`saldo.SaldoRiparazioneCompletataStrategy`|class|1|3|1|0|5|1|0,00|11|
|`saldo.SaldoSchedaAnnullataStrategy`|class|1|2|1|0|1|1|0,00|7|
|`servizi.ClienteService`|class|8|11|1|0|16|0|0,53|49|
|`servizi.ElementoNonTrovatoException`|class|0|2|4|0|0|1|1,00|8|
|`servizi.MagazzinoService`|class|15|24|1|0|32|0|0,58|98|
|`servizi.PreventivoService`|class|8|14|1|0|16|0|0,58|66|
|`servizi.SchedaService`|class|16|38|1|0|62|84|0,72|162|

### 6.5 Lettura dei valori

* **CBO.** I massimi sono `SqliteSchedaRepository` (21) e `App` (20). Il primo salva e ricostruisce l'intera scheda con preventivo, ordine e pagamenti; la seconda assembla tutti i componenti. Tra i servizi i più accoppiati sono `SchedaService` (16) e `MagazzinoService` (15).
* **WMC e RFC.** `SqliteSchedaRepository` è di gran lunga la classe più pesante (WMC 118, RFC 139, 522 righe). Nessun suo metodo supera 10, ma la classe concentra molto lavoro: se il progetto continuasse, sarebbe la prima da dividere. Seguono per RFC `ConsoleIO` (88) e `MenuTecnico` (86).
* **LCOM.** I valori alti di `SchedaRiparazione` (897), `SqliteSchedaRepository` (677) e `StatoSchedaState` (323) dipendono dalla loro forma: la prima ha molti getter e 18 metodi che delegano allo stato, la seconda molti metodi `static` di supporto, la terza 18 metodi predefiniti senza attributi in comune. Stati concreti, strategie e repository piccoli hanno valori bassi.
* **DIT e NOC.** La gerarchia è piatta: DIT vale 1 o 2, tranne che per le quattro eccezioni (DIT 4, per via di `RuntimeException`). L'unico NOC rilevante è quello di `StatoSchedaState` (10), cioè i dieci stati della scheda.

## 7. Difetti emersi durante il testing

### 7.1 Audit del codice (issue #63, PR #75)

Dopo i test della CLI è stato fatto un audit di dominio, persistenza, servizi e CLI. I difetti principali, corretti nel commit `accc250`, sono coperti da dieci test di regressione: otto in `RegressioneAuditTest` e due nei test dei menu. Lo stesso commit ha aggiunto anche guardie ancora senza test (§4.5: L2, L3, L5).

|Difetto trovato|Correzione|Test di regressione|
|-|-|-|
|In una modifica lo stesso ricambio poteva essere sia aggiunto sia rimosso|`InAttesaApprovazioneState` rifiuta la combinazione prima di toccare il preventivo|`modificaPreventivoRifiutaStessoRicambioInAggiunteERimozioniEPreservaGiacenze` (REG-001)|
|Un ricambio da ordinare e poi rifornito rendeva il preventivo non inviabile: la scheda restava bloccata|`Preventivo.isInviabile` accetta anche i ricambi tornati disponibili; `Preventivo.invia` li impegna (§7.3)|`ricambioDaOrdinareRifornitoNonBloccaInvioOModificaPreventivo` (REG-002)|
|Un ricambio segnalato fuori produzione da una scheda poteva tornare ordinabile con la conferma di un'altra|Controllo in `InVerificaMagazzinoState` e in `Ricambio.segnaOrdinabile`; l'aggiornamento SQL non sovrascrive `FUORI_PRODUZIONE`|`confermaOrdinabiliNonResuscitaFuoriProduzioneEBloccaApprovazioneEOrdine` (REG-003)|
|La rinuncia durante la verifica riscriveva sul database una reperibilità non aggiornata|`SqliteSchedaRepository` aggiorna la reperibilità solo con un esito di verifica (`IN_DIAGNOSI` o `NON_RIPARABILE`)|`rinunciaInVerificaMagazzinoNonSovrascriveReperibilitaSuDb` (REG-004)|
|Le notifiche partivano prima del salvataggio, anche se poi falliva|`SchedaService` trattiene le notifiche e le inoltra solo dopo il salvataggio riuscito|`notificheNonVengonoInviateSeIlSalvataggioSuDbFallisce` (REG-005)|
|Una nuova istanza di `Dispositivo` senza id aggirava il controllo sulla scheda attiva; la ricerca per stato non caricava lo storico del dispositivo|Controllo per seriale in `SchedaService`, storico completo in `trovaPerStato`, indice unico sul database|`apriSchedaBloccaSecondaSchedaAttivaAncheConNuovaIstanzaDispositivoEDaTrovaPerStato` (REG-006)|
|Mancavano controlli su overflow, segno dei pagamenti, date incoerenti e doppio rilascio dei ricambi|Nuovi controlli in `Ricambio`, `Validatore`, `Pagamento`, `Preventivo`, `OrdineAcquisto` e `SaldoRiparazioneCompletataStrategy`|`validazioniDominioOverflowSegniDateEOrdineIncoerente` (REG-007)|
|Il percorso del database accettava URI SQLite e non era normalizzato; uno spazio in più bastava a registrare due volte lo stesso seriale|Controlli in `DatabaseManager`; `ClienteService` toglie gli spazi esterni e porta il codice fiscale in maiuscolo|`databaseManagerRifiutaUriFileENormalizzaPercorsoENormalizzazioneServizi` (REG-008)|
|La CLI accettava importi in notazione scientifica e chiedeva l'esito della verifica anche per schede non in verifica|Formato degli importi controllato in `ConsoleIO`, id controllato in `MenuMagazzino`|`dovrebbeRifiutareIdNonInVerificaEConsultareSchedeEGestireOverflow` (CLI-022)|
|Una modifica vuota o interrotta dalla fine dell'input poteva essere eseguita lo stesso|`MenuTecnico` si ferma se l'input finisce o se non c'è nessuna modifica|`dovrebbeConsultareInventarioEAnnullareModificaVuotaOSuEof` (CLI-016)|

### 7.2 Metodi troppo complessi (issue #69, PR #74)

Le misure del 20/12/2026 avevano trovato cinque metodi sopra la soglia di 10. Il refactoring li ha portati tutti a 10 o meno, senza cambiare le funzionalità:

|Metodo|CC al 20/12/2026|Intervento|
|-|-:|-|
|`SqliteSchedaRepository.applicaDeltaMagazzino`|23|Estratti cinque metodi, tra cui `applicaImpegniERilasci` e `aggiornaReperibilitaDopoVerifica`|
|`DatabaseManager.eseguiInTransazione`|14|Estratti avvio, gestione del fallimento, ripristino dell'auto-commit e azioni successive al commit|
|Costruttore di `DatabaseManager`|13|Estratti i controlli sul percorso e la creazione della cartella|
|`InAttesaApprovazioneState.validaModifica`|12|Estratti `validaRimozioni`, `validaAggiunteEVerificaFuoriProduzione` e `validaPreventivoNonVuoto`|
|`StatoSchedaState.daStato`|11|`switch` sostituito da una mappa stato → costruttore|

I valori del 20/12/2026 sono stime fatte con uno script (Documento 4, §4.3); quelli attuali sono misurati con JaCoCo e CK. Nello stesso intervento sono stati tolti i costruttori vuoti dei servizi.

### 7.3 Revisione CodeRabbit (issue #70, PR #76)

La revisione automatica ha portato a due correzioni, nel commit `40ce614`:

* **Ricambio tornato disponibile.** Un ricambio da ordinare ma rifornito prima dell'invio restava `DA_ORDINARE` e avrebbe generato un ordine inutile. Ora `Preventivo.invia` lo impegna. Il test `ricambioDaOrdinareRifornitoNonBloccaInvioOModificaPreventivo` (REG-002) è stato esteso: controlla l'impegno, la giacenza e il passaggio diretto a `IN_RIPARAZIONE`.
* **Azioni successive al commit.** `DatabaseManager` le esegue anche se il ripristino dell'auto-commit fallisce, e un loro errore non nasconde quello originale. Questa correzione non ha un test dedicato (§4.5, L5).

## 8. Conclusioni e limiti residui

La suite copre tutti i requisiti funzionali e tutti i flussi alternativi del Documento 3, con 385 casi superati su 385. I tre esiti economici di una scheda (saldo, saldo zero, rimborso) sono verificati a ogni livello, dal calcolo alla console. Le metriche rispettano i limiti del Documento 4: complessità massima 10 e nessun ciclo tra package.

Restano questi limiti:

* **Prova su clone pulito da fare.** RQ-06 si verifica clonando il repository su un altro PC con JDK e avviando il progetto; conviene eseguire lì anche `mvn test`. È una prova manuale, prevista nello sprint 5 (Documento 2, §2).
* **Usabilità provata solo in automatico.** I test controllano menu e messaggi, non quanto siano chiari per chi li usa. Serve una prova manuale dei flussi principali (RQ-03).
* **Lacune del §4.5.** La più utile da chiudere è L1, perché riguarda una regola esplicita del Documento 3: basta un test.
* **Un solo operatore alla volta.** È l'assunzione 2.5 del Documento 3. I test simulano dati non aggiornati (due schede che impegnano la stessa unità), ma non l'accesso di più processi allo stesso file.
* **Nessuna rotazione dei log.** `logs/techrepair.log` cresce senza limite, perché `log4j2.xml` scrive sempre in coda allo stesso file. Per una singola postazione è accettabile.
* **Nessun controllo automatico su GitHub.** Il repository non ha una pipeline che esegua i test a ogni pull request, e JaCoCo produce il report senza imporre una soglia minima. Per ora `mvn test` va lanciato a mano prima del merge.
* **Date di sistema.** Alcuni test di dominio confrontano date con `LocalDate.now()`: se girano esattamente a cavallo della mezzanotte possono fallire.
