package com.equipcare.rental.entity;

import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.RentalCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Table rental.catalog_item: one rentable device. The device itself (name, serial, readiness) lives in
 * inventory-service; this row keeps only the rental terms and the rental state.
 */
@Entity
@Table(name = "catalog_item")
@Getter
@Setter
@NoArgsConstructor
public class CatalogItem {

    @Id
    @Column(name = "catalog_item_id")
    private String catalogItemId;

    @Column(name = "asset_id", nullable = false, unique = true)
    private String assetId;

    /** Owner hospital, copied from the asset when the item is listed. */
    @Column(name = "hospital_id")
    private String hospitalId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rental_category", nullable = false)
    private RentalCategory rentalCategory;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "daily_rate", nullable = false)
    private BigDecimal dailyRate;

    @Column(name = "security_deposit", nullable = false)
    private BigDecimal securityDeposit;

    @Column(name = "min_rental_days", nullable = false)
    private int minRentalDays;

    @Column(name = "delivery_available", nullable = false)
    private boolean deliveryAvailable;

    @Column(name = "tag")
    private String tag;

    @Column(name = "description")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "catalog_status", nullable = false)
    private CatalogStatus catalogStatus;

    @Column(name = "published", nullable = false)
    private boolean published;

    /**
     * Optimistic lock: Hibernate adds "AND version = ?" to every UPDATE. If two people changed the same row
     * at the same time, the second save fails instead of silently overwriting the first one.
     */
    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
