package com.bikeandbids.vehiclehistory.repository;

import com.bikeandbids.vehiclehistory.model.ChallanRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChallanRecordRepository extends JpaRepository<ChallanRecord, Long> {

    List<ChallanRecord> findByVerificationIdOrderByIssuedAtDesc(Long verificationId);

    void deleteByVerificationId(Long verificationId);
}
