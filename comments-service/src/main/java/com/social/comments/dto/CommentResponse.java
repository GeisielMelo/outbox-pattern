package com.social.comments.dto;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(UUID id, UUID postId, String author, String content, Instant createdAt) {
}
