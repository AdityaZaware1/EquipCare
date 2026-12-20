package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.EquipmentModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Database access for inventory.equipment_model.
 */
public interface EquipmentModelRepository extends JpaRepository<EquipmentModel, String> {

    List<EquipmentModel> findAllByOrderByModelIdAsc();

    List<EquipmentModel> findByCategoryCategoryIdOrderByModelIdAsc(String categoryId);

    long countByCategoryCategoryId(String categoryId);

    boolean existsByManufacturerIgnoreCaseAndModelNumberIgnoreCase(String manufacturer, String modelNumber);

    /** Same check for an update: "is this manufacturer + model number used by ANOTHER model?" */
    boolean existsByManufacturerIgnoreCaseAndModelNumberIgnoreCaseAndModelIdNot(String manufacturer,
                                                                                 String modelNumber,
                                                                                 String modelId);

    @Query(value = "SELECT nextval('inventory.model_id_seq')", nativeQuery = true)
    long getNextModelNumber();
}
