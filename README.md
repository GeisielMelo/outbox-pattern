<p align="center">
  <img alt="" src="docs/icon.svg" width="56" />
</p>
<h1 align="center">Outbox Pattern</h1>
<p align="center">
  Three services that stay in sync without losing events, using the transactional outbox pattern.
</p>
<p align="center">
  <a href="https://geisiel.com"><b>Portfolio</b></a>
</p>

```mermaid
flowchart LR
  client([Client]) -->|creates a post| service[Posts service]
  subgraph transaction [One transaction]
    posts[(posts)]
    outbox[(outbox)]
  end
  service --> posts
  service --> outbox
  outbox -->|write-ahead log| debezium[Debezium]
  debezium --> kafka[[Kafka]]
  kafka --> comments[Comments service]
  kafka --> likes[Likes service]
```

A service that saves to its database and then publishes to Kafka can fail between the two. The change is saved, but the other services never hear about it.

Here, each service saves the change and its event in the same transaction, so either both exist or neither does. Debezium then reads the event from the PostgreSQL log and sends it to Kafka. I built this project to study the pattern, using a small social network as the example.

## The services

| Service | What it does | Events it publishes | Events it listens to |
| --- | --- | --- | --- |
| [posts-service](posts-service/README.md) | Creates posts and counts their comments and likes | `PostCreated` | `CommentCreated`, `CommentDeleted`, `LikeAdded`, `LikeRemoved` |
| [comments-service](comments-service/README.md) | Adds and removes comments | `CommentCreated`, `CommentDeleted` | `PostCreated` |
| [likes-service](likes-service/README.md) | Adds and removes likes | `LikeAdded`, `LikeRemoved` | `PostCreated` |

Each service has its own database, and none of them calls another. Comments and likes keep a copy of the post IDs, so they can check that a post exists on their own.

## How it works

| Pattern | Where it is used |
| --- | --- |
| Transactional outbox | [OutboxService](posts-service/src/main/java/com/social/posts/service/OutboxService.java) only runs inside the transaction that makes the change |
| Change data capture | Debezium reads the `outbox` table and picks the Kafka topic, with [settings](posts-service/debezium-connector.json) for each service |
| Inbox | [InboxService](posts-service/src/main/java/com/social/posts/service/InboxService.java) saves the ID of each event it handles, in the same transaction as the result, and skips repeated ones |
| Dead letter topic | [KafkaConfig](posts-service/src/main/java/com/social/posts/config/KafkaConfig.java) sets aside the messages that keep failing |

## When something fails

- **A service stops after saving:** the event is already in the database, so Debezium still sends it.
- **Debezium stops:** PostgreSQL keeps the log until it comes back.
- **An event arrives twice:** the inbox ignores the second one.
- **A message can't be handled:** the service tries three more times, one second apart, then moves it to a `.DLT` topic. Malformed messages go there right away.

## Limits

- There is no sign-in. Whoever makes the request says who they are.
- A new post can take a moment to reach the other services. Until then, commenting on it or liking it returns `404`.
- The setup is for a local computer: one Kafka broker, one PostgreSQL server and sample passwords.
- The code comments and error messages are in Portuguese.

## Tech stack

- **Java 21** and **Spring Boot 3.5**
- **PostgreSQL 16**, with a database for each service
- **Debezium 3.0** and **Apache Kafka 3.9**
- **Docker Compose**

## Running it

You need Docker with Compose. The first run downloads the images and builds the services.

```bash
docker compose up --build
```

Create a post and copy the `id` from the answer:

```bash
curl -X POST localhost:8091/posts -H 'Content-Type: application/json' -d '{"author":"ana","title":"Outbox","content":"Trying Debezium"}'
```

Comment on it and like it, with that ID in place of `<id>`:

```bash
curl -X POST localhost:8092/posts/<id>/comments -H 'Content-Type: application/json' -d '{"author":"bruno","content":"Nice"}'
curl -X PUT localhost:8093/posts/<id>/likes/bruno
```

The post now counts one comment and one like, both updated by events:

```bash
curl localhost:8091/posts/<id>
```

You can follow the messages in Kafka UI, at http://localhost:8080. To stop everything and delete the data, run `docker compose down -v`.

## License

[MIT](LICENSE)
