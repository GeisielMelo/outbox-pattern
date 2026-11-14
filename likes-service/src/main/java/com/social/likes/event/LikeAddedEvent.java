package com.social.likes.event;

import java.util.UUID;

/** Publicado em outbox.event.like. */
public record LikeAddedEvent(UUID postId, String userId) {
}
