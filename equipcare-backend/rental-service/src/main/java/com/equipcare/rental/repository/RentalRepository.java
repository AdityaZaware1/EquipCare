package com.equipcare.rental.repository;

import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.enums.RentalStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Database access for rental.rental. Lists are newest first. */
public interface RentalRepository extends JpaRepository<Rental, String> {

    List<Rental> findAllByOrderByCreatedAtDescRentalIdDesc();

    List<Rental> findByRenterIdOrderByCreatedAtDescRentalIdDesc(String renterId);

    List<Rental> findByHospitalIdOrderByCreatedAtDescRentalIdDesc(String hospitalId);

    Optional<Rental> findByRequestId(String requestId);

    List<Rental> findByRequestIdIn(Collection<String> requestIds);

    long countByRenterIdAndStatusIn(String renterId, Collection<RentalStatus> statuses);

    long countByHospitalIdAndStatus(String hospitalId, RentalStatus status);

    long countByHospitalIdAndStatusIn(String hospitalId, Collection<RentalStatus> statuses);

    /**
     * Loads one rental AND locks its row until the transaction ends, so two status changes on the same
     * rental (for example a return request and a recall) never run at the same time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT rental FROM Rental rental WHERE rental.rentalId = :rentalId")
    Optional<Rental> findByIdForUpdate(@Param("rentalId") String rentalId);

    /** Phase 7 (due reminder): rentals in one status ending between two dates that were not reminded yet. */
    List<Rental> findByStatusAndEndDateBetweenAndDueReminderSentAtIsNullOrderByRentalIdAsc(
            RentalStatus status, LocalDate fromDate, LocalDate toDate);

    /** Phase 7 (auto-return): rentals in one status whose end date is before the given day. */
    List<Rental> findByStatusAndEndDateBeforeOrderByRentalIdAsc(RentalStatus status, LocalDate date);

    @Query(value = "SELECT nextval('rental.rental_id_seq')", nativeQuery = true)
    long getNextRentalNumber();
}
