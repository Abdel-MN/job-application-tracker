package com.abdel.jobtracker.service;

import com.abdel.jobtracker.dto.ApplicationRequest;
import com.abdel.jobtracker.dto.ApplicationResponse;
import com.abdel.jobtracker.dto.StatsResponse;
import com.abdel.jobtracker.entity.ApplicationStatus;
import com.abdel.jobtracker.entity.JobApplication;
import com.abdel.jobtracker.exception.ApplicationNotFoundException;
import com.abdel.jobtracker.repository.JobApplicationRepository;
import com.abdel.jobtracker.repository.JobApplicationRepository.StatusCount;
import com.abdel.jobtracker.repository.UserRepository;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every operation is scoped to the owner, so another user's application is reported as not found. */
@Service
@Transactional(readOnly = true)
public class ApplicationService {

    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;

    public ApplicationService(JobApplicationRepository jobApplicationRepository, UserRepository userRepository) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ApplicationResponse create(Long userId, ApplicationRequest request) {
        JobApplication application = new JobApplication(
                userRepository.getReferenceById(userId),
                request.companyName(),
                request.position(),
                request.status(),
                request.appliedDate(),
                request.notes());
        return ApplicationResponse.from(jobApplicationRepository.save(application));
    }

    public ApplicationResponse get(Long userId, Long id) {
        return ApplicationResponse.from(findOwned(userId, id));
    }

    public Page<ApplicationResponse> list(Long userId, ApplicationStatus status, Pageable pageable) {
        Page<JobApplication> page = status == null
                ? jobApplicationRepository.findByUserId(userId, pageable)
                : jobApplicationRepository.findByUserIdAndStatus(userId, status, pageable);
        return page.map(ApplicationResponse::from);
    }

    @Transactional
    public ApplicationResponse update(Long userId, Long id, ApplicationRequest request) {
        JobApplication application = findOwned(userId, id);
        application.update(
                request.companyName(),
                request.position(),
                request.status(),
                request.appliedDate(),
                request.notes());
        return ApplicationResponse.from(application);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        jobApplicationRepository.delete(findOwned(userId, id));
    }

    public StatsResponse getStats(Long userId) {
        Map<ApplicationStatus, Long> byStatus = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            byStatus.put(status, 0L);
        }

        long total = 0;
        for (StatusCount row : jobApplicationRepository.countByStatus(userId)) {
            byStatus.put(row.getStatus(), row.getCount());
            total += row.getCount();
        }
        return new StatsResponse(total, byStatus);
    }

    private JobApplication findOwned(Long userId, Long id) {
        return jobApplicationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApplicationNotFoundException(id));
    }
}
