package com.equipcare.logistics.repository;

import com.equipcare.logistics.entity.DeliveryPersonnel;
import com.equipcare.logistics.enums.PersonnelStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Database access for logistics.delivery_personnel. */
public interface DeliveryPersonnelRepository extends JpaRepository<DeliveryPersonnel, String> {

    List<DeliveryPersonnel> findAllByOrderByPersonnelIdAsc();

    long countByStatus(PersonnelStatus status);

    /**
     * Loads one driver AND locks the row until the transaction ends, so two logistics users can never
     * give the same driver two jobs at the same moment (the second one waits, then sees BUSY).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT person FROM DeliveryPersonnel person WHERE person.personnelId = :personnelId")
    Optional<DeliveryPersonnel> findByIdForUpdate(@Param("personnelId") String personnelId);

    @Query(value = "SELECT nextval('logistics.personnel_id_seq')", nativeQuery = true)
    long getNextPersonnelNumber();
}
