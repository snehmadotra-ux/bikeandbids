package com.bikeandbids.listing.repository;

import com.bikeandbids.listing.model.ListingMedia;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ListingMediaRepository extends JpaRepository<ListingMedia, Long> {

    List<ListingMedia> findByListingIdOrderBySortOrderAscIdAsc(Long listingId);
}
