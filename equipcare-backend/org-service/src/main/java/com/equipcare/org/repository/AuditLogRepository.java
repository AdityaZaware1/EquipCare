package com.equipcare.org.repository;

import com.equipcare.org.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Database access for org.audit_log. Every list is newest first.
 * One method per filter combination keeps each query simple to read.
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, String> {

    List<AuditLog> findAllByOrderByCreatedAtDescAuditIdDesc();

    List<AuditLog> findByActionOrderByCreatedAtDescAuditIdDesc(String action);

    List<AuditLog> findByEntityTypeOrderByCreatedAtDescAuditIdDesc(String entityType);

    List<AuditLog> findByActionAndEntityTypeOrderByCreatedAtDescAuditIdDesc(String action, String entityType);

    @Query(value = "SELECT nextval('org.audit_id_seq')", nativeQuery = true)
    long getNextAuditNumber();
}
