package com.social.likes.repository;

import com.social.likes.model.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface PostLikeRepository extends JpaRepository<PostLike, UUID> {

    long countByPostId(UUID postId);

    /** Retorna 1 se o like foi criado, 0 se já existia. Seguro contra requisições simultâneas. */
    @Modifying
    @Query(value = """
            insert into likes (id, post_id, user_id, created_at)
            values (gen_random_uuid(), :postId, :userId, now())
            on conflict (post_id, user_id) do nothing
            """, nativeQuery = true)
    int insertIfAbsent(UUID postId, String userId);

    /** Retorna 1 se o like foi removido, 0 se não existia. */
    @Modifying
    @Query("delete from PostLike l where l.postId = :postId and l.userId = :userId")
    int deleteByPostIdAndUserId(UUID postId, String userId);
}
