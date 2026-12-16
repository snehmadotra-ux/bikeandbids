package com.bikeandbids.vehiclehistory.repository;

import com.bikeandbids.vehiclehistory.model.VerificationAccessLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationAccessLogRepository extends JpaRepository<VerificationAccessLog, Long> {

    List<VerificationAccessLog> findByBookingIdOrderByAccessedAtDesc(Long bookingId);
}
