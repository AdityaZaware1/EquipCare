package com.equipcare.rental.repository;

import com.equipcare.rental.entity.CatalogItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Database access for rental.catalog_item. */
public interface CatalogItemRepository extends JpaRepository<CatalogItem, String> {

    List<CatalogItem> findAllByOrderByCatalogItemIdAsc();

    List<CatalogItem> findByHospitalIdOrderByCatalogItemIdAsc(String hospitalId);

    boolean existsByAssetId(String assetId);

    /**
     * Loads one catalog item AND locks its row until the transaction ends (SELECT ... FOR UPDATE).
     * Why? If two renters submit a request for the same device at the same moment, the second one
     * waits, then sees the item is already RESERVED and gets a clear 400.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT item FROM CatalogItem item WHERE item.catalogItemId = :catalogItemId")
    Optional<CatalogItem> findByIdForUpdate(@Param("catalogItemId") String catalogItemId);

    @Query(value = "SELECT nextval('rental.catalog_item_id_seq')", nativeQuery = true)
    long getNextCatalogItemNumber();
}
