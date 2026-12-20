package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.PoolType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Database access for inventory.equipment_asset.
 */
public interface EquipmentAssetRepository extends JpaRepository<EquipmentAsset, String> {

    List<EquipmentAsset> findAllByOrderByAssetIdAsc();

    /** All assets at one hospital. */
    List<EquipmentAsset> findByCurrentHospitalIdOrderByAssetIdAsc(String hospitalId);

    /** All assets in the central warehouse (no hospital). */
    List<EquipmentAsset> findByCurrentHospitalIdIsNullOrderByAssetIdAsc();

    long countByModelModelId(String modelId);

    /** All units of one model (used to find eligible stock for a request). */
    List<EquipmentAsset> findByModelModelIdOrderByAssetIdAsc(String modelId);

    /**
     * Loads assets AND locks their rows until the transaction ends.
     * Why? If two Inventory Managers allocate the same asset at the same moment,
     * the second one waits, then sees the asset is already RESERVED.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT asset FROM EquipmentAsset asset WHERE asset.assetId IN :assetIds ORDER BY asset.assetId")
    List<EquipmentAsset> findAllByIdForUpdate(@Param("assetIds") List<String> assetIds);

    /** Phase 5: all assets of one pool (for example RENTAL_POOL), at every hospital and the central warehouse. */
    List<EquipmentAsset> findByPoolTypeOrderByAssetIdAsc(PoolType poolType);

    /** Phase 5: the assets of one pool at one hospital. */
    List<EquipmentAsset> findByPoolTypeAndCurrentHospitalIdOrderByAssetIdAsc(PoolType poolType, String hospitalId);

    long countByModelCategoryCategoryId(String categoryId);

    /** Serial numbers are unique without looking at upper/lower case. */
    boolean existsBySerialNumberIgnoreCase(String serialNumber);

    /** Next free asset number from the database sequence (one counter for all categories). */
    @Query(value = "SELECT nextval('inventory.asset_number_seq')", nativeQuery = true)
    long getNextAssetNumber();
}
