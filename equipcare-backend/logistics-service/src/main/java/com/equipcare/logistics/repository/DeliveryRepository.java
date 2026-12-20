package com.equipcare.logistics.repository;

import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.enums.DeliveryStage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Database access for logistics.delivery. Lists are newest first. */
public interface DeliveryRepository extends JpaRepository<Delivery, String> {

    List<Delivery> findAllByOrderByDispatchedAtDescDeliveryIdDesc();

    List<Delivery> findByJobIdIn(Collection<String> jobIds);

    Optional<Delivery> findByJobId(String jobId);

    long countByStageNot(DeliveryStage stage);

    long countByStage(DeliveryStage stage);

    long countByDeliveredAtGreaterThanEqual(LocalDateTime from);

    /** Phase 7 (overdue-delivery job): deliveries not in this stage (= not delivered yet) that were expected before the cut-off time. */
    List<Delivery> findByStageNotAndExpectedArrivalAtBeforeOrderByExpectedArrivalAtAsc(DeliveryStage stage,
                                                                                        LocalDateTime cutoff);

    /**
     * Loads one delivery AND locks its row until the transaction ends, so two OTP checks (or a stage change
     * and an OTP check) on the same delivery never run at the same time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT delivery FROM Delivery delivery WHERE delivery.deliveryId = :deliveryId")
    Optional<Delivery> findByIdForUpdate(@Param("deliveryId") String deliveryId);

    @Query(value = "SELECT nextval('logistics.delivery_id_seq')", nativeQuery = true)
    long getNextDeliveryNumber();
}
