package com.abdel.jobtracker.dto;

import com.abdel.jobtracker.entity.ApplicationStatus;
import com.abdel.jobtracker.entity.JobApplication;
import java.time.LocalDate;

public record ApplicationResponse(
        Long id,
        String companyName,
        String position,
        ApplicationStatus status,
        LocalDate appliedDate,
        String notes) {

    public static ApplicationResponse from(JobApplication application) {
        return new ApplicationResponse(
                application.getId(),
                application.getCompanyName(),
                application.getPosition(),
                application.getStatus(),
                application.getAppliedDate(),
                application.getNotes());
    }
}
