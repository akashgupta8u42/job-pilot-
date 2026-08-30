package com.jobpilot.repository;

import com.jobpilot.model.Interview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InterviewRepository extends JpaRepository<Interview, UUID> {
    List<Interview> findByApplicationIdOrderByScheduledAtAsc(UUID applicationId);
    Optional<Interview> findByIdAndApplicationId(UUID id, UUID applicationId);

    @org.springframework.data.jpa.repository.Query("SELECT i FROM Interview i JOIN i.application a WHERE a.user.id = :userId AND i.scheduledAt >= :now ORDER BY i.scheduledAt ASC")
    List<Interview> findUpcomingInterviewsByUserId(
            @org.springframework.data.repository.query.Param("userId") UUID userId,
            @org.springframework.data.repository.query.Param("now") java.time.OffsetDateTime now,
            org.springframework.data.domain.Pageable pageable
    );

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(i) FROM Interview i JOIN i.application a WHERE a.user.id = :userId AND i.scheduledAt >= :now")
    long countUpcomingInterviewsByUserId(
            @org.springframework.data.repository.query.Param("userId") UUID userId,
            @org.springframework.data.repository.query.Param("now") java.time.OffsetDateTime now
    );
}
