# Receipt Service

Microservizio REST sviluppato con **Java 21** e **Spring Boot 3.5**, dedicato all'emissione, alla consultazione e
all'annullamento dei documenti commerciali (ricevute) per le organizzazioni clienti.

Il servizio gestisce il calcolo degli importi, la numerazione progressiva per registratore di cassa, la persistenza dei
documenti e la protezione delle operazioni tramite idempotenza.

Per verificare che un'organizzazione sia autorizzata a emettere ricevute, Receipt-Service comunica con Account-Service
attraverso un client REST generato dal contratto OpenAPI.

Il servizio utilizza MySQL per la persistenza e Liquibase per la gestione dello schema.

## Indice

- [Funzionalità](#funzionalità)
- [Stack tecnologico](#stack-tecnologico)
- [Architettura](#architettura)
- [Modello di dominio](#modello-di-dominio)
- [Scelte progettuali](#scelte-progettuali)
- [Integrazione con Account-Service](#integrazione-con-account-service)
- [API REST](#api-rest)
- [Persistenza e migrazioni](#persistenza-e-migrazioni)
- [Transactional Outbox](#transactional-outbox)
- [Avvio locale](#avvio-locale)
- [Configurazione](#configurazione)
- [Test](#test)
- [Semplificazioni e sviluppi futuri](#semplificazioni-e-sviluppi-futuri)
- [Coinvolgimento IA](#coinvolgimento-ia)

## Funzionalità

Il servizio mette a disposizione le seguenti funzionalità:

- Emissione di ricevute per organizzazioni abilitate al prodotto SCONTRINA.
- Consultazione di una ricevuta tramite UUID.
- Annullamento di una ricevuta attraverso la creazione di un documento di storno.
- Numerazione progressiva e indipendente per organizzazione e registratore di cassa.
- Calcolo degli imponibili, dell'IVA e dei totali direttamente lato server.
- Gestione dell'idempotenza delle operazioni di emissione e annullamento.
- Protezione dalle richieste concorrenti e dalla creazione di documenti duplicati.
- Registrazione degli eventi di dominio tramite Transactional Outbox.
- Gestione centralizzata degli errori secondo RFC 9457 (Problem Details).

## Stack tecnologico

| Area               | Tecnologia                                               |
|--------------------|----------------------------------------------------------|
| Linguaggio         | Java 21                                                  |
| Framework          | Spring Boot 3.5                                          |
| Build              | Maven                                                    |
| Persistenza        | Spring Data JPA / Hibernate                              |
| Database           | MySQL 8.4                                                |
| Migrazioni         | Liquibase                                                |
| Messaging          | Apache Kafka                                             |
| Contratto API      | OpenAPI 3.1                                              |
| Generazione API    | OpenAPI Generator                                        |
| Client REST        | RestTemplate                                             |
| Documentazione API | Springdoc / Swagger UI                                   |
| Mapping            | MapStruct                                                |
| Logging HTTP       | Logbook                                                  |
| Tracing            | Micrometer Tracing                                       |
| Test               | JUnit 5, Mockito, Spring MVC Test, H2, Spring Kafka Test |
| Containerizzazione | Docker / Docker Compose                                  |

## Architettura

Il servizio adotta un'architettura a livelli, separando la gestione delle richieste HTTP, l'orchestrazione dei casi
d'uso e la persistenza.

```text
                    HTTP / OpenAPI
                          |
                    ReceiptController
                          |
                    ReceiptService
                          |
             +------------+------------+
             |                         |
        AccountServiceClient       Readers
             |                         |
        Account-Service          ReceiptPersistenceService
                                       |
                                  Transaction
                                       |
                         +-------------+-------------+
                         |             |             |
                    ReceiptWriter  LineWriter  IdempotencyWriter
                         |             |             |
                         +-------------+-------------+
                                       |
                                OutboxWriter
                                       |
                                     MySQL
```

Le responsabilità principali sono:

- **Controller**: espongono gli endpoint REST e convertono le richieste HTTP nei DTO applicativi.
- **ReceiptService**: orchestra i casi d'uso di emissione, consultazione e annullamento.
- **AccountServiceClient**: verifica l'eleggibilità dell'organizzazione attraverso Account-Service.
- **Readers**: recuperano le informazioni necessarie per le operazioni applicative.
- **ReceiptPersistenceService**: coordina la persistenza all'interno di una singola transazione.
- **Writers**: gestiscono le singole responsabilità di scrittura sulle entità.
- **Mapper**: MapStruct gestisce la conversione tra modelli OpenAPI, DTO ed entità.
- **Repository**: gestiscono l'accesso al database tramite Spring Data JPA.
- **Liquibase**: gestisce lo schema del database.

### OpenAPI-first

Il contratto REST del servizio è definito in:

`src/main/resources/static/openapi.yml`

Durante la build Maven, OpenAPI Generator produce le interfacce API e i modelli utilizzati dai controller.

Receipt-Service utilizza inoltre il contratto OpenAPI di Account-Service, mantenuto in:

`src/main/resources/openapi/account-service-api.yml`

Da questo contratto viene generato un client Java basato su RestTemplate, utilizzato per invocare le API di
Account-Service.

Questo approccio permette di mantenere il contratto di comunicazione tra i microservizi esplicito e tipizzato, riducendo
la duplicazione manuale dei modelli e delle definizioni degli endpoint.

## Modello di dominio

Il dominio è composto principalmente dalle seguenti entità:

- **Receipt**: rappresenta una ricevuta emessa oppure un documento di annullamento.
- **ReceiptLine**: rappresenta una singola riga del documento, con quantità, prezzo unitario, aliquota IVA e importi
  calcolati.
- **ReceiptNumberCounter**: mantiene l'ultimo numero assegnato per ogni coppia organizzazione/registratore.
- **IdempotencyRecord**: registra le chiavi di idempotenza utilizzate per le operazioni.
- **OutboxEvent**: contiene gli eventi di dominio generati dalle operazioni di emissione e annullamento.

### Tipologia dei documenti

Sono previste due tipologie:

- `SALE`: ricevuta di vendita.
- `CANCELLATION`: documento di annullamento di una ricevuta precedente.

Una ricevuta emessa è immutabile.

L'annullamento non modifica né elimina il documento originale: crea una nuova ricevuta collegata alla precedente
attraverso `originalReceiptId`.

Le righe del documento di annullamento riportano quantità e importi negativi, mantenendo invariati il prezzo unitario e
l'aliquota IVA.

Per ogni ricevuta originale può esistere un solo documento di annullamento.

### Numerazione progressiva

La numerazione è indipendente per ciascuna combinazione di:

- Organizzazione.
- Registratore di cassa (`cashRegisterId`).

Il numero viene generato dal servizio e non viene richiesto al client.

Anche i documenti di annullamento ricevono un nuovo numero progressivo, appartenente alla stessa sequenza
dell'organizzazione e del registratore di cassa.

## Scelte progettuali

### Calcolo degli importi

Gli importi finanziari vengono calcolati esclusivamente lato server utilizzando `BigDecimal`, evitando le imprecisioni
tipiche dell'aritmetica floating point.

Per ogni riga vengono calcolati:

- Imponibile.
- Importo IVA.
- Totale della riga.

La quantità viene moltiplicata per il prezzo unitario e l'imponibile viene arrotondato a due decimali.

L'importo IVA viene calcolato sull'imponibile già arrotondato, utilizzando l'aliquota prevista.

La modalità di arrotondamento utilizzata è `HALF_UP`.

I totali del documento vengono ottenuti sommando gli importi già arrotondati delle singole righe.

Le aliquote IVA ammesse sono:

- 4%.
- 10%.
- 22%.

Le validazioni impediscono l'inserimento di quantità, prezzi e importi incompatibili con i limiti numerici definiti dal
modello.

### Numerazione e concorrenza

La numerazione progressiva deve essere garantita anche in presenza di richieste concorrenti.

Per questo motivo il servizio utilizza una tabella dedicata (`receipt_number_counter`), con un vincolo di unicità sulla
combinazione organizzazione/registratore.

Durante la generazione del numero:

1. Viene inizializzato il contatore, se non esistente.
2. Viene recuperato il contatore tramite lock pessimista (`PESSIMISTIC_WRITE`).
3. Il numero viene incrementato.
4. L'aggiornamento del contatore e il salvataggio della ricevuta avvengono nella stessa transazione.

Il lock è circoscritto al contatore della specifica organizzazione e del registratore interessato, evitando di
serializzare inutilmente operazioni appartenenti a registratori differenti.

Sono inoltre presenti vincoli di unicità a livello database per impedire la duplicazione dei numeri e la creazione di
più annullamenti per la stessa ricevuta.

### Idempotenza

Le operazioni di emissione e annullamento richiedono l'header HTTP:

`Idempotency-Key`

La chiave viene associata a:

- Organizzazione.
- Tipologia di operazione.
- Contenuto della richiesta.

Il contenuto viene rappresentato tramite un hash SHA-256.

Il comportamento previsto è il seguente:

- Una richiesta ripetuta con la stessa chiave e lo stesso contenuto restituisce il documento già creato.
- Una richiesta con la stessa chiave ma contenuto differente restituisce HTTP `409 Conflict`.
- Una richiesta concorrente con la stessa chiave non deve generare documenti duplicati.

La chiave è distinta per tipologia di operazione: emissione e annullamento sono considerate operazioni indipendenti.

La gestione delle condizioni di concorrenza viene supportata anche dai vincoli di unicità del database. Se due richieste
concorrenti tentano di registrare la stessa chiave, il servizio recupera il risultato dell'operazione che è riuscita a
completare la persistenza.

### Transazioni di persistenza

Ho scelto di mantenere separata l'orchestrazione applicativa dalla gestione della transazione.

`ReceiptServiceImpl` coordina il caso d'uso, mentre `ReceiptPersistenceServiceImpl` si occupa della persistenza atomica.

Durante l'emissione vengono salvati nella stessa transazione:

1. Aggiornamento del contatore.
2. Ricevuta.
3. Righe della ricevuta.
4. Record di idempotenza.
5. Evento Outbox.

Il flusso di annullamento segue lo stesso principio.

In questo modo, un errore durante una qualsiasi fase della persistenza provoca il rollback dell'intera operazione,
evitando documenti parzialmente salvati o numerazioni incoerenti.

## Integrazione con Account-Service

Prima di emettere una ricevuta, Receipt-Service verifica che l'organizzazione:

- Esista.
- Sia nello stato `ACTIVE`.
- Sia abilitata al prodotto `SCONTRINA`.
- Abbia un'abilitazione valida alla data corrente.

La verifica viene effettuata tramite l'endpoint di eleggibilità di Account-Service.

Il client REST viene generato automaticamente dal relativo contratto OpenAPI e configurato attraverso un unico bean
`ApiClient`, condiviso con l'API generata.

La configurazione del servizio utilizza la proprietà:

`configuration.services.account.base-url`

In Docker Compose il valore è:

`http://account-service:8080`

Il client completa l'indirizzo aggiungendo il prefisso:

`/account-service/api/v1`

Se Account-Service non è raggiungibile o non è possibile verificare l'eleggibilità, l'emissione viene interrotta e viene
restituito HTTP `503 Service Unavailable`.

Se l'organizzazione non è eleggibile, viene restituito HTTP `403 Forbidden`.

La verifica di eleggibilità viene effettuata prima della creazione della ricevuta. Le richieste già completate e
recuperate tramite idempotenza restituiscono invece il documento precedentemente creato.

## API REST

Il servizio espone le API sotto il seguente prefisso:

`/receipt-service/api/v1`

### Emissione ricevuta

| Metodo | Endpoint    | Descrizione               |
|--------|-------------|---------------------------|
| POST   | `/receipts` | Emette una nuova ricevuta |

L'endpoint richiede l'header `Idempotency-Key`.

Il client deve fornire:

- UUID dell'organizzazione.
- Identificativo del registratore di cassa.
- Metodo di pagamento.
- Eventuale nominativo del cliente.
- Una o più righe del documento.

Il numero progressivo, gli importi e la data di emissione vengono generati dal servizio.

La risposta è HTTP `201 Created` e contiene il documento creato, oltre all'header `Location`.

### Consultazione ricevuta

| Metodo | Endpoint         | Descrizione                        |
|--------|------------------|------------------------------------|
| GET    | `/receipts/{id}` | Recupera una ricevuta tramite UUID |

La risposta contiene tutti i dati del documento, comprese le righe e gli importi calcolati.

Per i documenti di annullamento viene restituito anche il riferimento alla ricevuta originale.

### Annullamento ricevuta

| Metodo | Endpoint                      | Descrizione                       |
|--------|-------------------------------|-----------------------------------|
| POST   | `/receipts/{id}/cancellation` | Crea il documento di annullamento |

L'endpoint richiede l'header `Idempotency-Key`.

Il documento originale non viene modificato.

Se l'annullamento viene creato per la prima volta, viene restituito HTTP `201 Created`.

Se la ricevuta risulta già annullata, il servizio restituisce il documento di annullamento esistente, senza crearne un
altro. In questo caso viene restituito HTTP `200 OK`.

Il contratto OpenAPI documenta parametri, schemi, esempi e risposte previste per ciascun endpoint.

### Documentazione interattiva

Il contratto OpenAPI è disponibile in:

`src/main/resources/static/openapi.yml`

Swagger UI permette di consultare gli endpoint e provare direttamente le API.

## Persistenza e migrazioni

Liquibase gestisce la creazione dello schema del database.

Hibernate utilizza:

`ddl-auto: validate`

Lo schema viene quindi creato e aggiornato esclusivamente tramite Liquibase, mentre Hibernate ne verifica la
compatibilità all'avvio.

Le principali tabelle sono:

| Tabella                  | Responsabilità                            |
|--------------------------|-------------------------------------------|
| `receipt`                | Documenti emessi e di annullamento        |
| `receipt_line`           | Righe dei documenti                       |
| `receipt_number_counter` | Contatori progressivi                     |
| `idempotency_record`     | Registrazione delle chiavi di idempotenza |
| `outbox_event`           | Eventi di dominio da pubblicare           |

Gli identificativi UUID vengono persistiti utilizzando colonne MySQL `CHAR(36)`.

Gli importi e le quantità utilizzano colonne `DECIMAL`, così da mantenere precisione e coerenza nei calcoli.

La tabella `outbox_event` utilizza inoltre una colonna JSON per conservare il payload degli eventi.

## Transactional Outbox

Ho adottato il pattern Transactional Outbox per preparare la pubblicazione degli eventi di dominio in modo consistente
con la persistenza delle ricevute.

Durante l'emissione o l'annullamento, il relativo evento viene creato e salvato nella tabella `outbox_event` all'interno
della stessa transazione che persiste il documento.

Sono previsti i seguenti tipi di evento:

- Emissione di una ricevuta.
- Annullamento di una ricevuta.

Ogni evento contiene informazioni relative all'aggregato, alla versione, al tipo di evento, al payload e alla data di
generazione.

La struttura supporta inoltre le informazioni necessarie alla gestione dei tentativi di pubblicazione:

- `publishedAt`
- `attempts`
- `nextAttemptAt`
- `lastError`

La persistenza dell'Outbox è integrata nel flusso transazionale. La pubblicazione asincrona verso Kafka tramite
scheduler e producer costituisce il successivo componente evolutivo del flusso.

## Avvio locale

### Prerequisiti

- Docker Desktop o Docker Engine.
- Docker Compose v2.
- JDK 21 e Maven, se si desidera eseguire il servizio direttamente dall'host.

### Avvio tramite Docker Compose

La modalità consigliata per provare il progetto consiste nell'avviare l'intero ambiente tramite Docker Compose.

Dalla root del repository:

```bash
cp docker/.env.example docker/.env
```

Modificare eventualmente `docker/.env` con le credenziali di sviluppo desiderate.

Avviare l'ambiente:

```bash
docker compose -f docker/docker-compose.yml --env-file docker/.env up --build -d
```

Docker Compose avvia:

- MySQL 8.4.
- Apache Kafka.
- Account-Service.
- Receipt-Service.

Receipt-Service utilizza il database `aruba_receipt`, creato automaticamente da MySQL tramite la variabile
`MYSQL_DATABASE`.

Liquibase applica automaticamente le migrazioni all'avvio.

### Endpoint locali

| Risorsa    | URL                                                                  |
|------------|----------------------------------------------------------------------|
| API base   | `http://localhost:8081/receipt-service/api/v1`                       |
| Swagger UI | `http://localhost:8081/receipt-service/api/v1/swagger-ui/index.html` |
| Health     | `http://localhost:8081/receipt-service/api/v1/actuator/health`       |

### Arresto

```bash
docker compose -f docker/docker-compose.yml --env-file docker/.env down
```

I dati di MySQL e Kafka vengono conservati nei volumi Docker.

Per eliminare anche i volumi e ripartire da un ambiente pulito:

```bash
docker compose -f docker/docker-compose.yml --env-file docker/.env down -v
```

**Attenzione:** questo comando elimina i dati persistiti nei volumi.

## Configurazione

Il servizio utilizza variabili d'ambiente per la configurazione delle dipendenze esterne.

| Variabile                 | Descrizione                 |
|---------------------------|-----------------------------|
| `DB_URL`                  | JDBC URL del database       |
| `DB_USERNAME`             | Utente MySQL                |
| `DB_PASSWORD`             | Password MySQL              |
| `DB_DRIVER`               | Driver JDBC                 |
| `DB_DIALECT`              | Dialect Hibernate           |
| `SERVER_PORT`             | Porta HTTP del servizio     |
| `KAFKA_BOOTSTRAP_SERVERS` | Indirizzo del broker Kafka  |
| `ACCOUNT_SERVICE_URL`     | URL base di Account-Service |

Configurazione utilizzata nell'ambiente Docker Compose:

```yaml
DB_URL: jdbc:mysql://mysql:3306/aruba_receipt
DB_USERNAME: receipt
DB_DRIVER: com.mysql.cj.jdbc.Driver
DB_DIALECT: org.hibernate.dialect.MySQLDialect
SERVER_PORT: 8081
KAFKA_BOOTSTRAP_SERVERS: kafka:29092
ACCOUNT_SERVICE_URL: http://account-service:8080
```

Le credenziali MySQL vengono lette dal file `docker/.env`.

Per l'avvio diretto dall'host, il valore predefinito di Account-Service è:

`http://localhost:8080`

## Test

Il progetto eredita dal parent Maven le dipendenze e le configurazioni necessarie per i test.

Sono disponibili:

- JUnit 5.
- Mockito.
- Spring Boot Test.
- Spring MVC Test.
- H2 in-memory.
- Spring Kafka Test.

La configurazione H2 utilizza la modalità compatibile con MySQL:

`MODE=MySQL`

Liquibase applica le migrazioni anche nell'ambiente di test, consentendo di verificare la compatibilità tra modello JPA
e schema.

Per eseguire i test da una nuova installazione, dalla root del repository:

```bash
mvn -f aruba-parent/pom.xml install -N
mvn -f receipt-service/pom.xml test
```

Per eseguire la build completa:

```bash
mvn -f aruba-parent/pom.xml install -N
mvn -f receipt-service/pom.xml clean verify
```

La generazione delle interfacce API e del client Account-Service avviene durante la build Maven tramite OpenAPI
Generator.

## Semplificazioni e sviluppi futuri

Considerando il tempo a disposizione e l'obiettivo della prova, ho preferito concentrarmi sulla correttezza dei flussi
di emissione, annullamento, calcolo e persistenza.

Alcuni aspetti possono essere ulteriormente sviluppati:

- Completamento del publisher asincrono Kafka per gli eventi presenti nell'Outbox.
- Definizione e implementazione dei consumer degli eventi, con opportuna gestione dei duplicati.
- Implementazione di metriche e monitoraggio dedicati alla gestione dell'Outbox.
- Test di integrazione con Testcontainers per verificare il comportamento con MySQL e Kafka reali.
- Implementazione di autenticazione e autorizzazione.
- Estensione delle funzionalità di ricerca e consultazione dei documenti.
- Approfondimento delle regole fiscali e dei requisiti normativi necessari per un sistema di produzione.

Il servizio rappresenta una base applicativa per la gestione delle ricevute, ma non pretende di implementare l'intero
processo di certificazione fiscale e trasmissione dei corrispettivi telematici.

## Coinvolgimento IA

Ho utilizzato strumenti di IA come supporto durante lo sviluppo, principalmente per:

- Analizzare i requisiti e confrontare possibili soluzioni architetturali.
- Approfondire aspetti implementativi relativi a transazioni, concorrenza e idempotenza.
- Supportare la progettazione dei flussi di emissione e annullamento.
- Preparare il contratto OpenAPI e il client REST verso Account-Service.
- Supportare la scrittura e la revisione dei test.
- Analizzare le configurazioni Docker, MySQL e Kafka.
- Migliorare la documentazione tecnica.
- Per mancanza di tempo, implementazione del servizio di annullamento, però sempre guidato, valutato e approvato.

Le soluzioni proposte sono state valutate e integrate nel progetto dopo averne verificato la coerenza con le scelte
architetturali e implementative effettuate.