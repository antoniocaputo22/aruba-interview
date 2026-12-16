# Aruba Interview

## Avvio con Docker Compose

Prerequisiti: Docker Engine/Desktop con Docker Compose v2.

Copiare `docker/.env.example` in `docker/.env` e impostare i valori di sviluppo desiderati. Il database `aruba` e le credenziali d'esempio sono destinati solo allo sviluppo locale.

Avvio dalla root:

```sh
docker compose -f docker/docker-compose.yml --env-file docker/.env up --build -d
```

MySQL è disponibile su `localhost:3306` e Kafka su `localhost:9092`. Gli endpoint locali sono:

- Account-Service API: `http://localhost:8080/account-service/api/v1`
- Receipt-Service API: `http://localhost:8081/receipt-service/api/v1`
- Account-Service Swagger UI: `http://localhost:8080/account-service/api/v1/swagger-ui/index.html`
- Receipt-Service Swagger UI: `http://localhost:8081/receipt-service/api/v1/swagger-ui/index.html`
- Health: append `/actuator/health` to either service API prefix.

I servizi Docker si raggiungono tramite gli hostname interni `mysql`, `kafka:29092` e `account-service:8080`.

Arresto:

```sh
docker compose -f docker/docker-compose.yml --env-file docker/.env down
```

I dati di MySQL e Kafka restano nei volumi Compose; `down -v` li elimina.
