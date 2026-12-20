package com.equipcare.rental.entity;

import com.equipcare.rental.enums.RecallUrgency;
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

/** Table rental.recall: the owning Hospital Manager calls a rented device back early (always with a return). */
@Entity
@Table(name = "recall")
@Getter
@Setter
@NoArgsConstructor
public class Recall {

    @Id
    @Column(name = "recall_id")
    private String recallId;

    @Column(name = "rental_id", nullable = false)
    private String rentalId;

    @Column(name = "return_id", nullable = false)
    private String returnId;

    @Column(name = "hospital_id")
    private String hospitalId;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "urgency", nullable = false)
    private RecallUrgency urgency;

    @Column(name = "notes")
    private String notes;

    @Column(name = "recalled_by", nullable = false)
    private String recalledBy;

    @Column(name = "recalled_at", nullable = false)
    private LocalDateTime recalledAt;
}
