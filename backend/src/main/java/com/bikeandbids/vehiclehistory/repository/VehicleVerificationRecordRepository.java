package com.bikeandbids.vehiclehistory.repository;

import com.bikeandbids.vehiclehistory.model.VehicleVerificationRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleVerificationRecordRepository extends JpaRepository<VehicleVerificationRecord, Long> {

    Optional<VehicleVerificationRecord> findByListingId(Long listingId);

    List<VehicleVerificationRecord> findByListingIdIn(List<Long> listingIds);
}
