# Account Service

Servizio REST sviluppato con Java 21 e Spring Boot 3.5 per la gestione delle organizzazioni, dei prodotti e delle
relative abilitazioni.

Il servizio utilizza PostgreSQL per la persistenza, Liquibase per la gestione dello schema e Kafka per la pubblicazione
degli eventi relativi alle modifiche del dominio.

## Indice

- [Architettura](#architettura)
- [Scelte progettuali](#scelte-progettuali)
- [Avvio locale](#avvio-locale)
- [Semplificazioni e sviluppi futuri](#semplificazioni-e-sviluppi-futuri)
- [Coinvolgimento IA](#coinvolgimento-ia)
- [Test](#test)

## Architettura

Ho cercato di mantenere una struttura abbastanza semplice, separando le responsabilità dei diversi componenti:

```text
HTTP / OpenAPI
    -> Controller
        -> Service
            -> Reader / Writer
                -> Repository JPA
                    -> PostgreSQL

            -> Outbox
                -> Scheduler
                    -> Kafka
```

In particolare:

- **Controller**: gestiscono le richieste HTTP e delegano le operazioni ai service.
- **Service**: contengono la logica applicativa e coordinano le operazioni.
- **Reader / Writer**: separano le operazioni di lettura da quelle di scrittura.
- **Mapper**: MapStruct gestisce la conversione tra entità, DTO e modelli generati.
- **Repository**: gestiscono l'accesso ai dati tramite JPA.
- **Liquibase**: gestisce la creazione e l'aggiornamento dello schema del database.

Il contratto REST è definito in `src/main/resources/static/openapi.yml`. Ho scelto un approccio OpenAPI-first,
utilizzando il plugin Maven per generare le interfacce e i modelli necessari durante la build.

Per la gestione degli errori viene utilizzato Problem Details secondo RFC 9457.

## Scelte progettuali

### Organizzazioni e abilitazioni

Il dominio è composto principalmente da tre entità:

- **Organization**: rappresenta l'organizzazione cliente.
- **Product**: rappresenta un prodotto disponibile.
- **OrganizationProduct**: rappresenta l'abilitazione di un prodotto per una determinata organizzazione.

Ho scelto di mantenere una sola associazione per coppia organizzazione/prodotto, aggiornandone lo stato e le date in
caso di successive abilitazioni o disabilitazioni.

Le abilitazioni hanno una data iniziale e una data finale opzionale. La sola presenza di un'associazione attiva non è
sufficiente per considerare disponibile un prodotto: vengono verificate anche le date di validità e lo stato
dell'organizzazione.

### Transazioni e Outbox

Una delle parti su cui ho dedicato maggiore attenzione è stata la gestione degli eventi.

Quando un'organizzazione viene creata o modificata, non pubblico direttamente un messaggio su Kafka all'interno della
transazione applicativa.

Ho preferito utilizzare il pattern Transactional Outbox: nella stessa transazione vengono salvati sia la modifica del
dominio sia il relativo evento nella tabella `outbox_event`.

Successivamente uno scheduler si occupa di recuperare gli eventi ancora da pubblicare e inviarli a Kafka.

In questo modo, se la transazione applicativa fallisce, anche l'evento viene annullato. Se invece Kafka non è
disponibile, l'evento rimane salvato nel database e può essere ritentato.

La pubblicazione prevede:

- Batch configurabile, con dimensione predefinita di 50 eventi.
- Timeout di 5 secondi per l'invio.
- Un massimo di 5 tentativi.
- Retry con backoff esponenziale, a partire da 5 secondi e fino a un massimo di 300 secondi.

L'evento viene contrassegnato come pubblicato solo dopo aver ricevuto conferma da Kafka.

La pubblicazione e l'aggiornamento del database non possono però essere atomici: in caso di interruzione tra l'invio del
messaggio e l'aggiornamento dell'Outbox, lo stesso evento potrebbe essere pubblicato nuovamente.

Per questo motivo la consegna va considerata at-least-once e i consumer dovranno gestire eventuali duplicati.

### Gestione della concorrenza

Per gli eventi ho introdotto un campo `aggregateVersion`, utile a identificare l'ordine delle modifiche effettuate sullo
stesso aggregato.

La versione viene calcolata recuperando l'ultima versione presente nell'Outbox e incrementandola di uno.

Per evitare che due richieste concorrenti sulla stessa organizzazione calcolino la medesima versione, utilizzo un lock
pessimista (`PESSIMISTIC_WRITE`) sulla relativa riga dell'organizzazione.

Il lock viene mantenuto per tutta la transazione, mentre organizzazioni differenti possono essere aggiornate
indipendentemente.

È presente anche un vincolo di unicità sul database per la combinazione `aggregateId`, `aggregateType` e
`aggregateVersion`, come ulteriore protezione.

### Idempotenza

Ho cercato di gestire le operazioni di aggiornamento evitando modifiche ed eventi non necessari.

Ad esempio, una richiesta che imposta uno stato già raggiunto non genera un nuovo evento. Lo stesso vale per una PUT di
un'abilitazione con gli stessi dati o per una DELETE su un'associazione già disabilitata.

Questo comportamento non equivale a una gestione completa dell'idempotenza delle richieste HTTP. In particolare, non è
implementato un meccanismo `Idempotency-Key` per restituire la risposta originale in caso di retry di una POST.

### Altre funzionalità

Il servizio include inoltre:

- Paginazione delle risorse.
- Virtual threads abilitati.
- Spring Actuator per health e info.
- Micrometer Tracing con traceId nei log.
- Logbook per il logging delle richieste REST.
- Swagger UI per consultare il contratto API.

## Avvio locale

### Requisiti

- JDK 21
- Maven
- PostgreSQL
- Kafka

### Configurazione

Impostare le variabili d'ambiente necessarie:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/account_service
export DB_USERNAME=account_service
export DB_PASSWORD=account_service
export CORS_ALLOWED_ORIGINS=http://localhost:3000
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
```

Il database deve essere già disponibile. Liquibase si occupa di applicare automaticamente lo schema all'avvio
dell'applicazione.

### Avvio

```bash
cd aruba-parent
mvn install

cd ../account-service
mvn spring-boot:run
```

Con la configurazione predefinita:

- API: `http://localhost:8080/account-service/api/v1`
- Swagger UI: `http://localhost:8080/account-service/api/v1/swagger-ui/index.html`
- Health: `http://localhost:8080/account-service/api/v1/actuator/health`

Il contratto OpenAPI è disponibile anche in `src/main/resources/static/openapi.yml`.

## Coinvolgimento IA

Ho utilizzato strumenti di IA come supporto durante lo sviluppo, principalmente per:

- Analizzare i requisiti e confrontare possibili soluzioni architetturali.
- Approfondire alcuni aspetti implementativi e individuare possibili criticità.
- Supportare la scrittura dei test di integrazione e unitari.
- Sviluppare la parte relativa alla gestione dei prodotti, seguendo la struttura già introdotta per le organizzazioni.
- Preparare il contratto OpenAPI a partire dalle decisioni progettuali.
- Supportare la configurazione di alcune dipendenze e la stesura della documentazione.

Le soluzioni proposte sono state valutate e integrate nel progetto dopo averne verificato la coerenza con le scelte
effettuate.

## Test

Per i test ho utilizzato JUnit 5, Mockito, Spring MVC Test e Kafka Embedded.

La suite comprende:

- Test unitari dei service, reader, writer, mapper e validator.
- Test della gestione degli errori.
- Test del publisher Outbox, compresi i casi di errore e interruzione.
- Test delle API tramite MockMvc.
- Test di integrazione con H2.
- Test del flusso Outbox → Scheduler → Kafka, verificando l'invio e la ricezione del messaggio sul topic embedded.
- Test dei comportamenti idempotenti e dei vincoli di unicità.

Per eseguire i test:

```bash
mvn test
```

## Semplificazioni e sviluppi futuri

Considerando il tempo a disposizione e l'obiettivo della prova, ho preferito concentrarmi sulle funzionalità principali,
lasciando fuori alcuni aspetti che potrebbero essere approfonditi in una versione successiva.

In particolare:

- Non è presente un sistema completo di `Idempotency-Key` per le richieste HTTP.
- Non sono implementate autenticazione e autorizzazione.
- Non sono presenti metriche applicative dedicate o dashboard per il monitoraggio dell'Outbox.
- Non è stato implementato un test di integrazione basato su Testcontainers per verificare il comportamento del servizio
  in un ambiente Kafka reale, seppur containerizzato.