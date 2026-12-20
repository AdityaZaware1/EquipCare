package com.equipcare.maintenance.repository;

import com.equipcare.maintenance.entity.MaintenanceTicket;
import com.equipcare.maintenance.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Database access for maintenance.maintenance_ticket. Lists are newest first. */
public interface MaintenanceTicketRepository extends JpaRepository<MaintenanceTicket, String> {

    List<MaintenanceTicket> findAllByOrderByCreatedAtDescTicketIdDesc();

    /** Open or in-progress tickets of one asset (used to stop duplicate tickets). */
    List<MaintenanceTicket> findByAssetIdAndStatusIn(String assetId, List<TicketStatus> statuses);

    long countByStatus(TicketStatus status);

    long countByStatusAndCompletedAtGreaterThanEqual(TicketStatus status, LocalDateTime from);

    @Query(value = "SELECT nextval('maintenance.ticket_id_seq')", nativeQuery = true)
    long getNextTicketNumber();

    @Query(value = "SELECT nextval('maintenance.maintenance_certificate_seq')", nativeQuery = true)
    long getNextCertificateNumber();
}
