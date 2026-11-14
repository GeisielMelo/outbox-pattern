package com.social.likes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Chamada de PostLike porque "Like" colide com a palavra-chave LIKE do JPQL.
 * A escrita é feita por query nativa (PostLikeRepository) para ser idempotente.
 */
@Entity
@Table(name = "likes")
public class PostLike {

    @Id
    private UUID id;

    @Column(name = "post_id", nullable = false)
    private UUID postId;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PostLike() {
    }

    public UUID getId() { return id; }
    public UUID getPostId() { return postId; }
    public String getUserId() { return userId; }
    public Instant getCreatedAt() { return createdAt; }
}
