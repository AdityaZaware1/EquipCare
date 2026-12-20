package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.AssetEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Table inventory.asset_history: one line in the life story of an asset
 * (registered, reclassified, marked in use, retired ...). Rows are only added, never changed.
 */
@Entity
@Table(name = "asset_history")
@Getter
@Setter
@NoArgsConstructor
public class AssetHistory {

    @Id
    @Column(name = "history_id")
    private String historyId;

    @Column(name = "asset_id", nullable = false)
    private String assetId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private AssetEventType eventType;

    @Column(name = "from_hospital_id")
    private String fromHospitalId;

    @Column(name = "to_hospital_id")
    private String toHospitalId;

    @Column(name = "reference_id")
    private String referenceId;

    @Column(name = "notes")
    private String notes;

    @Column(name = "performed_by")
    private String performedBy;

    @Column(name = "event_at", nullable = false)
    private LocalDateTime eventAt;
}
