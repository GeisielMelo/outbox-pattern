# comments-service

Adds, lists and removes comments on posts. It runs on port `8092`, and the [main README](../README.md) shows how to start it.

## API

| Method | Route | What it does |
| --- | --- | --- |
| POST | `/posts/{postId}/comments` | Adds a comment from `author` and `content` |
| GET | `/posts/{postId}/comments` | Lists the comments of a post, oldest first |
| DELETE | `/comments/{commentId}` | Removes a comment |

Right after a post is created, this service can answer `404` until `PostCreated` arrives. Trying again a moment later works.

## Events it publishes

They go to the `outbox.event.comment` topic. The post ID is the message key, so events about the same post stay in order. The `eventId` and `eventType` are in the headers.

| Event | Content |
| --- | --- |
| `CommentCreated` | `commentId`, `postId`, `author`, `createdAt` |
| `CommentDeleted` | `commentId`, `postId` |

## Events it listens to

| Topic | Event | What changes |
| --- | --- | --- |
| `outbox.event.post` | `PostCreated` | The post ID is added to `known_posts` |

## Tables

| Table | What it keeps |
| --- | --- |
| `comments` | Comments |
| `known_posts` | IDs of the posts that exist |
| `outbox` | Events for Debezium to send |
| `processed_events` | IDs of the events already handled |

## Settings

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/comments_db` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `KAFKA_BOOTSTRAP` | `localhost:9092` |

Events stay in the `outbox` table for 10 minutes, and a job looks for old ones every minute. Both times are in `application.yml`. The Debezium settings are in [`debezium-connector.json`](debezium-connector.json).
