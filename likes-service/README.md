# likes-service

Dono dos **likes** dos posts. Cada usuário pode curtir um post uma única vez. Para validar se um post
existe sem chamar o `posts-service`, mantém uma réplica local dos IDs de posts (`known_posts`),
alimentada pelo evento `PostCreated`.

- Java 21, Spring Boot 3.5, JPA/Hibernate, Flyway
- Banco: `likes_db` (Postgres)
- Porta: `8093`

## API

| Método | Rota                              | Descrição                                          |
|--------|-----------------------------------|----------------------------------------------------|
| PUT    | `/posts/{postId}/likes/{userId}`  | Curte o post. Retorna `204`; `404` se o post não é conhecido. Idempotente. |
| DELETE | `/posts/{postId}/likes/{userId}`  | Remove o like. Retorna `204`. Idempotente.         |
| GET    | `/posts/{postId}/likes`           | Retorna `{ "postId", "likes" }` com o total.       |

```bash
curl -s -X PUT localhost:8093/posts/$POST_ID/likes/bruno -o /dev/null -w '%{http_code}\n'
curl -s localhost:8093/posts/$POST_ID/likes
```

Não há autenticação: `userId` vem na URL.

Curtir duas vezes não gera dois likes nem dois eventos: o insert usa
`on conflict (post_id, user_id) do nothing`, que também é seguro contra requisições simultâneas.

> Logo depois de um post ser criado, este serviço pode responder `404` por alguns instantes, até o
> `PostCreated` chegar. É consistência eventual; o cliente deve tentar de novo.

## Eventos

### Publica (via outbox + Debezium)

Tópico: **`outbox.event.like`** · key: `postId` (mantém a ordem dos eventos de um mesmo post)
Headers: `eventId` (UUID), `eventType`

| eventType     | Payload                   |
|---------------|---------------------------|
| `LikeAdded`   | `{ "postId", "userId" }`  |
| `LikeRemoved` | `{ "postId", "userId" }`  |

Os eventos só são publicados quando o estado muda de fato.

### Consome

Consumer group: `likes-service`

| Tópico              | eventType     | Efeito                             |
|---------------------|---------------|------------------------------------|
| `outbox.event.post` | `PostCreated` | Insere o `postId` em `known_posts` |

## Como funciona

- **Outbox.** O like e a linha na `outbox` são gravados na mesma transação. O Debezium lê o INSERT
  no WAL e publica; o serviço nunca publica direto no Kafka.
- **Inbox.** Cada evento consumido tem o `eventId` gravado em `processed_events` na mesma transação
  do efeito. Um evento repetido é ignorado.
- **Erros.** São 3 retentativas com 1s de intervalo; depois a mensagem vai para `{tópico}.DLT`.
- **Limpeza.** Um job apaga as linhas da outbox com mais de 10 minutos.

## Estrutura do código

Pacote base: `com.social.likes`

```
controller/   LikeController              HTTP: delega ao service
dto/          LikeCountResponse
service/      LikeService                 regras de negócio de likes + outbox
              KnownPostService            mantém/consulta a réplica de posts
              OutboxService               grava eventos na outbox (mesma transação)
              InboxService                deduplica eventos consumidos
repository/   PostLikeRepository, KnownPostRepository, OutboxEventRepository, ProcessedEventRepository
model/        PostLike, KnownPost, OutboxEvent, ProcessedEvent   entidades JPA
mapper/       LikeMapper                  DTO e eventos
event/        LikeAddedEvent, LikeRemovedEvent                   publicados
              PostCreatedEvent                                   consumido
              EventTypes, EventMetadata   tópicos/tipos e headers do evento
messaging/    EventMessageReader          lê headers e payload das mensagens Kafka
  listener/   PostEventsListener          @KafkaListener: só converte e delega ao service
scheduler/    OutboxCleanupJob            limpeza periódica da outbox
config/       KafkaConfig                 retry + DLT
exception/    ResourceNotFoundException, GlobalExceptionHandler (respostas RFC 7807)
```

Fluxo de dependências: `controller` / `listener` → `service` → `repository` → `model`.
Controllers e listeners não têm regra de negócio nem transação; quem abre a transação é o service.

## Tabelas (Flyway: `src/main/resources/db/migration`)

| Tabela             | Uso                                                 |
|--------------------|-----------------------------------------------------|
| `likes`            | Likes, com `UNIQUE (post_id, user_id)`              |
| `known_posts`      | Réplica dos IDs de posts existentes                 |
| `outbox`           | Eventos a publicar (lida pelo Debezium)             |
| `processed_events` | Inbox / deduplicação de eventos consumidos          |

## Conector Debezium

A configuração do conector deste serviço fica em [`debezium-connector.json`](debezium-connector.json).
Ele lê apenas `public.outbox` de `likes_db` e usa o `EventRouter`.

```bash
curl -X PUT -H 'Content-Type: application/json' \
  --data @debezium-connector.json localhost:8083/connectors/likes-outbox/config
```

Requisito do Postgres: `wal_level=logical`.

## Configuração

| Variável         | Padrão                                       |
|------------------|----------------------------------------------|
| `DB_URL`         | `jdbc:postgresql://localhost:5432/likes_db`  |
| `DB_USER`        | `postgres`                                   |
| `DB_PASSWORD`    | `postgres`                                   |
| `KAFKA_BOOTSTRAP`| `localhost:9092`                             |

Propriedades da outbox em `application.yml`: `outbox.retention-minutes` (10) e `outbox.cleanup-interval-ms` (60000).

## Rodando

Com Postgres, Kafka e Kafka Connect já de pé e o conector registrado:

```bash
mvn spring-boot:run
```

Ou via Docker:

```bash
docker build -t likes-service .
docker run -p 8093:8093 -e DB_URL=... -e KAFKA_BOOTSTRAP=... likes-service
```
