# Aruba Interview

## Piattaforma di emissione di documenti commerciali

Progetto sviluppato nell'ambito della prova tecnica per la posizione di **Java Developer Senior**.

L'obiettivo è realizzare una piattaforma a microservizi per la gestione delle organizzazioni e delle relative
abilitazioni, l'emissione di documenti commerciali e la pubblicazione di eventi destinati a sistemi esterni.

Il progetto è stato sviluppato con Java 21 e Spring Boot 3, utilizzando MySQL per la persistenza e Kafka per la
comunicazione asincrona tra i servizi.

> **Stato del progetto:** sono stati sviluppati i servizi Account e Receipt, concentrando il lavoro sulla gestione delle
> abilitazioni, sull'emissione e consultazione dei documenti e sulla coerenza dei dati persistiti. Alcune funzionalità
> previste dalla consegna non sono state implementate, principalmente per il tempo disponibile. Le relative valutazioni
> progettuali sono documentate nelle sezioni seguenti.

## Indice

- [Obiettivi e stato di implementazione](#obiettivi-e-stato-di-implementazione)
- [Architettura](#architettura)
- [Struttura del repository](#struttura-del-repository)
- [Scelte progettuali](#scelte-progettuali)
- [Avvio dell'intero sistema](#avvio-dellintero-sistema)
- [Documentazione e test](#documentazione-e-test)
- [Funzionalità non implementate e sviluppi futuri](#funzionalità-non-implementate-e-sviluppi-futuri)
- [Utilizzo dell'intelligenza artificiale](#utilizzo-dellintelligenza-artificiale)
- [Considerazioni finali](#considerazioni-finali)

## Obiettivi e stato di implementazione

La soluzione è stata organizzata in servizi indipendenti dal punto di vista applicativo, con responsabilità distinte.

| Ambito   | Funzionalità                                                        | Stato                          |
|----------|---------------------------------------------------------------------|--------------------------------|
| Account  | Registrazione e consultazione delle organizzazioni                  | Implementato                   |
| Account  | Gestione delle abilitazioni ai prodotti                             | Implementato                   |
| Account  | Idempotenza delle operazioni di aggiornamento                       | Implementato                   |
| Account  | Generazione e pubblicazione degli eventi tramite Outbox             | Implementato                   |
| Receipts | Emissione dei documenti commerciali                                 | Implementato                   |
| Receipts | Recupero e consultazione dei documenti                              | Implementato                   |
| Receipts | Annullamento tramite documento collegato all'originale              | Implementato                   |
| Receipts | Persistenza transazionale di documento, righe, idempotenza e Outbox | Implementato                   |
| Receipts | Chiusura giornaliera e trasmissione a un servizio esterno           | Non implementato               |
| CRM      | Consumo degli eventi e storico acquisti su MongoDB                  | Non implementato (facoltativo) |

Per i dettagli implementativi e le API dei singoli servizi:

- [Account-Service](account-service/README.md)
- [Receipt-Service](receipt-service/README.md)

## Architettura

Il sistema è composto da due microservizi applicativi, un modulo Maven condiviso e un'infrastruttura locale gestita
tramite Docker Compose.

```text
                         ┌─────────────────────┐
                         │       Client        │
                         └──────────┬──────────┘
                                    │
                   ┌────────────────┴────────────────┐
                   │                                 │
          ┌────────▼────────┐               ┌────────▼────────┐
          │ Account-Service │               │ Receipt-Service │
          │                 │◄──────────────│                 │
          │ Organizations  │  REST API     │ Receipts        │
          │ Products        │               │ Issuance        │
          │ Authorizations  │               │ Cancellation    │
          └────────┬────────┘               └────────┬────────┘
                   │                                 │
          ┌────────▼────────┐               ┌────────▼────────┐
          │ MySQL           │               │ MySQL           │
          │ aruba_account   │               │ aruba_receipt   │
          └────────┬────────┘               └────────┬────────┘
                   │                                 │
                   └───────────────┬─────────────────┘
                                   │
                              ┌────▼────┐
                              │  Kafka  │
                              └─────────┘
```

Il diagramma rappresenta le responsabilità e le principali interazioni logiche. Nell'ambiente Docker locale i due
database logici sono ospitati sulla stessa istanza MySQL.

### Componenti principali

- **Account-Service**: gestisce organizzazioni, prodotti e abilitazioni.
- **Receipt-Service**: gestisce l'emissione, la consultazione e l'annullamento dei documenti commerciali.
- **Kafka**: infrastruttura per la comunicazione asincrona tramite eventi.
- **MySQL**: persistenza relazionale, con database logici distinti per i due servizi.
- **Liquibase**: gestione versionata dello schema dei database.
- **Docker Compose**: avvio coordinato dell'infrastruttura e dei servizi.

I servizi non accedono direttamente alle tabelle dell'altro servizio. Le interazioni applicative avvengono tramite API
REST o messaggistica asincrona.

## Struttura del repository

```text
aruba-interview/
│
├── account-service/
│   ├── src/
│   ├── pom.xml
│   └── README.md
│
├── receipt-service/
│   ├── src/
│   ├── pom.xml
│   └── README.md
│
├── aruba-parent/
│   └── pom.xml
│
├── docker/
│   ├── docker-compose.yml
│   ├── .env.example
│   └── mysql/
│
└── README.md
```

Il modulo `aruba-parent` contiene la configurazione Maven condivisa dai servizi. La cartella `docker` raccoglie invece
gli elementi necessari all'avvio dell'ambiente locale.

## Scelte progettuali

### Separazione delle responsabilità

Ho cercato di mantenere una separazione chiara tra i diversi livelli applicativi, evitando di concentrare la logica di
dominio nei controller o nei repository.

Le operazioni applicative sono orchestrate dai service, mentre componenti dedicati si occupano delle letture, delle
scritture, della persistenza e della conversione dei modelli.

### OpenAPI-first

Per la definizione dei contratti REST ho adottato un approccio OpenAPI-first.

I file OpenAPI costituiscono il riferimento per la generazione delle interfacce e dei modelli utilizzati dai servizi.
Questo approccio consente di mantenere il contratto API esplicito e separato dalla relativa implementazione.

Receipt-Service utilizza inoltre il contratto esposto da Account-Service per le operazioni di verifica delle
abilitazioni.

### Persistenza e gestione degli eventi

Per Account-Service ho adottato il pattern Transactional Outbox.

La modifica del dominio e la registrazione dell'evento vengono salvate nella stessa transazione. Un processo successivo
recupera gli eventi pendenti e li pubblica su Kafka.

Questo evita il problema di una modifica applicativa persistita senza il corrispondente evento, o viceversa.

La pubblicazione su Kafka è da considerarsi at-least-once: un'interruzione tra l'invio del messaggio e l'aggiornamento
dello stato dell'Outbox può comportare una nuova pubblicazione. I consumer devono quindi essere progettati per gestire
eventuali duplicati.

Per Receipt-Service ho mantenuto la stessa attenzione alla coerenza transazionale: la persistenza del documento, delle
righe, delle informazioni di idempotenza e dell'evento Outbox è coordinata all'interno della stessa transazione.

### Concorrenza e idempotenza

Sono aspetti a cui ho dedicato particolare attenzione durante lo sviluppo.

In Account-Service ho utilizzato il locking pessimista sull'organizzazione per coordinare le modifiche concorrenti e
mantenere coerente la versione degli eventi generati. Sono presenti anche vincoli di unicità a livello database.

In Receipt-Service la persistenza dell'emissione è stata organizzata in modo da mantenere atomiche le operazioni
correlate al documento. La gestione dell'idempotenza evita che una ripetizione della stessa richiesta produca una
seconda emissione.

Per maggiori dettagli sulle implementazioni e sulle relative limitazioni si rimanda ai README dei singoli servizi.

### Comunicazione tra i servizi

Per la verifica delle abilitazioni in fase di emissione, Receipt-Service utilizza una chiamata REST verso
Account-Service.

Ho preferito inizialmente una verifica sincrona, in modo da basare la decisione di emissione sullo stato corrente delle
abilitazioni.

Questa scelta introduce una dipendenza dalla disponibilità di Account-Service durante l'emissione: se il servizio non è
raggiungibile, la verifica non può essere completata e l'operazione non dovrebbe proseguire assumendo implicitamente che
l'organizzazione sia abilitata.

Una possibile evoluzione sarebbe l'introduzione di una copia locale delle abilitazioni aggiornata tramite eventi,
valutando attentamente le implicazioni della consistenza eventuale.

## Avvio dell'intero sistema

L'intero ambiente può essere avviato tramite Docker Compose.

### Prerequisiti

- Docker Engine o Docker Desktop.
- Docker Compose v2.

### Configurazione

Dalla root del repository:

```bash
cp docker/.env.example docker/.env
```

Verificare e, se necessario, modificare i valori di configurazione nel file `docker/.env`.

Le credenziali di esempio sono destinate esclusivamente allo sviluppo locale.

### Avvio

```bash
docker compose -f docker/docker-compose.yml --env-file docker/.env up --build -d
```

Docker Compose avvia:

- MySQL 8.4;
- Kafka in modalità KRaft;
- Account-Service;
- Receipt-Service.

### Endpoint locali

| Risorsa                    | URL                                                                |
|----------------------------|--------------------------------------------------------------------|
| Account-Service API        | http://localhost:8080/account-service/api/v1                       |
| Receipt-Service API        | http://localhost:8081/receipt-service/api/v1                       |
| Account-Service Swagger UI | http://localhost:8080/account-service/api/v1/swagger-ui/index.html |
| Receipt-Service Swagger UI | http://localhost:8081/receipt-service/api/v1/swagger-ui/index.html |
| Account-Service Health     | http://localhost:8080/account-service/api/v1/actuator/health       |
| Receipt-Service Health     | http://localhost:8081/receipt-service/api/v1/actuator/health       |

Le porte esposte sull'host sono raggiungibili tramite `localhost`. All'interno della rete Docker vengono utilizzati gli
hostname dei rispettivi container, tra cui `mysql`, `kafka:29092` e `account-service:8080`.

### Arresto

```bash
docker compose -f docker/docker-compose.yml --env-file docker/.env down
```

I dati persistono nei volumi Docker. Per eliminare anche i dati persistiti:

```bash
docker compose -f docker/docker-compose.yml --env-file docker/.env down -v
```

**Attenzione:** il comando `down -v` elimina i volumi e quindi i dati locali di MySQL e Kafka.

## Documentazione e test

Ogni servizio dispone di un README dedicato che descrive la propria architettura, le scelte implementative e le modalità
di esecuzione dei test.

Per la documentazione delle API è disponibile Swagger UI, oltre ai rispettivi contratti OpenAPI presenti nei servizi.

La strategia di test comprende test unitari e test di integrazione, con l'obiettivo di verificare sia i singoli
componenti sia i principali flussi applicativi.

Le tecnologie utilizzate includono JUnit 5, Mockito, Spring MVC Test, H2 ed Embedded Kafka.

Per i comandi e i dettagli della suite si rimanda ai README di [Account-Service](account-service/README.md)
e [Receipt-Service](receipt-service/README.md).

## Funzionalità non implementate e sviluppi futuri

Considerando il tempo a disposizione, ho preferito concentrarmi sui primi due ambiti della consegna, dando priorità alla
modellazione del dominio, alla persistenza, alla concorrenza e alla coerenza tra dati ed eventi.

Sono rimasti fuori il punto 3, relativo alla trasmissione dei documenti, e il punto 4, relativo al CRM.

### Punto 3 – Chiusura giornaliera e trasmissione

Non ho implementato il flusso di chiusura giornaliera e trasmissione verso il servizio esterno simulato.

Avevo però individuato una possibile soluzione architetturale, che avrebbe mantenuto separata la richiesta di chiusura
dalla trasmissione vera e propria.

La proposta sarebbe stata la seguente:

1. Introdurre un endpoint dedicato alla richiesta di chiusura giornaliera per punto cassa.
2. Creare e salvare la chiusura, includendo uno snapshot immutabile dei documenti della giornata.
3. Restituire immediatamente `202 Accepted`, dopo aver registrato correttamente la richiesta e la chiusura.
4. Delegare la trasmissione a un worker asincrono, che recupera le chiusure da elaborare.
5. Esporre un endpoint di consultazione per recuperare lo stato e l'esito della trasmissione.

Una possibile API sarebbe stata:

```http
POST /receipt-service/api/v1/cash-registers/{cashRegisterId}/closures
GET  /receipt-service/api/v1/closures/{closureId}
```

La chiusura sarebbe stata identificata univocamente dalla combinazione di organizzazione, punto cassa e data di
riferimento, impedendo la creazione di chiusure duplicate.

Per la gestione degli stati avrei previsto:

- `TO_TRANSMIT`
- `IN_PROGRESS`
- `TRANSMITTED`
- `FAILED`

Per la simulazione del servizio esterno avrei utilizzato **WireMock**, configurando risposte positive, errori
temporanei, timeout e risposte ritardate.

Per la resilienza delle chiamate avrei utilizzato **Resilience4j**, con Retry e Circuit Breaker.

La gestione dei tentativi sarebbe stata persistente: numero di tentativi, ultimo errore, data dell'ultimo tentativo e
prossima esecuzione sarebbero stati salvati nel database. Un worker periodico avrebbe recuperato le chiusure da
elaborare o da ritentare.

Un aspetto particolarmente importante sarebbe stato il coordinamento tra più istanze del worker. Avrei utilizzato un
meccanismo di acquisizione atomica della chiusura, supportato da vincoli di unicità e locking a database, per impedire
elaborazioni concorrenti della stessa chiusura.

Infine, avrei previsto una chiave di idempotenza per la trasmissione, da utilizzare anche lato servizio esterno, ove
supportata. Questo è importante perché un timeout non garantisce che il destinatario non abbia ricevuto la richiesta.

Questa soluzione è una proposta progettuale e non una funzionalità presente nel codice consegnato.

### Punto 4 – CRM

Il punto CRM era facoltativo e prevedeva un servizio autonomo, con database MongoDB, incaricato di consumare gli eventi
relativi ai documenti emessi e annullati.

Il servizio avrebbe mantenuto uno storico degli acquisti per cliente, con informazioni aggregate come numero di
acquisti, totale speso e data dell'ultimo acquisto.

Avrei dedicato particolare attenzione a:

- gestione dei messaggi duplicati;
- gestione degli eventi fuori ordine;
- coerenza degli aggregati in presenza di annullamenti;
- verifica dell'abilitazione dell'organizzazione al prodotto CRM.

Non essendo stato implementato, non è presente un servizio CRM né una persistenza MongoDB nel progetto.

### Ulteriori possibili miglioramenti

Oltre ai due punti non sviluppati, considererei ulteriori evoluzioni:

- introdurre un meccanismo completo di `Idempotency-Key` per le API che lo richiedono;
- approfondire la gestione delle autorizzazioni e dell'autenticazione;
- introdurre metriche applicative e dashboard per il monitoraggio;
- estendere i test di integrazione utilizzando Testcontainers;
- valutare una strategia di resilienza e disponibilità per le comunicazioni sincrone tra servizi;
- introdurre una pipeline CI/CD con controlli automatici, test e analisi statica del codice.

## Utilizzo dell'intelligenza artificiale

Durante lo sviluppo ho utilizzato strumenti di intelligenza artificiale come supporto alle attività di analisi,
progettazione, implementazione, testing e documentazione.

Gli strumenti utilizzati sono stati:

- **ChatGPT**, nella modalità di conversazione.
- **OpenAI Codex**, versione gratuita.
- **GitHub Copilot**, versione gratuita.

L'utilizzo è avvenuto in modo differenziato a seconda dell'attività.

### Analisi e progettazione

Ho utilizzato ChatGPT come supporto alla discussione dei requisiti e delle possibili soluzioni.

In particolare, il confronto ha riguardato:

- analisi funzionale dei requisiti;
- valutazione delle proposte personali relative alla modellazione delle tabelle;
- definizione e valutazione delle API;
- confronto sulle scelte architetturali e sulle possibili criticità.

Questa modalità è stata utilizzata soprattutto per l'intero ambito Account e per le funzionalità di emissione e recupero
dei documenti in Receipt-Service.

### Implementazione

Per alcune attività di implementazione ho utilizzato gli agenti Codex e GitHub Copilot.

In particolare, per il flusso di annullamento dei documenti ho utilizzato un approccio basato sulla pianificazione e
successiva implementazione assistita dagli agenti.

Le proposte generate sono state sottoposte a valutazione e approvazione personale. Quando alcuni aspetti non risultavano
coerenti con le scelte progettuali o con le responsabilità dei componenti, ho effettuato ulteriori modifiche e
refactoring.

### Testing

Gli strumenti di IA sono stati utilizzati anche per supportare la realizzazione dei test unitari e di integrazione, con
modalità analoghe a quelle adottate per l'implementazione.

I test generati o suggeriti sono stati verificati e valutati in relazione al comportamento atteso e alle funzionalità
effettivamente implementate.

### OpenAPI e Liquibase

Ho utilizzato il supporto dell'IA anche per la generazione dei contratti OpenAPI e dei file Liquibase.

La generazione è avvenuta sulla base di requisiti, indicazioni e decisioni progettuali definite personalmente, con
successiva verifica della coerenza con il modello applicativo.

### Documentazione e revisione

ChatGPT è stato utilizzato per supportare la stesura dei README, attraverso un confronto sulle informazioni da
documentare e la generazione di una prima versione dei contenuti.

Ho inoltre utilizzato gli strumenti di IA per la ricerca di bug, incongruenze e possibili problemi nel progetto, in
un'attività assimilabile a una code review assistita.

### Responsabilità e verifica

L'intelligenza artificiale è stata utilizzata come strumento di supporto, non come sostituto della comprensione del
progetto o delle decisioni tecniche.

La definizione dei requisiti, la valutazione delle soluzioni proposte, l'approvazione delle modifiche e la revisione del
codice sono rimaste sotto la mia responsabilità.

Il codice e la documentazione generati o suggeriti sono stati verificati e, quando necessario, modificati o
rifattorizzati.

Ritengo importante poter motivare le scelte effettuate e comprendere il comportamento di ogni componente presentato,
indipendentemente dallo strumento utilizzato durante il suo sviluppo.

## Considerazioni finali

Il tempo disponibile non mi ha permesso di completare tutti gli ambiti previsti dalla consegna. Ho quindi preferito
concentrare il lavoro sulle funzionalità principali, cercando di dare particolare attenzione alla qualità della
modellazione, alla separazione delle responsabilità e alla gestione della persistenza e degli eventi.

Un aspetto organizzativo che, con il senno di poi, avrei valutato diversamente riguarda la struttura del repository.

Ho scelto di mantenere entrambi i microservizi all'interno di un unico repository GitHub. Questa scelta ha semplificato
la gestione del modulo Maven condiviso e dell'ambiente Docker Compose, ma non consente di trattare i servizi come
repository completamente indipendenti.

Nella mia esperienza lavorativa utilizzo prevalentemente GitLab e sono maggiormente abituato a una gestione dei progetti
che consenta di mantenere repository separati. In una fase iniziale avrei quindi valutato con maggiore attenzione
un'organizzazione multi-repository.

La scelta effettuata non è stata necessariamente sbagliata: per un progetto di queste dimensioni il monorepo offre anche
vantaggi concreti, soprattutto per la gestione coordinata delle modifiche e dell'ambiente locale. È una valutazione che
avrei semplicemente voluto affrontare prima di iniziare lo sviluppo.

Nel complesso, considero il progetto un'occasione per approfondire aspetti che ritengo centrali nello sviluppo di
sistemi distribuiti: transazioni, concorrenza, idempotenza, comunicazione asincrona e responsabilità dei singoli
servizi.

Le funzionalità non implementate rappresentano anche una base concreta per le successive evoluzioni del sistema.

## Prova tecnica originale

Il documento originale della prova tecnica è disponibile qui:

[Prova tecnica – Java Developer Senior](docs/Prova_tecnica_Java_Developer_Senior.pdf)