package com.equipcare.org.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Table org.system_setting: the platform policies. Always exactly one row (setting_id = 1). */
@Entity
@Table(name = "system_setting")
@Getter
@Setter
@NoArgsConstructor
public class SystemSetting {

    @Id
    @Column(name = "setting_id")
    private Integer settingId;

    @Column(name = "organization_name", nullable = false)
    private String organizationName;

    @Column(name = "ownership_model", nullable = false)
    private String ownershipModel;

    @Column(name = "external_rental_enabled", nullable = false)
    private Boolean externalRentalEnabled;

    @Column(name = "auto_return_on_transfer", nullable = false)
    private Boolean autoReturnOnTransfer;

    @Column(name = "calibration_warning_days", nullable = false)
    private Integer calibrationWarningDays;

    @Column(name = "pool_ratio_fixed_reserve", nullable = false)
    private Integer poolRatioFixedReserve;

    @Column(name = "pool_ratio_internal_sharing", nullable = false)
    private Integer poolRatioInternalSharing;

    @Column(name = "pool_ratio_rental", nullable = false)
    private Integer poolRatioRental;

    @Column(name = "cost_allocation_policy", nullable = false)
    private String costAllocationPolicy;

    @Column(name = "central_storage_name", nullable = false)
    private String centralStorageName;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** User id of the admin who last changed the settings. */
    @Column(name = "updated_by")
    private String updatedBy;
}
