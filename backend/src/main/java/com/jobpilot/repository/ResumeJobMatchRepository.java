package com.jobpilot.repository;

import com.jobpilot.model.ResumeJobMatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ResumeJobMatchRepository extends JpaRepository<ResumeJobMatch, UUID> {
    Optional<ResumeJobMatch> findByResumeIdAndJobId(UUID resumeId, UUID jobId);
    List<ResumeJobMatch> findByResumeIdOrderByCreatedAtDesc(UUID resumeId);
    List<ResumeJobMatch> findByJobIdOrderByCreatedAtDesc(UUID jobId);

    @org.springframework.data.jpa.repository.Query("SELECT AVG(m.matchScore) FROM ResumeJobMatch m JOIN m.job j WHERE j.user.id = :userId")
    Double getAverageMatchScoreByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);
}
