# likes-service

Adds, removes and counts the likes of a post. It runs on port `8093`, and the [main README](../README.md) shows how to start it.

## API

| Method | Route | What it does |
| --- | --- | --- |
| PUT | `/posts/{postId}/likes/{userId}` | Likes a post |
| DELETE | `/posts/{postId}/likes/{userId}` | Removes a like |
| GET | `/posts/{postId}/likes` | Returns how many likes a post has |

Liking a post twice counts once and publishes one event, even when both requests arrive together. Removing a like that doesn't exist changes nothing.

Right after a post is created, this service can answer `404` until `PostCreated` arrives. Trying again a moment later works.

## Events it publishes

They go to the `outbox.event.like` topic. The post ID is the message key, so events about the same post stay in order. The `eventId` and `eventType` are in the headers.

| Event | Content |
| --- | --- |
| `LikeAdded` | `postId`, `userId` |
| `LikeRemoved` | `postId`, `userId` |

## Events it listens to

| Topic | Event | What changes |
| --- | --- | --- |
| `outbox.event.post` | `PostCreated` | The post ID is added to `known_posts` |

## Tables

| Table | What it keeps |
| --- | --- |
| `likes` | Likes, one for each person on each post |
| `known_posts` | IDs of the posts that exist |
| `outbox` | Events for Debezium to send |
| `processed_events` | IDs of the events already handled |

## Settings

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/likes_db` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `KAFKA_BOOTSTRAP` | `localhost:9092` |

Events stay in the `outbox` table for 10 minutes, and a job looks for old ones every minute. Both times are in `application.yml`. The Debezium settings are in [`debezium-connector.json`](debezium-connector.json).
