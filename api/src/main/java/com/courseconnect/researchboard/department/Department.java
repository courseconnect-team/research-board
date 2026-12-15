package com.courseconnect.researchboard.department;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Reference data seeded by Flyway; read-only from the API. */
@Entity
@Table(name = "department")
public class Department {

	@Id
	private String id;

	@Column(nullable = false)
	private String code;

	@Column(name = "full_name", nullable = false)
	private String fullName;

	protected Department() {
	}

	public String getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getFullName() {
		return fullName;
	}
}
