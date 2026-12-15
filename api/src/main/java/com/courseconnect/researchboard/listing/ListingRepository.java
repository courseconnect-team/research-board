package com.courseconnect.researchboard.listing;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.courseconnect.researchboard.common.ApiException;

import jakarta.persistence.criteria.Join;

public interface ListingRepository extends JpaRepository<Listing, UUID>, JpaSpecificationExecutor<Listing> {

	default Optional<Listing> findActive(UUID id) {
		return findById(id).filter(l -> !l.isDeleted());
	}

	default Listing requireActive(UUID id) {
		return findActive(id).orElseThrow(() -> ApiException.notFound("Listing"));
	}

	/** Filters for GET /listings; every argument is optional. */
	static Specification<Listing> search(String departmentId, String level, String term, String q,
			UUID managedBy) {
		return (root, query, cb) -> {
			var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
			predicates.add(cb.isNull(root.get("deletedAt")));
			if (departmentId != null) {
				predicates.add(cb.equal(root.get("department").get("id"), departmentId));
			}
			if ((level != null || term != null) && query != null) {
				query.distinct(true); // collection joins would repeat rows
			}
			if (level != null) {
				Join<Listing, String> levels = root.join("studentLevels");
				predicates.add(cb.equal(levels, level));
			}
			if (term != null) {
				Join<Listing, String> terms = root.join("terms");
				predicates.add(cb.equal(terms, term));
			}
			if (managedBy != null) {
				// Owner, or listed as co-faculty (a subquery, so no duplicate rows).
				var sub = query.subquery(Integer.class);
				var other = sub.from(Listing.class);
				var member = other.join("facultyMembers");
				sub.select(cb.literal(1))
					.where(cb.equal(other, root), cb.equal(member.get("id"), managedBy));
				predicates.add(cb.or(cb.equal(root.get("owner").get("id"), managedBy), cb.exists(sub)));
			}
			if (q != null) {
				String pattern = "%" + q.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
						+ "%";
				predicates.add(cb.or(cb.like(cb.lower(root.get("title")), pattern, '\\'),
						cb.like(cb.lower(root.get("description")), pattern, '\\')));
			}
			return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
		};
	}
}
