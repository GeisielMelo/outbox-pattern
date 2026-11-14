package com.social.comments.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Réplica local (somente IDs) dos posts existentes, alimentada pelo evento PostCreated.
 * Permite validar o postId sem chamada síncrona ao posts-service.
 */
@Entity
@Table(name = "known_posts")
public class KnownPost {

    @Id
    @Column(name = "post_id")
    private UUID postId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected KnownPost() {
    }

    public UUID getPostId() { return postId; }
    public Instant getCreatedAt() { return createdAt; }
}
