package com.bikeandbids.listing.repository;

import com.bikeandbids.listing.model.ListingComment;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ListingCommentRepository extends JpaRepository<ListingComment, Long> {

    @EntityGraph(attributePaths = {"author", "parent"})
    List<ListingComment> findByListingIdOrderByCreatedAtAsc(Long listingId);
}
