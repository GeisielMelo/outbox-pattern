package com.social.likes.event;

import java.util.UUID;

/** Publicado em outbox.event.like. */
public record LikeRemovedEvent(UUID postId, String userId) {
}
