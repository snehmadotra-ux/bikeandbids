package com.bikeandbids.inspection.repository;

import com.bikeandbids.inspection.model.MechanicProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MechanicProfileRepository extends JpaRepository<MechanicProfile, Long> {

    @EntityGraph(attributePaths = {"user"})
    Optional<MechanicProfile> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user"})
    List<MechanicProfile> findByAvailableTrueAndServiceCityIgnoreCaseOrderByRatingDesc(String serviceCity);

    @EntityGraph(attributePaths = {"user"})
    List<MechanicProfile> findByAvailableTrueOrderByRatingDesc();
}
