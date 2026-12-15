package com.courseconnect.researchboard.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.courseconnect.researchboard.common.ApiException;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

	Optional<AppUser> findByFirebaseUid(String firebaseUid);

	List<AppUser> findByRole(Role role);

	List<AppUser> findByEmailInIgnoreCase(List<String> emails);

	/**
	 * Creates the row on first sign-in. ON CONFLICT makes two concurrent first
	 * requests from the same user safe: one inserts, the other is a no-op. It
	 * also no-ops if the email already belongs to a different Firebase account
	 * (the caller then finds no row for this uid and refuses the request).
	 */
	@Modifying
	@Query(value = """
			insert into app_user (id, firebase_uid, email, first_name, last_name)
			values (gen_random_uuid(), :uid, :email, :firstName, :lastName)
			on conflict do nothing
			""", nativeQuery = true)
	void insertIfAbsent(@Param("uid") String firebaseUid, @Param("email") String email,
			@Param("firstName") String firstName, @Param("lastName") String lastName);

	@Query("""
			select u from AppUser u
			where (:role is null or u.role = :role)
			  and (:q is null
			       or lower(u.email) like lower(concat('%', cast(:q as string), '%'))
			       or lower(concat(coalesce(u.firstName, ''), ' ', coalesce(u.lastName, '')))
			          like lower(concat('%', cast(:q as string), '%')))
			""")
	Page<AppUser> search(@Param("q") String q, @Param("role") Role role, Pageable pageable);

	default AppUser require(UUID id) {
		return findById(id).orElseThrow(() -> ApiException.notFound("User"));
	}
}
