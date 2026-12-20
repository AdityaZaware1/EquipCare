package com.equipcare.org.repository;

import com.equipcare.org.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** Database access for org.role (and its permissions). */
public interface RoleRepository extends JpaRepository<Role, String> {

    /** Oldest first, so the built-in roles come first and new roles at the end. */
    List<Role> findAllByOrderByCreatedAtAscRoleIdAsc();

    boolean existsByRoleNameIgnoreCase(String roleName);

    /** Is the name used by ANOTHER role? (used when editing) */
    boolean existsByRoleNameIgnoreCaseAndRoleIdNot(String roleName, String roleId);

    @Query(value = "SELECT nextval('org.role_id_seq')", nativeQuery = true)
    long getNextRoleNumber();
}
