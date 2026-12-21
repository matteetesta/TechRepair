# Tech Repair

Sistema per la gestione del flusso di lavoro di un'officina di riparazione di dispositivi elettronici, sviluppato per il corso di **Ingegneria del Software** (AA 2026/27 — Università degli Studi di Bergamo).

## Panoramica del sistema

**Tech Repair** supporta l'intero ciclo di vita di una riparazione, dall'accettazione del dispositivo al bancone fino alla riconsegna al cliente, coordinando il passaggio di consegne tra tre attori:

- **Tecnico Riparatore:** registra o ricerca cliente e dispositivo, apre la scheda di riparazione (con incasso anticipato della diagnosi e generazione della ricevuta di ingresso), inserisce la diagnosi tecnica, compone o modifica il preventivo, registra l'approvazione o il rifiuto del cliente, esegue la riparazione e gestisce la riconsegna con calcolo del saldo finale o del rimborso.
- **Responsabile Magazzino:** gestisce il catalogo dei ricambi (inserimento di nuovi componenti e rifornimento delle giacenze), verifica la reperibilità dei pezzi esauriti richiesti nei preventivi e gestisce gli ordini di acquisto verso i fornitori dopo l'approvazione del cliente.
- **Cliente:** attore esterno che interagisce con l'officina tramite il Tecnico Riparatore e riceve notifiche simulate nei punti chiave del processo (invio o modifica del preventivo, impossibilità di riparare per ricambio fuori produzione, riparazione completata).

## Documentazione del progetto

La documentazione ufficiale e i modelli UML si trovano nella cartella [`Documenti/`](Documenti/):

- **[Documento 1 – Project Plan](Documenti/Project%20plan%20%E2%80%93%20Tech%20Repair%20(gestione%20officina).md):** pianificazione del progetto, modello di processo, analisi dei rischi, work package, stima oraria e calendario degli sprint.
- **[Documento 2 – Gestione del progetto](Documenti/TR_GestioneProgetto_Documento2.md):** ciclo di vita iterativo e incrementale, piano di Configuration Management (IEEE 828), organizzazione del team e consuntivo degli sprint.
- **[Documento 3 – Specifica dei Requisiti (IEEE 830)](Documenti/TR_Requisiti_Documento3.md):** elicitazione dei requisiti, scenari d'uso, requisiti funzionali e non funzionali, attributi di qualità, casi d'uso, modello del dominio e matrice di tracciabilità.
- **Modelli e diagrammi UML** ([`Documenti/TR_DiagramsUML.mdj`](Documenti/TR_DiagramsUML.mdj)):
  - **Use Case:** [`useCaseDiagram.svg`](Documenti/Immagini/useCaseDiagram.svg) — `TechRepair › useCase › useCaseDiagram`
  - **Class Diagram del Dominio:** [`classDiagramDominio.svg`](Documenti/Immagini/classDiagramDominio.svg) — `TechRepair › classDiagramDominio › classDiagramDominio`
  - **Class Diagram di Design:**
    - [`classDiagramDesignEntita.svg`](Documenti/Immagini/classDiagramDesignEntita.svg) — `TechRepair › design › classDiagramDesignEntita`
    - [`classDiagramDesignEnumValidatoreEccezioni.svg`](Documenti/Immagini/classDiagramDesignEnumValidatoreEccezioni.svg) — `TechRepair › design › classDiagramDesignEnumValidatoreEccezioni`
    - [`classDiagramDesignState.svg`](Documenti/Immagini/classDiagramDesignState.svg) — `TechRepair › design › classDiagramDesignState`
    - [`classDiagramDesignStrategyObserver.svg`](Documenti/Immagini/classDiagramDesignStrategyObserver.svg) — `TechRepair › design › classDiagramDesignStrategyObserver`
    - [`classDiagramDesignServizi.svg`](Documenti/Immagini/classDiagramDesignServizi.svg) — `TechRepair › design › classDiagramDesignServizi`
  - **State Machine:** [`stateMachineSchedaRiparazione.svg`](Documenti/Immagini/stateMachineSchedaRiparazione.svg) — `TechRepair › design › it › unibg › techrepair › dominio › SchedaRiparazione › smSchedaRiparazione › stateMachineSchedaRiparazione`
  - **Sequence Diagram:**
    - [`sequenceAccettazione.svg`](Documenti/Immagini/sequenceAccettazione.svg) — `TechRepair › Accettazione e creazione scheda › Accettazione e creazione scheda › sequenceAccettazione`
    - [`sequencePreventivo.svg`](Documenti/Immagini/sequencePreventivo.svg) — `TechRepair › Preventivo con verifica magazzino › Preventivo con verifica magazzino › sequencePreventivo`
    - [`sequenceConsegna.svg`](Documenti/Immagini/sequenceConsegna.svg) — `TechRepair › Consegna e pagamento › Consegna e pagamento › sequenceConsegna`
    - [`sequenceOrdinePezzoRicambio.svg`](Documenti/Immagini/sequenceOrdinePezzoRicambio.svg) — `TechRepair › Ordina pezzo di ricambio › Ordina pezzo di ricambio › sequenceOrdinePezzoRicambio`
  - **Activity Diagram:** [`activityOfficina.svg`](Documenti/Immagini/activityOfficina.svg) — `TechRepair › Flusso officina › activityOfficina`
  - **Communication Diagram:** [`communicationPezzoNonInMagazzino.svg`](Documenti/Immagini/communicationPezzoNonInMagazzino.svg) — `TechRepair › Pezzo non in magazzino › Pezzo non in magazzino › communicationPezzoNonInMagazzino`
- **[Specifica Logica e Funzionale (documento interno)](Documenti/Interni/Specifica%20Logica%20e%20Funzionale%20%E2%80%93%20Tech%20Repair.md):** dettaglio operativo di regole contabili, gestione scorte, macchina a stati della scheda e regole di validazione.
- **Codice sorgente:** progetto Maven Java in [`Codice/techrepair/`](Codice/techrepair/).

## Struttura del repository

```text
TechRepair/
├── Codice/
│   └── techrepair/                                         # Progetto Maven Java
│       ├── pom.xml                                         # Configurazione Maven e dipendenze (Log4j2, JUnit, SQLite)
│       └── src/
│           └── main/
│               ├── java/it/unibg/techrepair/
│               │   ├── App.java                            # Entrypoint applicativo
│               │   ├── dominio/                            # Entità e stati (SchedaRiparazione, Preventivo, Ricambio, State)
│               │   ├── notifica/                           # Osservatore notifiche simulate (NotificaClienteObserver)
│               │   ├── persistenza/                        # Layer database embedded (da implementare)
│               │   ├── repository/                         # Interfacce repository (Cliente, Dispositivo, Scheda, Ricambio, Ordine)
│               │   ├── saldo/                              # Pattern Strategy per il calcolo del saldo/rimborso
│               │   └── servizi/                            # Servizi applicativi (Accettazione, Preventivo, Magazzino, Scheda, ecc.)
│               └── resources/
│                   └── log4j2.xml                          # Configurazione logging Log4j2
├── Documenti/
│   ├── Project plan – Tech Repair (gestione officina).md   # Documento 1 – Project Plan
│   ├── TR_GestioneProgetto_Documento2.md                   # Documento 2 – Gestione del progetto
│   ├── TR_Requisiti_Documento3.md                          # Documento 3 – Specifica dei Requisiti (IEEE 830)
│   ├── TR_DiagramsUML.mdj                                  # Progetto StarUML (14 diagrammi UML)
│   ├── Immagini/                                           # Esportazioni SVG dei diagrammi UML
│   │   ├── useCaseDiagram.svg                              # Use Case Diagram
│   │   ├── classDiagramDominio.svg                         # Class Diagram del Dominio
│   │   ├── classDiagramDesignEntita.svg                    # Class Diagram di Design – Entità
│   │   ├── classDiagramDesignEnumValidatoreEccezioni.svg   # Class Diagram di Design – Enum, Validatore, Eccezioni
│   │   ├── classDiagramDesignState.svg                     # Class Diagram di Design – Pattern State
│   │   ├── classDiagramDesignStrategyObserver.svg          # Class Diagram di Design – Strategy e Observer
│   │   ├── classDiagramDesignServizi.svg                   # Class Diagram di Design – Servizi e Repository
│   │   ├── stateMachineSchedaRiparazione.svg               # State Machine della scheda di riparazione
│   │   ├── sequenceAccettazione.svg                       # Sequence Diagram – Accettazione e creazione scheda
│   │   ├── sequencePreventivo.svg                          # Sequence Diagram – Preventivo con verifica magazzino
│   │   ├── sequenceConsegna.svg                            # Sequence Diagram – Consegna e pagamento
│   │   ├── sequenceOrdinePezzoRicambio.svg                 # Sequence Diagram – Ordina pezzo di ricambio
│   │   ├── activityOfficina.svg                            # Activity Diagram – Flusso officina
│   │   └── communicationPezzoNonInMagazzino.svg            # Communication Diagram – Scenario S2 (pezzo non in magazzino)
│   └── Interni/
│       └── Specifica Logica e Funzionale – Tech Repair.md  # Regole operative, contabili e di stato
└── README.md                                               # Panoramica e mappa del repository
```

## Team e ruoli

| Membro | GitHub | Ruolo | Responsabilità principali |
| :--- | :--- | :--- | :--- |
| **Matteo Testa** | [@matteetesta](https://github.com/matteetesta) | Project Manager e Configuration Manager | Pianificazione, gestione board e issue, configurazione repository, registro ore |
| **Alice Rota** | [@alicerota05](https://github.com/alicerota05) | Analista dei requisiti | Elicitazione e specifica dei requisiti, casi d'uso, scenari e flussi di eccezione |
| **Mattia Maggioni** | [@Tia0210](https://github.com/Tia0210) | Architetto | Architettura del sistema, modellazione UML e design pattern |
| **Alessandro Benigni** | [@AleBenUni](https://github.com/AleBenUni) | Responsabile sviluppo e test | Implementazione, test di unità, copertura e metriche |
