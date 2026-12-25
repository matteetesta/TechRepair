# Report copertura JaCoCo e metriche di codice — Tech Repair

Misurazioni raccolte per l'Issue `#70` sul codice finale di `src/main/java` (60 file sorgenti, 66 tipi compilati incluse inner class) e sull'intera suite di **385 test JUnit 5** (56 container, 0 fallimenti), a supporto del Documento 4 (Design finale, `#66`) e del Documento 5 (Testing, `#67`).

## 1. Strumenti e configurazione Maven

- **Copertura del codice:** **JaCoCo `0.8.16`** configurato in [pom.xml](pom.xml) tramite `jacoco-maven-plugin` (`prepare-agent` + `report` in fase `test`). Eseguendo `mvn test` il report HTML/CSV/XML viene generato automaticamente in `target/site/jacoco/`.
- **Metriche di classe e metodo (CBO, WMC, DIT, NOC, RFC, LCOM, LCOM*, LOC, CC):** **CK `0.7.0`** (`com.github.mauricioaniche:ck`, analisi AST su `src/main/java`), incrociate per la complessità ciclomatica con i contatori bytecode di **JaCoCo `0.8.16`**.
- **Metriche di package (`Nc`, `Na`, `A`, `Ca`, `Ce`, `I`, `D`, cicli):** **`jdeps` (JDK 27, `--multi-release 17 -verbose:class -filter:none`)** + **`javap`** sui `.class` compilati Java 17, oltre al controllo automatico di `VerificaCicliPackageTest`.
  > **Nota su JDepend `2.9.1`:** è stato eseguito anche `JDepend 2.9.1` (esito: `0` cicli), ma lo strumento — fermo al formato bytecode Java 5 — non riconosce il tag `CONSTANT_InvokeDynamic` (constant pool tag `18`, usato da Java 17 per lambda e concatenazione stringhe) e salta quindi le classi che lo contengono (`cli`, parte di `persistenza`, `servizi` e `dominio`). I valori completi su tutti gli 8 package sono perciò stati calcolati in modo esatto sul bytecode compilato tramite `jdeps` + `javap`.

## 2. Copertura del codice (JaCoCo `0.8.16`)

Esecuzione su **385/385 test JUnit 5** (`57` classi eseguibili analizzate; le 5 interfacce `repository` e l'interfaccia `SchedaObserver` non hanno istruzioni eseguibili).

| Package | Istruzioni | Branch | Righe | Metodi | Righe coperte / totali | Branch coperti / totali |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `app` | 83,94% | 75,00% | 73,33% | 83,33% | 44 / 60 | 3 / 4 |
| `cli` | 96,16% | 81,20% | 93,05% | 97,20% | 629 / 676 | 203 / 250 |
| `dominio` | 96,57% | 91,04% | 96,52% | 97,32% | 832 / 862 | 315 / 346 |
| `notifica` | 91,75% | 64,29% | 95,12% | 100,00% | 39 / 41 | 18 / 28 |
| `persistenza` | 91,91% | 75,57% | 90,30% | 94,92% | 801 / 887 | 266 / 352 |
| `saldo` | 100,00% | 100,00% | 100,00% | 100,00% | 13 / 13 | 2 / 2 |
| `servizi` | 96,12% | 86,25% | 95,90% | 96,97% | 257 / 268 | 69 / 80 |
| **Totale** | **94,63%** | **82,49%** | **93,16%** | **96,41%** | **2615 / 2807** | **876 / 1062** |

- **Istruzioni coperte:** `10492 / 11087` (**94,63%**).
- **Righe coperte:** `2615 / 2807` (**93,16%**).
- **Branch coperti:** `876 / 1062` (**82,49%**).
- **Metodi coperti:** `564 / 585` (**96,41%**).
- **Righe non coperte residue (`192` su `2.807`):** concentrate quasi esclusivamente nei rami difensivi di errore fatale (`catch (SQLException)` su rollback/chiusura connessione in `DatabaseManager`, `catch (RuntimeException)` fatale in `App.main`/`creaApplicazione`, costruttori no-arg/cause delle eccezioni custom).

## 3. Metriche di package (`Nc`, `Na`, `A`, `Ca`, `Ce`, `I`, `D` e cicli)

### 3.1 Dipendenze interne di progetto (a livello di classe, confrontabile con Documento 4 §4.3)

`Nc` = tipi top-level del package; `Na` = interfacce e classi astratte; `A = Na / Nc`; `Ca` = classi esterne del progetto che dipendono dal package; `Ce` = classi esterne del progetto da cui il package dipende; `I = Ce / (Ca + Ce)`; `D = |A + I - 1|`.

| Package | Nc | Na | A | Ca (classi) | Ce (classi) | I | D | Dipendenze verso altri package |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| `app` | 1 | 0 | 0,00 | 0 | 18 | 1,00 | 0,00 | `cli`, `dominio`, `notifica`, `persistenza`, `repository`, `servizi` |
| `cli` | 4 | 0 | 0,00 | 1 | 23 | 0,96 | 0,04 | `dominio`, `servizi` |
| `dominio` | 32 | 2 | 0,06 | 20 | 4 | 0,17 | 0,77 | `saldo` |
| `notifica` | 1 | 0 | 0,00 | 1 | 6 | 0,86 | 0,14 | `dominio` |
| `persistenza` | 8 | 0 | 0,00 | 1 | 21 | 0,95 | 0,05 | `dominio`, `repository` |
| `repository` | 5 | 5 | 1,00 | 10 | 6 | 0,38 | 0,38 | `dominio` |
| `saldo` | 4 | 1 | 0,25 | 5 | 0 | 0,00 | 0,75 | *(nessuna)* |
| `servizi` | 5 | 0 | 0,00 | 5 | 21 | 0,81 | 0,19 | `dominio`, `repository` |

### 3.2 Definizione JDepend a livello di package (progetto e completo con JDK/librerie)

| Package | Ca (pkg prog.) | Ce (pkg prog.) | I (prog.) | Ce (tutti i pkg) | I (completo) | Librerie esterne / JDK principali |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| `app` | 0 | 6 | 1,00 | 10 | 1,00 | `java.*`, `org.apache.logging.log4j` |
| `cli` | 1 | 2 | 0,67 | 10 | 0,91 | `java.*`, `org.apache.logging.log4j` |
| `dominio` | 6 | 1 | 0,14 | 9 | 0,60 | solo `java.*` |
| `notifica` | 1 | 1 | 0,50 | 6 | 0,86 | `java.*`, `org.apache.logging.log4j` |
| `persistenza` | 1 | 2 | 0,67 | 11 | 0,92 | `java.sql`, `java.nio.file`, `java.*` |
| `repository` | 3 | 1 | 0,25 | 3 | 0,50 | solo `java.*` |
| `saldo` | 1 | 0 | 0,00 | 3 | 0,75 | solo `java.*` |
| `servizi` | 2 | 2 | 0,50 | 10 | 0,83 | `java.*`, `org.apache.logging.log4j` |

- **Cicli tra package:** **`0`** (confermato da `jdeps`, `JDepend 2.9.1` e `VerificaCicliPackageTest`).
- **Archi nel grafo dei package di progetto:** `15` (tutti ammessi dalla tabella architetturale §3.3.1 del Documento 4; `dominio` e `saldo` restano i package più stabili con `I = 0,17` e `I = 0,00`, `app` ha `Ca = 0` e `I = 1,00`, `java.sql` è confinato esclusivamente in `persistenza`).

## 4. Complessità ciclomatica e dimensioni (CK `0.7.0` e JaCoCo `0.8.16`)

- **JaCoCo `0.8.16` (bytecode):** `585` metodi analizzati, media **`1,91`**, massimo **`10`**, metodi sopra soglia (`> 10`): **`0`**.
- **CK `0.7.0` (AST):** `530` metodi analizzati, media **`2,00`**, massimo **`10`**, metodi sopra soglia (`> 10`): **`0`**.
- I 5 metodi che superavano la soglia di McCabe (`10`) al 20/12/2026 (`23, 14, 13, 12, 11`) sono stati tutti rifattorizzati sotto soglia (PR `#74` / Issue `#69`).

### 4.1 Distribuzione LOC per package (CK `0.7.0`)

| Package | File | LOC (CK, incluse inner class) | Max CBO | Max RFC |
| --- | ---: | ---: | ---: | ---: |
| `app` | 1 | 141 | 20 | 15 |
| `cli` | 4 | 922 | 14 | 88 |
| `dominio` | 32 | 1386 | 15 | 43 |
| `notifica` | 1 | 57 | 8 | 23 |
| `persistenza` | 8 | 1235 | 21 | 139 |
| `repository` | 5 | 26 | 2 | 0 |
| `saldo` | 4 | 29 | 1 | 5 |
| `servizi` | 5 | 396 | 16 | 62 |
| **Totale** | **60** | **4192** | **21** | **139** |

### 4.2 Metodi con complessità ciclomatica più alta (soglia massima: `10`)

| Classe | Metodo | CC (JaCoCo) | CC (CK) | LOC (CK) |
| --- | --- | ---: | ---: | ---: |
| `persistenza.SqliteSchedaRepository` | `salvaPreventivoERicambi` | 10 | 10 | 57 |
| `dominio.InAttesaApprovazioneState` | `modificaPreventivo` | 10 | 10 | 29 |
| `cli.MenuTecnico` | `selezionaORegistraDispositivo` | 8 | 8 | 24 |
| `dominio.InVerificaMagazzinoState` | `segnalaFuoriProduzione` | 8 | 8 | 17 |
| `dominio.Validatore` | `validaCoerenzaGiacenza` | 8 | 8 | 14 |
| `persistenza.DatabaseManager` | `eseguiInTransazione` | 4 | 7 | 43 |
| `cli.MenuMagazzino` | `inserisciRicambio` | 7 | 7 | 31 |
| `cli.MenuTecnico` | `modificaPreventivo` | 7 | 7 | 23 |
| `persistenza.SqliteSchedaRepository` | `applicaImpegniERilasci` | 7 | 7 | 22 |
| `dominio.Pagamento` | `validaCoerenzaSegno` | 7 | 7 | 11 |

## 5. Metriche CK per classe (`CBO`, `WMC`, `DIT`, `NOC`, `RFC`, `LCOM`, `LCOM*`, `LOC`)

Valori estratti con **CK `0.7.0`** su tutte le 60 classi/interfacce/enum top-level di `src/main/java` (nota: in CK, `WMC` è la somma delle complessità ciclomatiche dei metodi della classe; `LCOM` è LCOM1 di Chidamber-Kemerer e `LCOM*` è la variante normalizzata Henderson-Sellers in `[0, 1]`).

| Classe | Tipo | CBO | WMC | DIT | NOC | RFC | LCOM | LCOM* | LOC |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `app.App` | class | 20 | 14 | 1 | 0 | 15 | 26 | 0,81 | 104 |
| `cli.ConsoleIO` | class | 14 | 68 | 1 | 0 | 88 | 143 | 0,78 | 223 |
| `cli.MenuMagazzino` | class | 11 | 68 | 1 | 0 | 58 | 0 | 0,69 | 277 |
| `cli.MenuPrincipale` | class | 8 | 11 | 1 | 0 | 15 | 0 | 0,56 | 57 |
| `cli.MenuTecnico` | class | 13 | 74 | 1 | 0 | 86 | 0 | 0,73 | 365 |
| `dominio.AccettataState` | class | 7 | 6 | 2 | 0 | 5 | 15 | 0,00 | 25 |
| `dominio.AnnullataState` | class | 5 | 4 | 2 | 0 | 2 | 6 | 0,00 | 13 |
| `dominio.CambioStato` | class | 1 | 4 | 1 | 0 | 2 | 0 | 0,25 | 16 |
| `dominio.ChiusaState` | class | 3 | 3 | 2 | 0 | 2 | 3 | 0,00 | 10 |
| `dominio.Cliente` | class | 2 | 11 | 1 | 0 | 6 | 21 | 0,73 | 50 |
| `dominio.DatiNonValidiException` | class | 0 | 2 | 4 | 0 | 0 | 1 | 1,00 | 8 |
| `dominio.Dispositivo` | class | 6 | 25 | 1 | 0 | 15 | 41 | 0,75 | 85 |
| `dominio.EventoScheda` | enum | 0 | 0 | 1 | 0 | 0 | 0 | 0,00 | 1 |
| `dominio.InAttesaApprovazioneState` | class | 15 | 34 | 2 | 0 | 31 | 45 | 0,00 | 103 |
| `dominio.InAttesaRicambiState` | class | 7 | 12 | 2 | 0 | 16 | 6 | 0,00 | 40 |
| `dominio.InDiagnosiState` | class | 12 | 13 | 2 | 0 | 14 | 36 | 0,00 | 44 |
| `dominio.InRiparazioneState` | class | 5 | 4 | 2 | 0 | 3 | 6 | 0,00 | 13 |
| `dominio.InVerificaMagazzinoState` | class | 10 | 20 | 2 | 0 | 14 | 21 | 0,00 | 53 |
| `dominio.NonRiparabileState` | class | 5 | 4 | 2 | 0 | 3 | 6 | 0,00 | 14 |
| `dominio.OperazioneNonConsentitaException` | class | 1 | 3 | 4 | 0 | 0 | 3 | 1,00 | 11 |
| `dominio.OrdineAcquisto` | class | 6 | 23 | 1 | 0 | 8 | 4 | 0,64 | 75 |
| `dominio.Pagamento` | class | 4 | 15 | 1 | 0 | 9 | 0 | 0,56 | 47 |
| `dominio.Preventivo` | class | 7 | 76 | 1 | 0 | 37 | 118 | 0,78 | 242 |
| `dominio.QualitaRicambio` | enum | 0 | 0 | 1 | 0 | 0 | 0 | 0,00 | 1 |
| `dominio.Reperibilita` | enum | 0 | 0 | 1 | 0 | 0 | 0 | 0,00 | 1 |
| `dominio.Ricambio` | class | 6 | 34 | 1 | 0 | 12 | 24 | 0,72 | 110 |
| `dominio.RiparataState` | class | 5 | 4 | 2 | 0 | 2 | 6 | 0,00 | 13 |
| `dominio.SchedaObserver` | interface | 2 | 1 | 1 | 0 | 0 | 0 | 0,00 | 3 |
| `dominio.SchedaRiparazione` | class | 15 | 56 | 1 | 0 | 43 | 897 | 0,91 | 195 |
| `dominio.StatoOrdine` | enum | 0 | 0 | 1 | 0 | 0 | 0 | 0,00 | 1 |
| `dominio.StatoPreventivo` | enum | 0 | 0 | 1 | 0 | 0 | 0 | 0,00 | 1 |
| `dominio.StatoScheda` | enum | 0 | 0 | 1 | 0 | 0 | 0 | 0,00 | 1 |
| `dominio.StatoSchedaState` | class | 11 | 29 | 1 | 10 | 13 | 323 | 0,92 | 101 |
| `dominio.StatoVoce` | enum | 0 | 0 | 1 | 0 | 0 | 0 | 0,00 | 1 |
| `dominio.TipoPagamento` | enum | 0 | 0 | 1 | 0 | 0 | 0 | 0,00 | 1 |
| `dominio.Validatore` | class | 3 | 31 | 1 | 0 | 12 | 55 | 0,91 | 82 |
| `dominio.VoceRicambio` | class | 2 | 8 | 1 | 0 | 3 | 0 | 0,36 | 25 |
| `notifica.NotificaClienteObserver` | class | 8 | 22 | 1 | 0 | 23 | 19 | 0,71 | 57 |
| `persistenza.DatabaseManager` | class | 5 | 72 | 1 | 0 | 57 | 258 | 0,91 | 301 |
| `persistenza.JdbcHelper` | class | 7 | 25 | 1 | 0 | 50 | 91 | 0,00 | 161 |
| `persistenza.PersistenzaException` | class | 0 | 2 | 4 | 0 | 0 | 1 | 1,00 | 9 |
| `persistenza.SqliteClienteRepository` | class | 7 | 7 | 1 | 0 | 17 | 0 | 0,25 | 43 |
| `persistenza.SqliteDispositivoRepository` | class | 6 | 7 | 1 | 0 | 17 | 0 | 0,00 | 48 |
| `persistenza.SqliteOrdineRepository` | class | 10 | 18 | 1 | 0 | 36 | 15 | 0,57 | 104 |
| `persistenza.SqliteRicambioRepository` | class | 4 | 7 | 1 | 0 | 14 | 0 | 0,00 | 41 |
| `persistenza.SqliteSchedaRepository` | class | 21 | 118 | 1 | 0 | 139 | 677 | 0,89 | 522 |
| `repository.ClienteRepository` | interface | 1 | 2 | 1 | 0 | 0 | 1 | 0,00 | 4 |
| `repository.DispositivoRepository` | interface | 1 | 3 | 1 | 0 | 0 | 3 | 0,00 | 5 |
| `repository.OrdineRepository` | interface | 1 | 3 | 1 | 0 | 0 | 3 | 0,00 | 5 |
| `repository.RicambioRepository` | interface | 1 | 3 | 1 | 0 | 0 | 3 | 0,00 | 5 |
| `repository.SchedaRepository` | interface | 2 | 5 | 1 | 0 | 0 | 10 | 0,00 | 7 |
| `saldo.CalcoloSaldoStrategy` | interface | 0 | 1 | 1 | 0 | 0 | 0 | 1,00 | 4 |
| `saldo.RimborsoNonRiparabileStrategy` | class | 1 | 2 | 1 | 0 | 2 | 1 | 0,00 | 7 |
| `saldo.SaldoRiparazioneCompletataStrategy` | class | 1 | 3 | 1 | 0 | 5 | 1 | 0,00 | 11 |
| `saldo.SaldoSchedaAnnullataStrategy` | class | 1 | 2 | 1 | 0 | 1 | 1 | 0,00 | 7 |
| `servizi.ClienteService` | class | 8 | 11 | 1 | 0 | 16 | 0 | 0,53 | 49 |
| `servizi.ElementoNonTrovatoException` | class | 0 | 2 | 4 | 0 | 0 | 1 | 1,00 | 8 |
| `servizi.MagazzinoService` | class | 15 | 24 | 1 | 0 | 32 | 0 | 0,58 | 98 |
| `servizi.PreventivoService` | class | 8 | 14 | 1 | 0 | 16 | 0 | 0,58 | 66 |
| `servizi.SchedaService` | class | 16 | 38 | 1 | 0 | 62 | 84 | 0,72 | 162 |

### 5.1 Lettura sintetica delle metriche CK

- **CBO (Coupling Between Objects):** picco in `SqliteSchedaRepository` (`21`) e `App` (`20`), entrambi fisiologici per il loro ruolo (il primo ricostruisce e persiste l'intero aggregato `SchedaRiparazione` con preventivo, voci, ordine, pagamenti e delta magazzino; il secondo è il composition root dell'applicazione). Tra i servizi il massimo è `SchedaService` (`16`) e `MagazzinoService` (`15`), allineato al numero di entità orchestrate.
- **RFC (Response For a Class):** i valori più alti sono in `SqliteSchedaRepository` (`139`), `ConsoleIO` (`88`), `MenuTecnico` (`86`), `SchedaService` (`62`), `MenuMagazzino` (`58`) e `DatabaseManager` (`56`), che coordinano rispettivamente query JDBC, I/O testuale e use case applicativi.
- **LCOM / LCOM\*:** le classi di stato (`*State`), i repository più focalizzati (`SqliteClienteRepository`, `SqliteDispositivoRepository`, `SqliteRicambioRepository`) e le strategie `saldo` mostrano coesione elevata (`LCOM` basso o `0`). I valori elevati di `LCOM` in `SchedaRiparazione` (`897`, `LCOM* = 0,91`), `SqliteSchedaRepository` (`677`, `LCOM* = 0,89`) e `StatoSchedaState` (`323`, `LCOM* = 0,92`) sono attesi: `SchedaRiparazione` espone molti getter e 18 metodi di delega pura al pattern State, `StatoSchedaState` dichiara i 18 metodi di default stateless senza campi di istanza condivisi e `SqliteSchedaRepository` raccoglie numerosi helper `static` di persistenza.
- **DIT e NOC:** la gerarchia applicativa rimane piatta (`DIT = 1–2` per tutte le classi di dominio/servizi/persistenza/CLI; `DIT = 4` solo per le 4 eccezioni che estendono `RuntimeException`). L'unica gerarchia rilevante è `StatoSchedaState` con `NOC = 10` (i 10 stati della macchina a stati).
