# posts-service

Dono dos **posts**. Cria e lista posts, e mantém os contadores de comentários e likes de cada post
a partir dos eventos publicados por `comments-service` e `likes-service`.

- Java 21, Spring Boot 3.5, JPA/Hibernate, Flyway
- Banco: `posts_db` (Postgres)
- Porta: `8091`

## API

| Método | Rota          | Descrição                                   |
|--------|---------------|---------------------------------------------|
| POST   | `/posts`      | Cria um post. Retorna `201` com o post.     |
| GET    | `/posts`      | Lista os posts, do mais recente ao mais antigo. |
| GET    | `/posts/{id}` | Retorna um post, com `commentCount` e `likeCount`. |

```bash
curl -s -X POST localhost:8091/posts -H 'Content-Type: application/json' \
  -d '{"author":"ana","title":"Outbox","content":"Testando Debezium"}'
```

Não há autenticação: `author` vem no corpo da requisição.

## Eventos

### Publica (via outbox + Debezium)

Tópico: **`outbox.event.post`** · key: `postId`
Headers: `eventId` (UUID), `eventType`

| eventType     | Payload                                          |
|---------------|--------------------------------------------------|
| `PostCreated` | `{ "postId", "author", "title", "createdAt" }`   |

### Consome

Consumer group: `posts-service`

| Tópico                 | eventType                          | Efeito                    |
|------------------------|------------------------------------|---------------------------|
| `outbox.event.comment` | `CommentCreated`, `CommentDeleted` | `commentCount` +1 / -1    |
| `outbox.event.like`    | `LikeAdded`, `LikeRemoved`         | `likeCount` +1 / -1       |

Os contadores são **eventualmente consistentes**: podem levar alguns instantes para refletir uma ação.

## Como funciona

- **Outbox.** `PostService.create` grava o post e a linha na tabela `outbox` na mesma transação.
  O serviço nunca publica direto no Kafka. O Debezium lê o INSERT no WAL e publica.
- **Inbox.** Cada evento consumido tem o `eventId` gravado em `processed_events` na mesma transação
  do efeito. Um evento repetido é ignorado.
- **Erros.** São 3 retentativas com 1s de intervalo; depois a mensagem vai para `{tópico}.DLT`.
- **Limpeza.** Um job apaga as linhas da outbox com mais de 10 minutos.

## Estrutura do código

Pacote base: `com.social.posts`

```
controller/   PostController              HTTP: recebe DTOs, delega ao service
dto/          CreatePostRequest, PostResponse
service/      PostService                 regras de negócio de posts + outbox
              PostEngagementService       aplica eventos de comentários/likes nos contadores
              OutboxService               grava eventos na outbox (mesma transação)
              InboxService                deduplica eventos consumidos
repository/   PostRepository, OutboxEventRepository, ProcessedEventRepository
model/        Post, OutboxEvent, ProcessedEvent          entidades JPA
mapper/       PostMapper                  entidade <-> DTO <-> evento
event/        PostCreatedEvent            publicado
              CommentEvent, LikeEvent     consumidos
              EventTypes, EventMetadata   tópicos/tipos e headers do evento
messaging/    EventMessageReader          lê headers e payload das mensagens Kafka
  listener/   EngagementEventsListener    @KafkaListener: só converte e delega ao service
scheduler/    OutboxCleanupJob            limpeza periódica da outbox
config/       KafkaConfig                 retry + DLT
exception/    ResourceNotFoundException, GlobalExceptionHandler (respostas RFC 7807)
```

Fluxo de dependências: `controller` / `listener` → `service` → `repository` → `model`.
Controllers e listeners não têm regra de negócio nem transação; quem abre a transação é o service.
Entidades nunca saem do service: a API recebe e devolve DTOs.

## Tabelas (Flyway: `src/main/resources/db/migration`)

| Tabela             | Uso                                       |
|--------------------|-------------------------------------------|
| `posts`            | Dados do post e contadores                |
| `outbox`           | Eventos a publicar (lida pelo Debezium)   |
| `processed_events` | Inbox / deduplicação de eventos consumidos |

## Conector Debezium

A configuração do conector deste serviço fica em [`debezium-connector.json`](debezium-connector.json).
Ele lê apenas `public.outbox` de `posts_db` e usa o `EventRouter`.

Para registrar manualmente num Kafka Connect:

```bash
curl -X PUT -H 'Content-Type: application/json' \
  --data @debezium-connector.json localhost:8083/connectors/posts-outbox/config
```

Requisito do Postgres: `wal_level=logical`.

## Configuração

| Variável         | Padrão                                       |
|------------------|----------------------------------------------|
| `DB_URL`         | `jdbc:postgresql://localhost:5432/posts_db`  |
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
docker build -t posts-service .
docker run -p 8091:8091 -e DB_URL=... -e KAFKA_BOOTSTRAP=... posts-service
```
