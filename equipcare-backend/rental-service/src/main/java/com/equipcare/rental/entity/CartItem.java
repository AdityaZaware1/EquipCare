package com.equipcare.rental.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Table rental.cart_item: one catalog item in one renter's cart. */
@Entity
@Table(name = "cart_item")
@Getter
@Setter
@NoArgsConstructor
public class CartItem {

    /** BIGSERIAL: the database picks the number. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cart_item_id")
    private Long cartItemId;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "catalog_item_id", nullable = false)
    private String catalogItemId;

    @Column(name = "added_at", nullable = false)
    private LocalDateTime addedAt;
}
