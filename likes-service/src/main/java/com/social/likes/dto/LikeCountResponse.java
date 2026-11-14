package com.social.likes.dto;

import java.util.UUID;

public record LikeCountResponse(UUID postId, long likes) {
}
