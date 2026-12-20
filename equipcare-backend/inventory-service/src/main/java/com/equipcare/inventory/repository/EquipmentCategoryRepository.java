package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.EquipmentCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Database access for inventory.equipment_category.
 * Spring Data writes the SQL for us from the method names.
 */
public interface EquipmentCategoryRepository extends JpaRepository<EquipmentCategory, String> {

    List<EquipmentCategory> findAllByOrderByCategoryNameAsc();

    boolean existsByCategoryNameIgnoreCase(String categoryName);

    boolean existsByCategoryCode(String categoryCode);

    /** Same checks for an update: "is the name/code used by ANOTHER category?" */
    boolean existsByCategoryNameIgnoreCaseAndCategoryIdNot(String categoryName, String categoryId);

    boolean existsByCategoryCodeAndCategoryIdNot(String categoryCode, String categoryId);

    /** Next free category number from the database sequence (never "max + 1"). */
    @Query(value = "SELECT nextval('inventory.category_id_seq')", nativeQuery = true)
    long getNextCategoryNumber();
}
