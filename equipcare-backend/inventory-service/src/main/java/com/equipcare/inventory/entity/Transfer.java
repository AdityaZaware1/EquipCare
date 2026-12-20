package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.ReceivingCondition;
import com.equipcare.inventory.enums.TransferExceptionType;
import com.equipcare.inventory.enums.TransferStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Table inventory.transfer: the physical move of one allocation, done by the logistics team.
 * Its assets are the allocation's assets (transfer.getAllocation().getAssets()).
 */
@Entity
@Table(name = "transfer")
@Getter
@Setter
@NoArgsConstructor
public class Transfer {

    @Id
    @Column(name = "transfer_id")
    private String transferId;

    @OneToOne
    @JoinColumn(name = "allocation_id", nullable = false, unique = true)
    private Allocation allocation;

    /** Null = central warehouse. */
    @Column(name = "source_hospital_id")
    private String sourceHospitalId;

    @Column(name = "destination_hospital_id", nullable = false)
    private String destinationHospitalId;

    @Column(name = "logistics_user_id")
    private String logisticsUserId;

    @Column(name = "vehicle_details")
    private String vehicleDetails;

    @Column(name = "pickup_date")
    private LocalDate pickupDate;

    @Column(name = "dispatched_at")
    private LocalDateTime dispatchedAt;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_condition")
    private ReceivingCondition deliveryCondition;

    @Column(name = "transport_cost")
    private BigDecimal transportCost;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @Column(name = "received_by")
    private String receivedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "receiving_condition")
    private ReceivingCondition receivingCondition;

    @Column(name = "receipt_notes")
    private String receiptNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "exception_type")
    private TransferExceptionType exceptionType;

    @Column(name = "exception_reason")
    private String exceptionReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TransferStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
