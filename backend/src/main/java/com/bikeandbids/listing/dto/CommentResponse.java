package com.bikeandbids.listing.dto;

import com.bikeandbids.listing.model.ListingComment;
import java.time.Instant;

public record CommentResponse(
        Long id,
        Long listingId,
        Long authorId,
        String authorName,
        String authorRole,
        Long parentId,
        String body,
        Instant createdAt
) {
    public static CommentResponse from(ListingComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getListing().getId(),
                comment.getAuthor().getId(),
                comment.getAuthor().getFullName(),
                comment.getAuthor().getRole().name(),
                comment.getParent() != null ? comment.getParent().getId() : null,
                comment.getBody(),
                comment.getCreatedAt()
        );
    }
}
