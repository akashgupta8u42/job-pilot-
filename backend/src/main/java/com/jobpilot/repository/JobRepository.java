package com.jobpilot.repository;

import com.jobpilot.model.Job;
import com.jobpilot.model.enums.EmploymentType;
import com.jobpilot.model.enums.WorkMode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<Job, UUID> {
    Optional<Job> findByIdAndUserId(UUID id, UUID userId);
    java.util.List<Job> findByUserIdOrderByCreatedAtDesc(UUID userId);

    @Query("SELECT j FROM Job j WHERE j.user.id = :userId " +
           "AND (CAST(:query AS string) IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', CAST(:query AS string), '%')) OR LOWER(j.company) LIKE LOWER(CONCAT('%', CAST(:query AS string), '%'))) " +
           "AND (:workMode IS NULL OR j.workMode = :workMode) " +
           "AND (:employmentType IS NULL OR j.employmentType = :employmentType)")
    Page<Job> searchJobs(
            @Param("userId") UUID userId,
            @Param("query") String query,
            @Param("workMode") WorkMode workMode,
            @Param("employmentType") EmploymentType employmentType,
            Pageable pageable
    );
}
