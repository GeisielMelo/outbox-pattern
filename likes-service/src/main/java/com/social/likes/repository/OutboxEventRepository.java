package com.social.likes.repository;

import com.social.likes.model.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    @Modifying
    @Query("delete from OutboxEvent e where e.createdAt < :limit")
    int deleteOlderThan(Instant limit);
}
