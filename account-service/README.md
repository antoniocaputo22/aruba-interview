# Account Service

Microservizio REST sviluppato con **Java 21** e **Spring Boot 3.5**, dedicato alla gestione delle organizzazioni, del
catalogo prodotti e delle relative abilitazioni.

Il servizio espone API REST documentate tramite OpenAPI 3.1 e utilizza MySQL per la persistenza, Liquibase per la
gestione dello schema e Apache Kafka per la pubblicazione degli eventi di dominio attraverso il pattern Transactional
Outbox.

## Indice

- [Funzionalità](#funzionalità)
- [Stack tecnologico](#stack-tecnologico)
- [Architettura](#architettura)
- [Modello di dominio](#modello-di-dominio)
- [Scelte progettuali](#scelte-progettuali)
- [API REST](#api-rest)
- [Persistenza e migrazioni](#persistenza-e-migrazioni)
- [Eventi e Transactional Outbox](#eventi-e-transactional-outbox)
- [Avvio locale](#avvio-locale)
- [Configurazione](#configurazione)
- [Test](#test)
- [Semplificazioni e sviluppi futuri](#semplificazioni-e-sviluppi-futuri)
- [Coinvolgimento IA](#coinvolgimento-ia)

## Funzionalità

Il servizio mette a disposizione le seguenti funzionalità:

- Creazione, consultazione e gestione dello stato delle organizzazioni.
- Gestione del catalogo prodotti.
- Abilitazione e disabilitazione dei prodotti per singola organizzazione.
- Gestione del periodo di validità delle abilitazioni.
- Verifica dell'eleggibilità di un'organizzazione all'utilizzo di un prodotto.
- Paginazione e filtri sulle risorse.
- Pubblicazione asincrona degli eventi di dominio tramite Kafka.
- Gestione centralizzata degli errori secondo RFC 9457 (Problem Details).

## Stack tecnologico

| Area               | Tecnologia                                            |
|--------------------|-------------------------------------------------------|
| Linguaggio         | Java 21                                               |
| Framework          | Spring Boot 3.5                                       |
| Build              | Maven                                                 |
| Persistenza        | Spring Data JPA / Hibernate                           |
| Database           | MySQL 8.4                                             |
| Migrazioni         | Liquibase                                             |
| Messaging          | Apache Kafka                                          |
| Contratto API      | OpenAPI 3.1                                           |
| Generazione API    | OpenAPI Generator                                     |
| Documentazione API | Springdoc / Swagger UI                                |
| Mapping            | MapStruct                                             |
| Logging HTTP       | Logbook                                               |
| Tracing            | Micrometer Tracing                                    |
| Test               | JUnit 5, Mockito, Spring MVC Test, H2, Embedded Kafka |
| Containerizzazione | Docker / Docker Compose                               |

## Architettura

Il servizio segue un'architettura a livelli, mantenendo separate le responsabilità di presentazione, logica applicativa,
accesso ai dati e pubblicazione degli eventi.

```text
                    HTTP / OpenAPI
                          |
                      Controller
                          |
                       Service
                          |
                 Reader / Writer
                          |
                    Repository
                          |
                       MySQL
                          |
                 Transactional Outbox
                          |
                      Scheduler
                          |
                       Producer
                          |
                        Kafka
```

In particolare:

- **Controller**: espongono gli endpoint REST e delegano le operazioni ai service.
- **Service**: coordinano i casi d'uso e contengono la logica applicativa.
- **Reader / Writer**: separano le operazioni di lettura da quelle di scrittura.
- **Mapper**: MapStruct gestisce la conversione tra entità, DTO e modelli generati.
- **Repository**: gestiscono l'accesso ai dati tramite Spring Data JPA.
- **Liquibase**: gestisce lo schema del database e i dati iniziali.
- **Outbox Scheduler / Producer**: recuperano gli eventi persistiti e li pubblicano su Kafka.

### OpenAPI-first

Il contratto REST è definito in:

`src/main/resources/static/openapi.yml`

Ho scelto un approccio OpenAPI-first: durante la build Maven, OpenAPI Generator produce le interfacce API e i modelli
utilizzati dai controller.

I controller implementano le interfacce generate, evitando di duplicare manualmente i mapping HTTP e mantenendo il
contratto API come riferimento principale.

## Modello di dominio

Il dominio è composto principalmente da tre entità:

- **Organization**: rappresenta un'organizzazione cliente, identificata da un UUID e da un identificativo business
  univoco.
- **Product**: rappresenta un prodotto disponibile nel catalogo.
- **OrganizationProduct**: rappresenta l'associazione tra un'organizzazione e un prodotto, con relativo stato e periodo
  di validità.

### Stato delle organizzazioni

Un'organizzazione può assumere i seguenti stati:

- `ACTIVE`: organizzazione attiva.
- `SUSPENDED`: organizzazione sospesa.

La sospensione di un'organizzazione non modifica automaticamente lo stato delle sue abilitazioni. Un'organizzazione
sospesa non può comunque utilizzare i prodotti.

### Stato delle abilitazioni

Un'associazione organizzazione-prodotto può assumere i seguenti stati:

- `ENABLED`: abilitazione attiva.
- `DISABLED`: abilitazione disabilitata.

Ogni associazione contiene:

- `startDate`: data iniziale di validità, inclusiva.
- `endDate`: data finale di validità, inclusiva e opzionale.

Un valore `endDate` nullo indica un'abilitazione senza scadenza.

La presenza di un'associazione `ENABLED` non è sufficiente per considerare un prodotto utilizzabile. L'eleggibilità
dipende contemporaneamente da:

1. Stato `ACTIVE` dell'organizzazione.
2. Stato `ENABLED` dell'associazione.
3. Data corrente compresa nel periodo di validità.

È mantenuta una sola associazione per coppia organizzazione/prodotto. Le successive abilitazioni e disabilitazioni
aggiornano l'associazione esistente, evitando la creazione di record duplicati.

## Scelte progettuali

### Transazioni e consistenza dei dati

Le operazioni di modifica del dominio e la registrazione dei relativi eventi sono coordinate all'interno della stessa
transazione.

La pubblicazione su Kafka non avviene direttamente durante la transazione applicativa. In questo modo la disponibilità
del broker non condiziona il completamento delle operazioni sul database.

### Transactional Outbox

Ho scelto il pattern Transactional Outbox per garantire la consistenza tra le modifiche persistite e gli eventi da
pubblicare.

Nella stessa transazione vengono salvati:

- La modifica dell'entità di dominio.
- Il relativo evento nella tabella `outbox_event`.

Uno scheduler recupera successivamente gli eventi non ancora pubblicati e li invia a Kafka.

Questo approccio permette di conservare gli eventi anche in caso di indisponibilità temporanea del broker.

La pubblicazione prevede:

- Batch configurabile, con dimensione predefinita di 50 eventi.
- Timeout di 5 secondi per l'invio.
- Un massimo di 5 tentativi.
- Retry con backoff esponenziale, da 5 a 300 secondi.

Un evento viene contrassegnato come pubblicato soltanto dopo aver ricevuto conferma da Kafka.

La pubblicazione e l'aggiornamento dello stato dell'Outbox non possono essere atomici: in caso di interruzione tra
l'invio del messaggio e l'aggiornamento del database, lo stesso evento potrebbe essere pubblicato nuovamente.

La consegna deve quindi essere considerata **at-least-once**. Gli eventuali consumer dovranno gestire correttamente la
ricezione di eventi duplicati.

### Gestione della concorrenza

Per gestire le modifiche concorrenti sullo stesso aggregato, gli eventi utilizzano il campo `aggregateVersion`.

La versione viene calcolata recuperando l'ultima versione presente nell'Outbox e incrementandola di uno.

Per evitare che due richieste concorrenti sulla stessa organizzazione calcolino la medesima versione, viene utilizzato
un lock pessimista (`PESSIMISTIC_WRITE`) sulla relativa riga dell'organizzazione.

Il lock viene mantenuto per tutta la transazione. Organizzazioni differenti possono invece essere aggiornate
indipendentemente.

È presente anche un vincolo di unicità sul database per la combinazione:

`aggregateId`, `aggregateType`, `aggregateVersion`.

### Idempotenza delle operazioni

Le operazioni di modifica evitano aggiornamenti ed eventi non necessari.

Ad esempio:

- Impostare uno stato già raggiunto non genera un nuovo evento.
- Abilitare nuovamente un prodotto con le stesse date non genera una nuova modifica.
- Disabilitare un'associazione già disabilitata non produce ulteriori modifiche.

Questi comportamenti rendono idempotenti alcune operazioni di dominio, ma non equivalgono a una gestione completa
dell'idempotenza delle richieste HTTP.

## API REST

Il servizio espone le API sotto il seguente prefisso:

`/account-service/api/v1`

### Organizzazioni

| Metodo | Endpoint                     | Descrizione                |
|--------|------------------------------|----------------------------|
| POST   | `/organizations`             | Crea un'organizzazione     |
| GET    | `/organizations`             | Elenca le organizzazioni   |
| GET    | `/organizations/{id}`        | Recupera un'organizzazione |
| PATCH  | `/organizations/{id}/status` | Aggiorna lo stato          |

L'elenco delle organizzazioni supporta paginazione e filtri per stato e identificativo business.

### Abilitazioni dei prodotti

| Metodo | Endpoint                                                             | Descrizione                    |
|--------|----------------------------------------------------------------------|--------------------------------|
| GET    | `/organizations/{organizationId}/products`                           | Elenca le abilitazioni         |
| PUT    | `/organizations/{organizationId}/products/{productId}`               | Abilita o aggiorna un prodotto |
| DELETE | `/organizations/{organizationId}/products/{productId}`               | Disabilita un prodotto         |
| GET    | `/organizations/{organizationId}/products/{productName}/eligibility` | Verifica l'eleggibilità        |

La disabilitazione non comporta la cancellazione fisica dell'associazione.

### Catalogo prodotti

| Metodo | Endpoint         | Descrizione          |
|--------|------------------|----------------------|
| POST   | `/products`      | Crea un prodotto     |
| GET    | `/products`      | Elenca i prodotti    |
| GET    | `/products/{id}` | Recupera un prodotto |
| PUT    | `/products/{id}` | Aggiorna un prodotto |
| DELETE | `/products/{id}` | Elimina un prodotto  |

L'eliminazione di un prodotto è consentita soltanto quando non esistono associazioni che lo referenziano, incluse quelle
disabilitate.

### Documentazione interattiva

Il contratto OpenAPI è disponibile in:

`src/main/resources/static/openapi.yml`

Swagger UI consente di consultare gli endpoint, i parametri, gli schemi, le risposte e gli esempi, oltre a provare
direttamente le API.

## Persistenza e migrazioni

Liquibase gestisce la creazione e l'evoluzione dello schema del database.

Le principali tabelle sono:

| Tabella                | Responsabilità                     |
|------------------------|------------------------------------|
| `organization`         | Organizzazioni                     |
| `product`              | Catalogo prodotti                  |
| `organization_product` | Associazioni e periodi di validità |
| `outbox_event`         | Eventi in attesa di pubblicazione  |

Hibernate utilizza `ddl-auto: validate`: lo schema viene gestito da Liquibase e verificato da Hibernate all'avvio, senza
demandare a quest'ultimo la creazione o la modifica delle tabelle.

### Dati iniziali

Il changelog prevede il caricamento iniziale dei prodotti:

- `SCONTRINA`
- `CRM`

È inoltre presente un'organizzazione dimostrativa:

- Identifier: `DEMO-ORG-001`
- Legal name: `Demo Organization S.r.l.`
- Status: `ACTIVE`

L'organizzazione demo e le relative abilitazioni vengono caricate esclusivamente quando è attivo il contesto Liquibase
`local`.

Questo consente di mantenere separati i dati dimostrativi dai dati degli altri ambienti.

## Avvio locale

### Prerequisiti

- Docker Desktop o Docker Engine.
- Docker Compose v2.
- JDK 21 e Maven, se si desidera avviare il servizio direttamente dall'host.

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

Il database `aruba_account` viene creato dallo script di inizializzazione MySQL presente in `docker/mysql/init`.
Liquibase applica automaticamente le migrazioni all'avvio del servizio.

### Endpoint locali

| Risorsa    | URL                                                                  |
|------------|----------------------------------------------------------------------|
| API base   | `http://localhost:8080/account-service/api/v1`                       |
| Swagger UI | `http://localhost:8080/account-service/api/v1/swagger-ui/index.html` |
| Health     | `http://localhost:8080/account-service/api/v1/actuator/health`       |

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

| Variabile                   | Descrizione                    |
|-----------------------------|--------------------------------|
| `DB_URL`                    | JDBC URL del database          |
| `DB_USERNAME`               | Utente MySQL                   |
| `DB_PASSWORD`               | Password MySQL                 |
| `DB_DRIVER`                 | Driver JDBC                    |
| `DB_DIALECT`                | Dialect Hibernate              |
| `SERVER_PORT`               | Porta HTTP del servizio        |
| `KAFKA_BOOTSTRAP_SERVERS`   | Indirizzo del broker Kafka     |
| `CORS_ALLOWED_ORIGINS`      | Origini abilitate per CORS     |
| `SPRING_LIQUIBASE_CONTEXTS` | Contesti Liquibase da attivare |

Configurazione utilizzata nell'ambiente Docker Compose:

```yaml
DB_URL: jdbc:mysql://mysql:3306/aruba_account
DB_USERNAME: receipt
DB_DRIVER: com.mysql.cj.jdbc.Driver
DB_DIALECT: org.hibernate.dialect.MySQLDialect
SERVER_PORT: 8080
KAFKA_BOOTSTRAP_SERVERS: kafka:29092
SPRING_LIQUIBASE_CONTEXTS: local
```

Le credenziali MySQL vengono lette dal file `docker/.env`.

Il topic Kafka utilizzato per gli eventi è:

`account.events`

## Test

Per i test sono stati utilizzati:

- JUnit 5.
- Mockito.
- Spring MVC Test.
- H2 in-memory.
- Embedded Kafka.

La suite comprende:

- Test unitari dei service, reader, writer, mapper e validator.
- Test della gestione degli errori.
- Test del publisher Outbox, compresi i casi di errore e interruzione.
- Test delle API tramite MockMvc.
- Test di integrazione con H2.
- Test del flusso Outbox → Scheduler → Kafka, verificando l'invio e la ricezione dei messaggi sul topic embedded.
- Test dei comportamenti idempotenti e dei vincoli di unicità.

Per eseguire i test dalla root del repository:

```bash
mvn -f account-service/pom.xml test
```

Per eseguire la build completa del modulo:

```bash
mvn -f account-service/pom.xml clean verify
```

## Semplificazioni e sviluppi futuri

Considerando il tempo a disposizione e l'obiettivo della prova, ho preferito concentrarmi sulle funzionalità principali,
lasciando fuori alcuni aspetti che potrebbero essere approfonditi in una versione successiva.

In particolare:

- Non è presente un sistema completo di `Idempotency-Key` per le richieste HTTP.
- Non sono implementate autenticazione e autorizzazione.
- Non sono presenti metriche applicative dedicate o dashboard per il monitoraggio dell'Outbox.
- Non è stato implementato un test di integrazione basato su Testcontainers per verificare il comportamento del servizio
  con un database MySQL e un broker Kafka reali.

La gestione dell'Outbox adotta una consegna at-least-once: un eventuale consumer dovrà prevedere meccanismi di
deduplicazione.

## Coinvolgimento IA

Ho utilizzato strumenti di IA come supporto durante lo sviluppo, principalmente per:

- Analizzare i requisiti e confrontare possibili soluzioni architetturali.
- Approfondire aspetti implementativi e individuare potenziali criticità.
- Supportare la scrittura dei test unitari e di integrazione.
- Preparare il contratto OpenAPI a partire dalle decisioni progettuali.
- Supportare la configurazione delle dipendenze e dell'ambiente Docker.
- Analizzare e migliorare la documentazione tecnica.

Le soluzioni proposte sono state valutate e integrate nel progetto dopo averne verificato la coerenza con le scelte
architetturali e implementative effettuate.