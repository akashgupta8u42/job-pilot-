package com.jobpilot.repository;

import com.jobpilot.model.Resume;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ResumeRepository extends JpaRepository<Resume, UUID> {
    List<Resume> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Page<Resume> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    Optional<Resume> findByIdAndUserId(UUID id, UUID userId);
    Optional<Resume> findByUserIdAndIsPrimaryTrue(UUID userId);

    @Modifying
    @Query("UPDATE Resume r SET r.isPrimary = false WHERE r.user.id = :userId")
    void resetPrimaryByUserId(@Param("userId") UUID userId);
}
