package com.equipcare.auth.repository;

import com.equipcare.auth.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * Database access for auth.app_user.
 * Spring Data writes the SQL for us from the method names.
 */
public interface AppUserRepository extends JpaRepository<AppUser, String> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    /** All users, ordered by id (EMP-001, EMP-002 ...). */
    List<AppUser> findAllByOrderByUserIdAsc();

    /** All users except one role (used to hide renters from the employee list). */
    List<AppUser> findByRoleIdNotOrderByUserIdAsc(String roleId);

    /** Next free employee number from the database sequence (never "max + 1"). */
    @Query(value = "SELECT nextval('auth.employee_id_seq')", nativeQuery = true)
    long getNextEmployeeNumber();

    /** Next free renter number from the database sequence. */
    @Query(value = "SELECT nextval('auth.renter_id_seq')", nativeQuery = true)
    long getNextRenterNumber();
}
