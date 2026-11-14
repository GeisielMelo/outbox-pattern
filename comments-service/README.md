# comments-service

Dono dos **comentários** dos posts. Para validar se um post existe sem chamar o `posts-service`,
mantém uma réplica local dos IDs de posts (`known_posts`), alimentada pelo evento `PostCreated`.

- Java 21, Spring Boot 3.5, JPA/Hibernate, Flyway
- Banco: `comments_db` (Postgres)
- Porta: `8092`

## API

| Método | Rota                        | Descrição                                        |
|--------|-----------------------------|--------------------------------------------------|
| POST   | `/posts/{postId}/comments`  | Cria um comentário. Retorna `201`; `404` se o post não é conhecido. |
| GET    | `/posts/{postId}/comments`  | Lista os comentários do post, em ordem de criação. |
| DELETE | `/comments/{commentId}`     | Remove um comentário. Retorna `204`; `404` se não existe. |

```bash
curl -s -X POST localhost:8092/posts/$POST_ID/comments -H 'Content-Type: application/json' \
  -d '{"author":"bruno","content":"Muito bom"}'
```

Não há autenticação: `author` vem no corpo da requisição.

> Logo depois de um post ser criado, este serviço pode responder `404` por alguns instantes, até o
> `PostCreated` chegar. É consistência eventual; o cliente deve tentar de novo.

## Eventos

### Publica (via outbox + Debezium)

Tópico: **`outbox.event.comment`** · key: `postId` (mantém a ordem dos eventos de um mesmo post)
Headers: `eventId` (UUID), `eventType`

| eventType        | Payload                                                |
|------------------|--------------------------------------------------------|
| `CommentCreated` | `{ "commentId", "postId", "author", "createdAt" }`     |
| `CommentDeleted` | `{ "commentId", "postId" }`                            |

### Consome

Consumer group: `comments-service`

| Tópico              | eventType     | Efeito                          |
|---------------------|---------------|---------------------------------|
| `outbox.event.post` | `PostCreated` | Insere o `postId` em `known_posts` |

## Como funciona

- **Outbox.** O comentário e a linha na `outbox` são gravados na mesma transação. O Debezium lê o
  INSERT no WAL e publica; o serviço nunca publica direto no Kafka.
- **Inbox.** Cada evento consumido tem o `eventId` gravado em `processed_events` na mesma transação
  do efeito. Um evento repetido é ignorado.
- **Erros.** São 3 retentativas com 1s de intervalo; depois a mensagem vai para `{tópico}.DLT`.
- **Limpeza.** Um job apaga as linhas da outbox com mais de 10 minutos.

## Estrutura do código

Pacote base: `com.social.comments`

```
controller/   CommentController           HTTP: recebe DTOs, delega ao service
dto/          CreateCommentRequest, CommentResponse
service/      CommentService              regras de negócio de comentários + outbox
              KnownPostService            mantém/consulta a réplica de posts
              OutboxService               grava eventos na outbox (mesma transação)
              InboxService                deduplica eventos consumidos
repository/   CommentRepository, KnownPostRepository, OutboxEventRepository, ProcessedEventRepository
model/        Comment, KnownPost, OutboxEvent, ProcessedEvent    entidades JPA
mapper/       CommentMapper               entidade <-> DTO <-> evento
event/        CommentCreatedEvent, CommentDeletedEvent           publicados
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
Entidades nunca saem do service: a API recebe e devolve DTOs.

## Tabelas (Flyway: `src/main/resources/db/migration`)

| Tabela             | Uso                                         |
|--------------------|---------------------------------------------|
| `comments`         | Comentários                                 |
| `known_posts`      | Réplica dos IDs de posts existentes         |
| `outbox`           | Eventos a publicar (lida pelo Debezium)     |
| `processed_events` | Inbox / deduplicação de eventos consumidos  |

## Conector Debezium

A configuração do conector deste serviço fica em [`debezium-connector.json`](debezium-connector.json).
Ele lê apenas `public.outbox` de `comments_db` e usa o `EventRouter`.

```bash
curl -X PUT -H 'Content-Type: application/json' \
  --data @debezium-connector.json localhost:8083/connectors/comments-outbox/config
```

Requisito do Postgres: `wal_level=logical`.

## Configuração

| Variável         | Padrão                                          |
|------------------|-------------------------------------------------|
| `DB_URL`         | `jdbc:postgresql://localhost:5432/comments_db`  |
| `DB_USER`        | `postgres`                                      |
| `DB_PASSWORD`    | `postgres`                                      |
| `KAFKA_BOOTSTRAP`| `localhost:9092`                                |

Propriedades da outbox em `application.yml`: `outbox.retention-minutes` (10) e `outbox.cleanup-interval-ms` (60000).

## Rodando

Com Postgres, Kafka e Kafka Connect já de pé e o conector registrado:

```bash
mvn spring-boot:run
```

Ou via Docker:

```bash
docker build -t comments-service .
docker run -p 8092:8092 -e DB_URL=... -e KAFKA_BOOTSTRAP=... comments-service
```
