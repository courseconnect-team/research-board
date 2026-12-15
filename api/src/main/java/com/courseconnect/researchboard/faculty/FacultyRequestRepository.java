package com.courseconnect.researchboard.faculty;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyRequestRepository extends JpaRepository<FacultyRequest, UUID> {

	boolean existsByUserIdAndStatus(UUID userId, FacultyRequest.Status status);

	@EntityGraph(attributePaths = { "user", "department" })
	Optional<FacultyRequest> findFirstByUserIdOrderByCreatedAtDesc(UUID userId);

	@EntityGraph(attributePaths = { "user", "department", "reviewedBy" })
	Page<FacultyRequest> findByStatus(FacultyRequest.Status status, Pageable pageable);

	long countByStatus(FacultyRequest.Status status);
}
