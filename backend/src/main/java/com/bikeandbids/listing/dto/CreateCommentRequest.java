package com.bikeandbids.listing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        Long parentId,

        @NotBlank(message = "Comment body is required")
        @Size(max = 2000)
        String body
) {
}
