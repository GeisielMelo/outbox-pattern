package com.social.likes.mapper;

import com.social.likes.dto.LikeCountResponse;
import com.social.likes.event.LikeAddedEvent;
import com.social.likes.event.LikeRemovedEvent;

import java.util.UUID;

/** Conversões para os DTOs da API e os eventos publicados. */
public final class LikeMapper {

    private LikeMapper() {
    }

    public static LikeCountResponse toCountResponse(UUID postId, long count) {
        return new LikeCountResponse(postId, count);
    }

    public static LikeAddedEvent toAddedEvent(UUID postId, String userId) {
        return new LikeAddedEvent(postId, userId);
    }

    public static LikeRemovedEvent toRemovedEvent(UUID postId, String userId) {
        return new LikeRemovedEvent(postId, userId);
    }
}
