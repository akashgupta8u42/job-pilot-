package com.jobpilot.repository;

import com.jobpilot.model.ApplicationTimeline;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ApplicationTimelineRepository extends JpaRepository<ApplicationTimeline, UUID> {
    List<ApplicationTimeline> findByApplicationIdOrderByCreatedAtDesc(UUID applicationId);

    @org.springframework.data.jpa.repository.Query("SELECT t FROM ApplicationTimeline t JOIN t.application a WHERE a.user.id = :userId ORDER BY t.eventDate DESC, t.createdAt DESC")
    List<ApplicationTimeline> findRecentTimelineByUserId(
            @org.springframework.data.repository.query.Param("userId") UUID userId,
            org.springframework.data.domain.Pageable pageable
    );

    @org.springframework.data.jpa.repository.Query("SELECT t FROM ApplicationTimeline t JOIN t.application a WHERE a.user.id = :userId ORDER BY t.eventDate ASC, t.createdAt ASC")
    List<ApplicationTimeline> findAllByUserIdOrderByEventDateAsc(
            @org.springframework.data.repository.query.Param("userId") UUID userId
    );
}
