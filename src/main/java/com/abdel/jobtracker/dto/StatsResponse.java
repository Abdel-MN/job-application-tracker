package com.abdel.jobtracker.dto;

import com.abdel.jobtracker.entity.ApplicationStatus;
import java.util.Map;

public record StatsResponse(long total, Map<ApplicationStatus, Long> byStatus) {
}
