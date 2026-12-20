package com.equipcare.rental.repository;

import com.equipcare.rental.entity.RentalExtension;
import com.equipcare.rental.enums.ExtensionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Database access for rental.rental_extension. Lists are newest first. */
public interface RentalExtensionRepository extends JpaRepository<RentalExtension, String> {

    List<RentalExtension> findByRentalIdOrderByCreatedAtDescExtensionIdDesc(String rentalId);

    List<RentalExtension> findByRentalIdInOrderByCreatedAtDescExtensionIdDesc(Collection<String> rentalIds);

    List<RentalExtension> findByRentalIdAndStatus(String rentalId, ExtensionStatus status);

    long countByRenterIdAndStatus(String renterId, ExtensionStatus status);

    long countByHospitalIdAndStatus(String hospitalId, ExtensionStatus status);

    /** Loads one extension AND locks its row (a decision and a cancel can never both succeed). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT extension FROM RentalExtension extension WHERE extension.extensionId = :extensionId")
    Optional<RentalExtension> findByIdForUpdate(@Param("extensionId") String extensionId);

    @Query(value = "SELECT nextval('rental.extension_id_seq')", nativeQuery = true)
    long getNextExtensionNumber();
}
