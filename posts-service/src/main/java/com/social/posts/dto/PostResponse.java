package com.social.posts.dto;

import java.time.Instant;
import java.util.UUID;

public record PostResponse(
        UUID id,
        String author,
        String title,
        String content,
        long commentCount,
        long likeCount,
        Instant createdAt) {
}
