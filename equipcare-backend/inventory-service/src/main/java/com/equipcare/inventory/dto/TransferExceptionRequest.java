package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.TransferExceptionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/inventory/transfers/{transferId}/exception. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferExceptionRequest {

    @NotNull
    private TransferExceptionType exceptionType;

    @NotBlank
    @Size(max = 1000)
    private String reason;
}
