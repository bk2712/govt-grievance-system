package com.example.demo.service;

import com.example.demo.dto.grievance.GrievanceFilter;
import com.example.demo.entity.GrievanceDetails;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * JPA Specifications for grievance filtering. Each predicate is added only when the
 * corresponding filter field is non-null, so callers can pass a sparsely-populated
 * {@link GrievanceFilter} without worrying about empty-string handling.
 */
public final class GrievanceSpecifications {

    private GrievanceSpecifications() {}

    public static Specification<GrievanceDetails> withFilter(GrievanceFilter f) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (f.status() != null)             predicates.add(cb.equal(root.get("status"), f.status()));
            if (f.priority() != null)           predicates.add(cb.equal(root.get("priority"), f.priority()));
            if (f.departmentId() != null)       predicates.add(cb.equal(root.get("deptId"), f.departmentId()));
            if (f.assignedOfficerId() != null)  predicates.add(cb.equal(root.get("assignedOfficer").get("id"), f.assignedOfficerId()));
            if (f.from() != null)               predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), f.from()));
            if (f.to() != null)                 predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), f.to()));
            if (f.search() != null && !f.search().isBlank()) {
                String like = "%" + f.search().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
