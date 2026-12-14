# Aruba Interview

## Avvio con Docker Compose

Prerequisiti: Docker Engine/Desktop con Docker Compose v2.

Copiare `docker/.env.example` in `docker/.env` e impostare i valori di sviluppo desiderati. Il database `aruba` e le credenziali d'esempio sono destinati solo allo sviluppo locale.

Avvio dalla root:

```sh
docker compose -f docker/docker-compose.yml --env-file docker/.env up --build -d
```

PostgreSQL è disponibile su `localhost:5432`, Kafka su `localhost:9092` e Account-Service su `http://localhost:8080`. I servizi Docker usano gli hostname interni `postgres` e `kafka:29092`.

Arresto:

```sh
docker compose -f docker/docker-compose.yml --env-file docker/.env down
```

I dati di PostgreSQL e Kafka restano nei volumi Compose; `down -v` li elimina.

Nel checkout attuale non è presente il progetto Receipt-Service (né sorgenti, POM o configurazioni applicative). Il servizio e il riferimento al relativo Dockerfile sono predisposti, ma Compose non potrà avviare l'intero stack finché il progetto non verrà aggiunto; non è stato creato un placeholder.
