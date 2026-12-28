package com.abdel.jobtracker.dto;

import com.abdel.jobtracker.entity.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ApplicationRequest(
        @NotBlank @Size(max = 150) String companyName,
        @NotBlank @Size(max = 150) String position,
        @NotNull ApplicationStatus status,
        @NotNull LocalDate appliedDate,
        @Size(max = 2000) String notes) {
}
