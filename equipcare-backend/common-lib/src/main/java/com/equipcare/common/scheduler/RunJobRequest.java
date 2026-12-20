package com.equipcare.common.scheduler;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /scheduler/run: which job to start now. */
@Getter
@Setter
@NoArgsConstructor
public class RunJobRequest {

    @NotBlank(message = "Please choose a job")
    private String jobName;
}
