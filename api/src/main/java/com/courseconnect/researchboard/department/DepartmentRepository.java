package com.courseconnect.researchboard.department;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.courseconnect.researchboard.common.ApiException;

public interface DepartmentRepository extends JpaRepository<Department, String> {

	List<Department> findAllByOrderByCodeAsc();

	/** Resolves a department id from a request, or fails with 400. */
	default Department require(String id) {
		return findById(id).orElseThrow(() -> ApiException.badRequest("unknown-department",
				"Unknown department: " + id));
	}
}
