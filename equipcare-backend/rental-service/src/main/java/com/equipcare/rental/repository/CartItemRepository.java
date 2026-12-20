package com.equipcare.rental.repository;

import com.equipcare.rental.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Database access for rental.cart_item. */
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUserIdOrderByAddedAtAscCartItemIdAsc(String userId);

    boolean existsByUserIdAndCatalogItemId(String userId, String catalogItemId);

    long countByUserId(String userId);

    void deleteByUserIdAndCatalogItemId(String userId, String catalogItemId);
}
