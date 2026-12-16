package com.bikeandbids.inspection.repository;

import com.bikeandbids.inspection.model.InspectionItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InspectionItemRepository extends JpaRepository<InspectionItem, Long> {

    List<InspectionItem> findByReportIdOrderByIdAsc(Long reportId);
}
