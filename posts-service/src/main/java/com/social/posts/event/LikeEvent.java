package com.social.posts.event;

import java.util.UUID;

/** Consumido de outbox.event.like (LikeAdded e LikeRemoved). */
public record LikeEvent(UUID postId, String userId) {
}
