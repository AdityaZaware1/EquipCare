package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.AssetHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Database access for inventory.asset_history.
 */
public interface AssetHistoryRepository extends JpaRepository<AssetHistory, String> {

    /** Newest first. The history id breaks ties when two events have the same time. */
    List<AssetHistory> findByAssetIdOrderByEventAtDescHistoryIdDesc(String assetId);

    @Query(value = "SELECT nextval('inventory.history_id_seq')", nativeQuery = true)
    long getNextHistoryNumber();
}
