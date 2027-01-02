# Documento 6 – Maintenance

## Versioni

|Versione|Data|Modifiche|
|-|-|-|
|0.1|27/12/2026|Prima stesura: refactoring dei cinque metodi complessi e pulizia del codice generato da StarUML|

## 1\. Introduzione

### 1.1 Scopo

Il documento descrive gli interventi di manutenzione sul codice di Tech Repair: che cosa è stato cambiato, perché, e com'era il codice prima e dopo.

Gli interventi qui descritti sono di **manutenzione preventiva**: migliorano la manutenibilità senza aggiungere o modificare funzionalità. Sono ristrutturazioni del codice (refactoring), allo stesso livello di astrazione, che lasciano invariato il comportamento osservabile. Sono stati fatti mentre il sistema è ancora in evoluzione e il team conosce bene il codice: è il momento in cui il refactoring costa meno e rischia meno. Senza interventi di questo tipo la complessità di un programma tende a crescere a ogni modifica.

### 1.2 Riferimenti

* Documento 4 (Design): limite di complessità ciclomatica di 10 per metodo (§4.2), misure (§4.3), classi generate (§4.6).
* Documento 5 (Testing): suite di test.
* `Codice/techrepair/METRICHE\\\_E\\\_COPERTURA.md`: metriche sul codice finale.

## 2\. Che cosa ha motivato gli interventi

Gli interventi nascono da due fonti:

* **Misure sul codice.** Il 20/12/2026 (Documento 4, §4.8) cinque metodi superavano il limite di complessità ciclomatica di 10. Una complessità alta significa molti percorsi da capire e da provare: è il segnale tipico di un metodo che fa troppe cose (*cattivo odore* «metodo lungo»).
* **Residui della generazione da StarUML.** Il generatore produce codice che non compila, o che compila ma è inutile o fuorviante. È un piccolo **debito tecnico** che va saldato a mano, perché dopo la generazione la manutenzione avviene sul codice e non sul modello (Documento 4, AD-06).

|Intervento|Dove|Tracciamento|
|-|-|-|
|Pulizia dopo la generazione (§4.1)|Classi generate|Issue #32, commit `283181a`, PR #43|
|Refactoring di cinque metodi (§3)|`persistenza`, `dominio`|Issue #69, commit `5a5238b`, PR #74 (24/12/2026)|
|Pulizia dei servizi (§4.2)|`servizi`, un test di `cli`|Issue #69, commit `5a5238b`, PR #74 (24/12/2026)|

## 3\. Refactoring dei metodi complessi

La tecnica principale è l'**estrazione di metodo**: ogni blocco con uno scopo riconoscibile diventa un metodo privato con un nome che lo descrive. In un solo caso (§3.5) una selezione a rami è stata sostituita da una tabella di corrispondenza.

|Metodo|CC prima|CC dopo|Righe prima|Righe dopo|
|-|-|-|-|-|
|`SqliteSchedaRepository.applicaDeltaMagazzino`|23|6|69|23|
|`DatabaseManager.eseguiInTransazione`|14|5|55|25|
|`DatabaseManager` (costruttore)|13|2|38|13|
|`InAttesaApprovazioneState.validaModifica`|12|3|25|11|
|`StatoSchedaState.daStato`|11|2|15|8|

La complessità (CC) è misurata prima e dopo con lo stesso strumento (Lizard); i valori iniziali coincidono con la stima del Documento 4. Le righe escludono commenti e righe vuote. Nessuno dei nuovi metodi supera CC 6.

Nei frammenti che seguono `// ...` indica parti omesse.

### 3.1 `applicaDeltaMagazzino`

**Motivo.** Il metodo, che aggiorna le giacenze quando si salva una scheda, faceva da solo cinque cose: raccogliere i codici di un ordine ricevuto, inserire i ricambi mancanti, rilasciare tutti i ricambi di una scheda annullata o non riparabile, impegnare e rilasciare le singole voci, aggiornare la reperibilità dopo la verifica di magazzino. Cicli e condizioni erano annidati fino a quattro livelli, nella parte più delicata per l'integrità dei dati (RQ-02).

**Prima**

```java
Set<String> codiciDaOrdineRicevuto = new LinkedHashSet<>();
if (ordineAcquisto != null \\\&\\\& Boolean.TRUE.equals(ordineAcquisto.isRicevuto())) {
    for (Ricambio r : ordineAcquisto.getRicambiOrdinati()) { /\\\* ... \\\*/ }
}
Set<String> ricambiGiaPresentiSuDb = new LinkedHashSet<>();
for (VoceRicambio voce : preventivo.getVociRicambio()) { /\\\* if/else ... \\\*/ }

if (nuovoIngressoInRilascioGlobale) {
    // ...
} else if (!giaRilasciataSuDb) {
    for (VoceRicambio voce : preventivo.getVociRicambio()) {
        // ...
        if (voce.isImpegnato()
                \\\&\\\& !vociPrecedenti.containsKey(codice)
                \\\&\\\& !codiciDaOrdineRicevuto.contains(codice)
                \\\&\\\& ricambiGiaPresentiSuDb.contains(codice)) {
            impegnaRicambioAtomico(conn, codice);
        }
    }
    // secondo ciclo per i ricambi rimossi
}
if (haUscitaDaVerificaMagazzino(storicoPrecedente, storicoAttuale)) {
    // try, for, due if, tre istruzioni JDBC
}
```

**Dopo**

```java
boolean giaRilasciataSuDb = contieneStatoRilascioGlobale(storicoPrecedente);
boolean rilasciataInMemoria = contieneStatoRilascioGlobaleDaCambi(storicoAttuale);
Set<String> codiciDaOrdineRicevuto = estraiCodiciDaOrdineRicevuto(ordineAcquisto);
Set<String> ricambiGiaPresentiSuDb = assicuraRicambiSuDb(conn, preventivo);

if (rilasciataInMemoria \\\&\\\& !giaRilasciataSuDb) {
    Set<String> daRilasciare = estraiCodiciImpegnati(vociPrecedenti);
    if (!daRilasciare.isEmpty()) {
        rilasciaRicambi(conn, daRilasciare);
    }
} else if (!giaRilasciataSuDb) {
    applicaImpegniERilasci(conn, preventivo, vociPrecedenti,
            codiciDaOrdineRicevuto, ricambiGiaPresentiSuDb);
}
if (haUscitaDaVerificaMagazzino(storicoPrecedente, storicoAttuale)) {
    aggiornaReperibilitaDopoVerifica(conn, preventivo);
}
```

La condizione composta per riconoscere un nuovo impegno è diventata il metodo `isNuovoImpegnoDaGiacenza`. Il metodo principale ora si legge come l'elenco dei passi, nello stesso ordine di prima.

### 3.2 `eseguiInTransazione`

**Motivo.** Apertura, commit, rollback, ripristino dell'auto-commit e azioni successive al commit erano mescolati in `try` annidati, con il controllo `if (ownTransaction)` ripetuto in cinque punti. Un errore nella gestione delle transazioni è difficile da vedere e tocca tutta la persistenza.

**Prima**

```java
boolean prevAutoCommit = conn.getAutoCommit();
boolean ownTransaction = prevAutoCommit;
if (ownTransaction) { /\\\* apre la transazione \\\*/ }
// ...
try {
    work.execute(conn, targetActions);
    if (ownTransaction) { conn.commit(); }
} catch (SQLException | RuntimeException | Error e) {
    primaryFailure = e;
    if (ownTransaction) {
        activePostCommitActions = null;
        try { conn.rollback(); }
        catch (SQLException rollbackEx) { e.addSuppressed(rollbackEx); }
    }
    throw e;
} finally {
    if (ownTransaction) { /\\\* try/catch su setAutoCommit(true) \\\*/ }
}
if (ownTransaction) { /\\\* ciclo sulle azioni post-commit \\\*/ }
```

**Dopo**

```java
boolean ownTransaction = conn.getAutoCommit();
List<Runnable> targetActions = iniziaTransazione(conn, ownTransaction);
Throwable primaryFailure = null;
try {
    work.execute(conn, targetActions);
    if (ownTransaction) {
        conn.commit();
    }
} catch (SQLException | RuntimeException | Error e) {
    primaryFailure = e;
    gestisciFallimentoTransazione(conn, ownTransaction, e);
    throw e;
} finally {
    ripristinaAutoCommit(conn, ownTransaction, primaryFailure);
}
if (ownTransaction) {
    eseguiAzioniPostCommit();
}
```

Ogni fase ha ora il suo metodo, e in tre casi la condizione diventa una clausola di guardia iniziale che evita un livello di annidamento.

### 3.3 Costruttore di `DatabaseManager`

**Motivo.** Il costruttore validava il percorso, controllava che fosse relativo (RQ-06), creava la cartella e componeva l'URL JDBC: troppe responsabilità per un costruttore, con regole di validazione difficili da isolare.

**Prima**

```java
Objects.requireNonNull(relativePathOrMemory, "Percorso database obbligatorio");
if (relativePathOrMemory.isBlank() || /\\\* ... \\\*/) { throw /\\\* ... \\\*/; }
if (":memory:".equals(relativePathOrMemory)) {
    // ...
} else {
    if (relativePathOrMemory.startsWith("/") || /\\\* ... \\\*/) { throw /\\\* ... \\\*/; }
    Path path = Paths.get(relativePathOrMemory);
    Path normalized = path.normalize();
    if (path.isAbsolute() || /\\\* altre tre condizioni \\\*/) { throw /\\\* ... \\\*/; }
    Path parent = path.getParent();
    if (parent != null) {
        try { Files.createDirectories(parent); }
        catch (IOException e) { throw /\\\* ... \\\*/; }
    }
    // ...
}
```

**Dopo**

```java
validaPercorsoNonVuoto(relativePathOrMemory);
if (":memory:".equals(relativePathOrMemory)) {
    this.jdbcUrl = "jdbc:sqlite::memory:";
    this.inMemory = true;
} else {
    Path path = validaEPuliziaPercorsoRelativo(relativePathOrMemory);
    creaCartellaPadre(path.getParent());
    this.jdbcUrl = "jdbc:sqlite:" + path.toString().replace('\\\\\\\\', '/');
    this.inMemory = false;
}
inizializzaConnessioneESchema();
```

### 3.4 `validaModifica`

**Motivo.** Il metodo controlla la modifica di un preventivo senza produrre effetti. Conteneva tre controlli indipendenti (ricambi da rimuovere, ricambi da aggiungere, preventivo non vuoto) in sequenza, senza nomi che li distinguessero.

**Prima**

```java
for (Ricambio ricambio : daRimuovere) {
    if (!preventivo.contiene(ricambio)) { throw /\\\* ... \\\*/; }
}
boolean fuoriProduzione = false;
for (Ricambio ricambio : daAggiungere) {
    if (preventivo.contiene(ricambio) \\\&\\\& !daRimuovere.contains(ricambio)) { throw /\\\* ... \\\*/; }
    fuoriProduzione = fuoriProduzione || ricambio.isFuoriProduzione();
}
if (!fuoriProduzione) {
    int vociFinali = /\\\* ... \\\*/;
    BigDecimal costoFinale = costoManodopera != null ? costoManodopera
            : preventivo.getCostoManodopera();
    if (vociFinali == 0 \\\&\\\& costoFinale.signum() <= 0) { throw /\\\* ... \\\*/; }
}
return fuoriProduzione;
```

**Dopo**

```java
validaRimozioni(preventivo, daRimuovere);
boolean fuoriProduzione =
        validaAggiunteEVerificaFuoriProduzione(preventivo, daAggiungere, daRimuovere);
if (!fuoriProduzione) {
    validaPreventivoNonVuoto(preventivo, daAggiungere, daRimuovere, costoManodopera);
}
return fuoriProduzione;
```

### 3.5 `daStato`

**Motivo.** Il metodo ricostruisce l'oggetto stato dal valore salvato. La complessità veniva solo dai dieci rami dello `switch`: il codice era leggibile, ma superava il limite del team.

**Prima**

```java
return switch (stato) {
    case ACCETTATA -> new AccettataState();
    case IN\\\_DIAGNOSI -> new InDiagnosiState();
    // ... altri otto rami
};
```

**Dopo**

```java
private static final Map<StatoScheda, Supplier<StatoSchedaState>> FACTORY\\\_STATI =
        creaFactoryStati();   // EnumMap: stato -> costruttore

public static StatoSchedaState daStato(StatoScheda stato) {
    Objects.requireNonNull(stato, "Lo stato da ricostruire e' obbligatorio.");
    Supplier<StatoSchedaState> factory = FACTORY\\\_STATI.get(stato);
    if (factory == null) {
        throw new IllegalArgumentException("Stato scheda non supportato: " + stato);
    }
    return factory.get();
}
```

**Compromesso.** Lo `switch` su un'enumerazione dava un controllo in compilazione: aggiungendo uno stato senza il suo ramo, il codice non compilava. Con la mappa l'errore emerge solo in esecuzione. A coprire il caso resta un test parametrico che chiama `daStato` su tutti i valori di `StatoScheda` (`StatoSchedaStateTest`, suite descritta nel Documento 5). È il punto da ricordare per lo scenario CC5 (nuovo stato della scheda, Documento 4, §3.6).

## 4\. Pulizia del codice generato

### 4.1 Dopo la generazione (commit `283181a`, 25/11/2026)

Questo primo passaggio serviva soprattutto a far compilare il codice generato.

|Intervento|Motivo|
|-|-|
|`import java.io.\\\*` e `java.util.\\\*` sostituiti da import espliciti|I tipi realmente usati non erano importati|
|Rimossi il metodo `aggiorna` duplicato in `NotificaClienteObserver`, le dichiarazioni `abstract getStato()` ripetute negli stati e i costruttori doppi di `Preventivo` e `Validatore`|Dichiarazioni duplicate o astratte in classi concrete: errori di compilazione|
|Rimosso il campo `totaleCalcolato` di `Preventivo`|Attributo derivato: un valore salvato può divergere da `calcolaTotale()`|
|Aggiunti `@Override`, `final` sul logger e `serialVersionUID`|Controlli del compilatore e dichiarazioni mancanti|

**Prima** (`NotificaClienteObserver`)

```java
import java.io.\\\*;
import java.util.\\\*;
// ...
private static Logger LOGGER = LogManager.getLogger(NotificaClienteObserver.class);

public void aggiorna(SchedaRiparazione scheda, EventoScheda evento) { /\\\* TODO \\\*/ }
// ...
public void aggiorna(SchedaRiparazione scheda, EventoScheda evento) { /\\\* TODO \\\*/ }
```

**Dopo**

```java
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
// ...
private static final Logger LOGGER = LogManager.getLogger(NotificaClienteObserver.class);

@Override
public void aggiorna(SchedaRiparazione scheda, EventoScheda evento) { /\\\* TODO \\\*/ }
```

I `TODO` sono stati sostituiti dai corpi dei metodi nelle fasi di implementazione successive.

### 4.2 Servizi (PR #74)

**Motivo.** Ognuno dei quattro servizi aveva ancora il costruttore pubblico senza argomenti generato da StarUML, accanto a quello vero. Era un costruttore pericoloso: creava un servizio con tutte le dipendenze a `null`, che falliva solo alla prima operazione. Impediva inoltre di dichiarare `final` i campi. I commenti Javadoc vuoti sopra i campi non davano informazioni.

**Prima** (`SchedaService`; lo stesso schema negli altri tre)

```java
/\\\*\\\*
 \\\* Default constructor
 \\\*/
public SchedaService() {
}

/\\\*\\\*
 \\\*
 \\\*/
private SchedaRepository schede;
// ... lo stesso per osservatore e dispositivi
```

**Dopo**

```java
private final SchedaRepository schede;
private final SchedaObserver osservatore;
private final DispositivoRepository dispositivi;
```

Il modello StarUML non richiede modifiche: nei quattro servizi contiene solo il costruttore con le dipendenze.

### 4.3 Test adattato

`MenuPrincipaleTest` costruiva il menu con i quattro costruttori rimossi, quindi con servizi non funzionanti. Ora usa lo stesso assemblaggio dell'applicazione, con un database in memoria.

**Prima**

```java
MenuPrincipale menu = App.creaMenuPrincipale(
        new Scanner(in, StandardCharsets.UTF\\\_8), out,
        new ClienteService(), new SchedaService(),
        new PreventivoService(), new MagazzinoService());
menu.avvia();
```

**Dopo**

```java
try (App.ContestoApplicazione contesto = App.creaApplicazione(
        ":memory:", new Scanner(in, StandardCharsets.UTF\\\_8), out)) {
    contesto.getMenuPrincipale().avvia();
}
```

## 5\. Verifica

* **Comportamento invariato:** il refactoring e la pulizia sono stati verificati con la suite descritta nel Documento 5. L'unico test modificato è quello del §4.3, per il motivo indicato.
* **Obiettivo raggiunto:** nessun metodo supera CC 10, come confermato sul codice finale da JaCoCo e CK (`METRICHE\\\_E\\\_COPERTURA.md`).
* **Revisione:** le modifiche sono state sviluppate su un branch dedicato e integrate in `main` con la PR #74.

## 6\. Modifiche successive agli stessi metodi

I frammenti del §3 mostrano il codice al commit `5a5238b`. In seguito la PR #75 (issue #63, manutenzione **correttiva**) e la issue #70 hanno corretto difetti anche in alcuni di questi punti, per esempio le transazioni annidate, i controlli sul percorso del database e sui ricambi nulli. Il codice attuale è quindi in parte diverso, ma tutti i metodi restano entro il limite: al 27/12/2026 `applicaDeltaMagazzino` ha CC 6, `eseguiInTransazione` 7, `applicaImpegniERilasci` 7.

## 7\. Debito tecnico residuo

|Punto|Situazione|Proposta|
|-|-|-|
|Commenti generati|La pulizia ha riguardato i servizi. In `src/main/java` restano 74 blocchi Javadoc vuoti in 24 file e 26 commenti «Default constructor»|Rimuoverli o completarli in un intervento dedicato|
|Costruttori vuoti generati|Alcuni non sono mai chiamati, per esempio `Cliente()`, `VoceRicambio()`, `CambioStato()`|Verificare e rimuovere quelli inutili|
|Metodi al limite|`salvaPreventivoERicambi` e `InAttesaApprovazioneState.modificaPreventivo` hanno CC 10|Scomporli alla prossima modifica|
|Nome che rivela due compiti|`validaAggiunteEVerificaFuoriProduzione` valida e insieme calcola un risultato|Separare le due cose se il metodo cresce|



