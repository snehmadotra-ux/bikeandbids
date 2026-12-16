package com.bikeandbids.inspection.repository;

import com.bikeandbids.inspection.model.InspectionChecklistTemplate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InspectionChecklistTemplateRepository extends JpaRepository<InspectionChecklistTemplate, Long> {

    List<InspectionChecklistTemplate> findAllByOrderBySortOrderAsc();
}
