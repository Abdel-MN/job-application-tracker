package com.abdel.jobtracker.repository;

import com.abdel.jobtracker.entity.ApplicationStatus;
import com.abdel.jobtracker.entity.JobApplication;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    Optional<JobApplication> findByIdAndUserId(Long id, Long userId);

    Page<JobApplication> findByUserId(Long userId, Pageable pageable);

    Page<JobApplication> findByUserIdAndStatus(Long userId, ApplicationStatus status, Pageable pageable);

    @Query("""
            select a.status as status, count(a) as count
            from JobApplication a
            where a.user.id = :userId
            group by a.status
            """)
    List<StatusCount> countByStatus(Long userId);

    interface StatusCount {

        ApplicationStatus getStatus();

        long getCount();
    }
}
