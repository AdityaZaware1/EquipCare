package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.SupportCategory;
import com.equipcare.logistics.enums.SupportPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body of POST /api/logistics/support-tickets. deliveryId and rentalId are optional for Logistics;
 * a renter must give at least one of them (checked in SupportTicketService).
 */
@Getter
@Setter
@NoArgsConstructor
public class CreateSupportTicketRequest {

    private String deliveryId;

    private String rentalId;

    @NotNull(message = "Please choose a category")
    private SupportCategory category;

    @NotNull(message = "Please choose a priority")
    private SupportPriority priority;

    @NotBlank(message = "Please enter a subject")
    @Size(max = 150, message = "The subject can be at most 150 characters")
    private String subject;

    @NotBlank(message = "Please describe the problem")
    @Size(max = 1000, message = "The description can be at most 1000 characters")
    private String description;
}
