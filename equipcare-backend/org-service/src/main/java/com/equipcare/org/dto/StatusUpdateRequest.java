package com.equipcare.org.dto;

import com.equipcare.org.enums.ActiveStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of PATCH .../status, for example { "status": "INACTIVE" }. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StatusUpdateRequest {

    @NotNull
    private ActiveStatus status;
}
