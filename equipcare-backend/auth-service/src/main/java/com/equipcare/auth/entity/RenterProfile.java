package com.equipcare.auth.entity;

import com.equipcare.auth.enums.KycStatus;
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
 * Table auth.renter_profile: extra details of an external renter.
 * The id is the same as the renter's AppUser id (one profile per renter).
 */
@Entity
@Table(name = "renter_profile")
@Getter
@Setter
@NoArgsConstructor
public class RenterProfile {

    @Id
    @Column(name = "user_id")
    private String userId;

    @Column(name = "organization_name", nullable = false)
    private String organizationName;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "alternate_phone")
    private String alternatePhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "kyc_status", nullable = false)
    private KycStatus kycStatus;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** Phase 5: for example "Clinic", "Nursing Home" (free text, shown on the renter profile page). */
    @Column(name = "organization_type")
    private String organizationType;

    @Column(name = "city")
    private String city;

    /** Phase 5: last time the renter changed the profile (null = never). */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
