package com.social.comments.repository;

import com.social.comments.model.KnownPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.UUID;

public interface KnownPostRepository extends JpaRepository<KnownPost, UUID> {

    @Modifying
    @Query(value = "insert into known_posts (post_id, created_at) values (:postId, :createdAt) on conflict do nothing",
            nativeQuery = true)
    int insertIfAbsent(UUID postId, Instant createdAt);
}
