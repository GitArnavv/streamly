package com.anandarnav.streamly.dto;

public record LikeResponse(
        long likeCount,
        boolean likedByMe
) {
}