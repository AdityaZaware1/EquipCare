package com.equipcare.logistics.repository;

import com.equipcare.logistics.entity.SupportTicket;
import com.equipcare.logistics.enums.SupportPriority;
import com.equipcare.logistics.enums.SupportSource;
import com.equipcare.logistics.enums.SupportStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Database access for logistics.support_ticket. Lists are newest first. */
public interface SupportTicketRepository extends JpaRepository<SupportTicket, String> {

    List<SupportTicket> findAllByOrderByCreatedAtDescTicketIdDesc();

    /** The tickets about one renter's deliveries and rentals (what a renter may see). */
    List<SupportTicket> findByRenterIdOrderByCreatedAtDescTicketIdDesc(String renterId);

    /** Used by the overdue-delivery job: "did the system already raise a ticket for this delivery?" */
    boolean existsByDeliveryIdAndSource(String deliveryId, SupportSource source);

    long countByStatus(SupportStatus status);

    long countByStatusIn(Collection<SupportStatus> statuses);

    long countByPriorityAndStatusIn(SupportPriority priority, Collection<SupportStatus> statuses);

    /** Loads one ticket AND locks its row, so two logistics users can never start / resolve it at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ticket FROM SupportTicket ticket WHERE ticket.ticketId = :ticketId")
    Optional<SupportTicket> findByIdForUpdate(@Param("ticketId") String ticketId);

    @Query(value = "SELECT nextval('logistics.support_ticket_id_seq')", nativeQuery = true)
    long getNextTicketNumber();
}
