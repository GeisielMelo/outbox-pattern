package com.social.likes.controller;

import com.social.likes.dto.LikeCountResponse;
import com.social.likes.service.LikeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/posts/{postId}/likes")
public class LikeController {

    private final LikeService likeService;

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    @PutMapping("/{userId}")
    public ResponseEntity<Void> like(@PathVariable UUID postId, @PathVariable String userId) {
        likeService.like(postId, userId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> unlike(@PathVariable UUID postId, @PathVariable String userId) {
        likeService.unlike(postId, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public LikeCountResponse count(@PathVariable UUID postId) {
        return likeService.count(postId);
    }
}
