package com.bikeandbids.listing.repository;

import com.bikeandbids.listing.model.BikeListing;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BikeListingRepository extends JpaRepository<BikeListing, Long>, JpaSpecificationExecutor<BikeListing> {

    List<BikeListing> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
}
