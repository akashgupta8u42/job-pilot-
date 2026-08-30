package com.jobpilot.repository;

import com.jobpilot.model.Application;
import com.jobpilot.model.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, UUID> {
    Optional<Application> findByIdAndUserId(UUID id, UUID userId);
    List<Application> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<Application> findByUserIdAndStatus(UUID userId, ApplicationStatus status);
    Page<Application> findByUserIdAndStatus(UUID userId, ApplicationStatus status, Pageable pageable);
    Page<Application> findByUserId(UUID userId, Pageable pageable);

    @Query("SELECT a.status, COUNT(a) FROM Application a WHERE a.user.id = :userId GROUP BY a.status")
    List<Object[]> countApplicationsByStatusGroup(@Param("userId") UUID userId);

    @Query("SELECT COUNT(a) FROM Application a WHERE a.user.id = :userId")
    long countByUserId(@Param("userId") UUID userId);

    @Query("SELECT COUNT(a) FROM Application a WHERE a.user.id = :userId AND a.status IN (com.jobpilot.model.enums.ApplicationStatus.APPLIED, com.jobpilot.model.enums.ApplicationStatus.SCREENING, com.jobpilot.model.enums.ApplicationStatus.INTERVIEWING, com.jobpilot.model.enums.ApplicationStatus.OFFER)")
    long countActiveApplicationsByUserId(@Param("userId") UUID userId);
}
