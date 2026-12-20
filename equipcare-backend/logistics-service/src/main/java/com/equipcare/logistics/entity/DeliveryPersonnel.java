package com.equipcare.logistics.entity;

import com.equipcare.logistics.enums.PersonnelStatus;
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

/** Table logistics.delivery_personnel: one driver and their vehicle. */
@Entity
@Table(name = "delivery_personnel")
@Getter
@Setter
@NoArgsConstructor
public class DeliveryPersonnel {

    @Id
    @Column(name = "personnel_id")
    private String personnelId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "phone", nullable = false)
    private String phone;

    @Column(name = "vehicle_number", nullable = false)
    private String vehicleNumber;

    @Column(name = "vehicle_type")
    private String vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PersonnelStatus status;

    /** The job the driver is on while BUSY, otherwise null. */
    @Column(name = "current_job_id")
    private String currentJobId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
