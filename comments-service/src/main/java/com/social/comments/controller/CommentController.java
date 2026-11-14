package com.social.comments.controller;

import com.social.comments.dto.CommentResponse;
import com.social.comments.dto.CreateCommentRequest;
import com.social.comments.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping("/posts/{postId}/comments")
    public ResponseEntity<CommentResponse> create(@PathVariable UUID postId,
                                                  @Valid @RequestBody CreateCommentRequest request) {
        CommentResponse comment = commentService.create(postId, request);
        return ResponseEntity.created(URI.create("/comments/" + comment.id())).body(comment);
    }

    @GetMapping("/posts/{postId}/comments")
    public List<CommentResponse> findByPost(@PathVariable UUID postId) {
        return commentService.findByPost(postId);
    }

    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> delete(@PathVariable UUID commentId) {
        commentService.delete(commentId);
        return ResponseEntity.noContent().build();
    }
}
