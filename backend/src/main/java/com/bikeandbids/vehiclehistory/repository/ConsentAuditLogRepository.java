package com.bikeandbids.vehiclehistory.repository;

import com.bikeandbids.vehiclehistory.model.ConsentAuditLog;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentAuditLogRepository extends JpaRepository<ConsentAuditLog, Long> {

    @EntityGraph(attributePaths = {"listing", "listing.seller", "user"})
    Optional<ConsentAuditLog> findByOauthStateAndRevokedFalse(String oauthState);

    List<ConsentAuditLog> findByListingIdAndRevokedFalse(Long listingId);
}
