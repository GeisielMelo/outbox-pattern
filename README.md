# outbox-pattern

Projeto de estudo do **Transactional Outbox Pattern** com **Debezium (CDC)** e **Kafka**, usando
três microsserviços de uma rede social simplificada.

Cada serviço grava a mudança de negócio e o evento (tabela `outbox`) **na mesma transação**. Nenhum
serviço publica direto no Kafka: o Debezium lê os INSERTs da `outbox` no WAL do Postgres e publica
os eventos. Do lado do consumo, uma **inbox** (`processed_events`) deduplica eventos repetidos.

## Arquitetura

```
             ┌──────────────┐  PostCreated   ┌──────────────────┐
  HTTP ────▶ │ posts-service│ ─────────────▶ │ comments-service │ ◀──── HTTP
             │    :8091     │ ◀───────────── │      :8092       │
             └──────────────┘ CommentCreated └──────────────────┘
                 ▲      │     CommentDeleted
                 │      │ PostCreated     ┌───────────────┐
                 │      └───────────────▶ │ likes-service │ ◀──── HTTP
                 └─────────────────────── │     :8093     │
                   LikeAdded / LikeRemoved└───────────────┘

  serviço ──(mesma transação)──▶ tabela outbox ──WAL──▶ Debezium ──▶ Kafka ──▶ consumidores
```

| Serviço                                | Banco         | Publica em             | Consome                                        |
|----------------------------------------|---------------|------------------------|------------------------------------------------|
| [posts-service](posts-service/)        | `posts_db`    | `outbox.event.post`    | `outbox.event.comment`, `outbox.event.like`    |
| [comments-service](comments-service/)  | `comments_db` | `outbox.event.comment` | `outbox.event.post`                            |
| [likes-service](likes-service/)        | `likes_db`    | `outbox.event.like`    | `outbox.event.post`                            |

Cada serviço tem um README com API, eventos, tabelas e estrutura do código.

## Conceitos praticados

- **Outbox + CDC:** Debezium `PostgresConnector` com o SMT `EventRouter`, que roteia pelo
  `aggregatetype` para o tópico `outbox.event.<aggregate>` e manda `eventId` e `eventType` como headers.
- **Inbox / idempotência:** o `eventId` é gravado em `processed_events` na mesma transação do efeito.
- **Réplica local de dados:** `comments-service` e `likes-service` mantêm `known_posts` a partir do
  `PostCreated` para validar posts sem chamar o `posts-service` (consistência eventual).
- **Retry + DLT:** 3 retentativas com 1s de intervalo, depois a mensagem vai para `{tópico}.DLT`.
- **Limpeza da outbox:** um job apaga as linhas já capturadas pelo Debezium.
- **Database per service:** um Postgres com uma database por serviço.

## Stack

Java 21 · Spring Boot 3.5 · Spring Data JPA · Flyway · Spring Kafka · PostgreSQL 16 ·
Apache Kafka 3.9 (KRaft) · Debezium 3.0 · Kafka UI · Docker Compose

## Como rodar

```bash
docker compose up --build
```

O serviço `register-connectors` registra os três conectores Debezium
(`<serviço>/debezium-connector.json`) antes de os serviços subirem.

| Endereço                | O quê                        |
|-------------------------|------------------------------|
| `localhost:8091`        | posts-service                |
| `localhost:8092`        | comments-service             |
| `localhost:8093`        | likes-service                |
| `localhost:8080`        | Kafka UI (tópicos e conectores) |
| `localhost:8083`        | Kafka Connect REST API       |
| `localhost:9092`        | Kafka (acesso pelo host)     |
| `localhost:5432`        | Postgres (`postgres`/`postgres`) |

## Testando o fluxo

```bash
# 1. Cria um post
POST_ID=$(curl -s -X POST localhost:8091/posts -H 'Content-Type: application/json' \
  -d '{"author":"ana","title":"Outbox","content":"Testando Debezium"}' | jq -r .id)

# 2. Comenta e curte (pode dar 404 por alguns instantes, até o PostCreated chegar)
curl -s -X POST localhost:8092/posts/$POST_ID/comments -H 'Content-Type: application/json' \
  -d '{"author":"bruno","content":"Muito bom"}'
curl -s -X PUT localhost:8093/posts/$POST_ID/likes/bruno

# 3. Os contadores do post são atualizados pelos eventos
curl -s localhost:8091/posts/$POST_ID
```

Para recomeçar do zero (apaga os bancos): `docker compose down -v`.
