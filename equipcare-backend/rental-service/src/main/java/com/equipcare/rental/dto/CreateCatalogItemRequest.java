package com.equipcare.rental.dto;

import com.equipcare.rental.enums.RentalCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Body of POST /api/rental/catalog: a Hospital Manager lists one rental-pool asset of their hospital. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCatalogItemRequest {

    @NotBlank
    @Size(max = 30)
    private String assetId;

    @NotNull
    private RentalCategory rentalCategory;

    @NotBlank
    @Size(max = 150)
    private String displayName;

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    private BigDecimal dailyRate;

    @NotNull
    @DecimalMin(value = "0")
    private BigDecimal securityDeposit;

    @NotNull
    @Min(1)
    private Integer minRentalDays;

    /** Optional: empty = true (delivery offered). */
    private Boolean deliveryAvailable;

    @Size(max = 80)
    private String tag;

    @Size(max = 1000)
    private String description;
}
