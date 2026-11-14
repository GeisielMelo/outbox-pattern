package com.social.posts.mapper;

import com.social.posts.dto.CreatePostRequest;
import com.social.posts.dto.PostResponse;
import com.social.posts.event.PostCreatedEvent;
import com.social.posts.model.Post;

/** Conversões entre a entidade Post, os DTOs da API e o evento publicado. */
public final class PostMapper {

    private PostMapper() {
    }

    public static Post toEntity(CreatePostRequest request) {
        return new Post(request.author(), request.title(), request.content());
    }

    public static PostResponse toResponse(Post post) {
        return new PostResponse(post.getId(), post.getAuthor(), post.getTitle(), post.getContent(),
                post.getCommentCount(), post.getLikeCount(), post.getCreatedAt());
    }

    public static PostCreatedEvent toCreatedEvent(Post post) {
        return new PostCreatedEvent(post.getId(), post.getAuthor(), post.getTitle(), post.getCreatedAt());
    }
}
