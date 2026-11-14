package com.social.posts.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(
        @NotBlank @Size(max = 100) String author,
        @NotBlank @Size(max = 200) String title,
        @NotBlank String content) {
}
