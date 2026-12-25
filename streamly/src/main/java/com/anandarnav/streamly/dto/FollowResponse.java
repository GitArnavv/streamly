package com.anandarnav.streamly.dto;

public record FollowResponse(
        long followerCount,
        boolean followedByMe
) {
}
