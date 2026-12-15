package com.courseconnect.researchboard.application;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

	boolean existsByListingIdAndApplicantId(UUID listingId, UUID applicantId);

	interface ListingCount {
		UUID getListingId();

		long getCount();
	}

	/** Application counts for a page of listings, in one query. */
	@Query("""
			select a.listing.id as listingId, count(a) as count
			from Application a where a.listing.id in :listingIds
			group by a.listing.id
			""")
	List<ListingCount> countByListingIds(@Param("listingIds") Collection<UUID> listingIds);

	/** The caller's applications among a page of listings, in one query. */
	@Query("select a from Application a where a.applicant.id = :applicantId and a.listing.id in :listingIds")
	List<Application> findMine(@Param("applicantId") UUID applicantId,
			@Param("listingIds") Collection<UUID> listingIds);

	@EntityGraph(attributePaths = { "applicant" })
	List<Application> findByListingIdOrderBySubmittedAtAsc(UUID listingId);

	@EntityGraph(attributePaths = { "listing" })
	List<Application> findByApplicantIdOrderBySubmittedAtDesc(UUID applicantId);
}
