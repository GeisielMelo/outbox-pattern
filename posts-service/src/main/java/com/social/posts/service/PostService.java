package com.social.posts.service;

import com.social.posts.dto.CreatePostRequest;
import com.social.posts.dto.PostResponse;
import com.social.posts.event.EventTypes;
import com.social.posts.exception.ResourceNotFoundException;
import com.social.posts.mapper.PostMapper;
import com.social.posts.model.Post;
import com.social.posts.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final OutboxService outboxService;

    public PostService(PostRepository postRepository, OutboxService outboxService) {
        this.postRepository = postRepository;
        this.outboxService = outboxService;
    }

    /** Post e evento PostCreated gravados no mesmo commit. */
    @Transactional
    public PostResponse create(CreatePostRequest request) {
        Post post = postRepository.save(PostMapper.toEntity(request));
        outboxService.saveEvent(EventTypes.POST_AGGREGATE, post.getId().toString(),
                EventTypes.POST_CREATED, PostMapper.toCreatedEvent(post));
        return PostMapper.toResponse(post);
    }

    @Transactional(readOnly = true)
    public PostResponse findById(UUID id) {
        return postRepository.findById(id)
                .map(PostMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Post não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<PostResponse> findAll() {
        return postRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(PostMapper::toResponse)
                .toList();
    }
}
