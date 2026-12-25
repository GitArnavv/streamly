package com.anandarnav.streamly.dto;

import java.util.List;

public record StoryGroupResponse(
        Long userId,
        String username,
        List<StoryResponse> stories
) {
}
