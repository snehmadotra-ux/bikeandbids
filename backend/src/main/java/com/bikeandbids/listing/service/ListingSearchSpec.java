package com.bikeandbids.listing.service;

import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ListingSearchSpec {

    private ListingSearchSpec() {
    }

    public static Specification<BikeListing> filter(
            ListingStatus status,
            SaleType saleType,
            String city,
            String brand,
            Integer minCc,
            Integer maxCc,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String query
    ) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            ListingStatus effectiveStatus = status != null ? status : ListingStatus.LIVE;
            predicates.add(cb.equal(root.get("status"), effectiveStatus));

            if (saleType != null) {
                predicates.add(cb.equal(root.get("saleType"), saleType));
            }
            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase(Locale.ROOT)));
            }
            if (brand != null && !brand.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("brand")), brand.trim().toLowerCase(Locale.ROOT)));
            }
            if (minCc != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("displacementCc"), minCc));
            }
            if (maxCc != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("displacementCc"), maxCc));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("askingPrice"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("askingPrice"), maxPrice));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("brand")), pattern),
                        cb.like(cb.lower(root.get("model")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("variant"), "")), pattern)
                ));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
