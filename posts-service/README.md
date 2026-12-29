# posts-service

Creates and lists posts, and counts the comments and likes of each one. It runs on port `8091`, and the [main README](../README.md) shows how to start it.

## API

| Method | Route | What it does |
| --- | --- | --- |
| POST | `/posts` | Creates a post from `author`, `title` and `content` |
| GET | `/posts` | Lists the posts, newest first |
| GET | `/posts/{id}` | Returns a post with its `commentCount` and `likeCount` |

The counts come from events, so they can take a moment to change.

## Events it publishes

They go to the `outbox.event.post` topic. The post ID is the message key, so events about the same post stay in order. The `eventId` and `eventType` are in the headers.

| Event | Content |
| --- | --- |
| `PostCreated` | `postId`, `author`, `title`, `createdAt` |

## Events it listens to

| Topic | Event | What changes |
| --- | --- | --- |
| `outbox.event.comment` | `CommentCreated`, `CommentDeleted` | `commentCount` goes up or down by 1 |
| `outbox.event.like` | `LikeAdded`, `LikeRemoved` | `likeCount` goes up or down by 1 |

## Tables

| Table | What it keeps |
| --- | --- |
| `posts` | Posts and their counts |
| `outbox` | Events for Debezium to send |
| `processed_events` | IDs of the events already handled |

## Settings

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/posts_db` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `KAFKA_BOOTSTRAP` | `localhost:9092` |

Events stay in the `outbox` table for 10 minutes, and a job looks for old ones every minute. Both times are in `application.yml`. The Debezium settings are in [`debezium-connector.json`](debezium-connector.json).
