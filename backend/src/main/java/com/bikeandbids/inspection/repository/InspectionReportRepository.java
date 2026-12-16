package com.bikeandbids.inspection.repository;

import com.bikeandbids.inspection.model.InspectionReport;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InspectionReportRepository extends JpaRepository<InspectionReport, Long> {

    Optional<InspectionReport> findByBookingId(Long bookingId);
}
