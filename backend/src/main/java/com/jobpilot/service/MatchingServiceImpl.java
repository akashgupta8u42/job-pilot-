package com.jobpilot.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.ai.AiClient;
import com.jobpilot.dto.ai.JobMatchResult;
import com.jobpilot.dto.match.MatchAnalysisRequest;
import com.jobpilot.dto.match.MatchDetailResponse;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.ResumeJobMatch;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeJobMatchRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.util.SkillTaxonomy;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatchingServiceImpl implements MatchingService {

    private static final Logger log = LoggerFactory.getLogger(MatchingServiceImpl.class);

    public static final Duration MATCH_CACHE_TTL = Duration.ofHours(12);

    private final ResumeRepository resumeRepository;
    private final JobRepository jobRepository;
    private final ResumeJobMatchRepository matchRepository;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    @Override
    @Transactional
    public MatchDetailResponse analyzeMatch(MatchAnalysisRequest request, UserPrincipal currentUser) {
        UUID resumeId = request.resumeId();
        UUID jobId = request.jobId();

        // 1. Multi-tenancy ownership check
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        Job job = jobRepository.findByIdAndUserId(jobId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));

        String cacheKey = buildMatchCacheKey(resumeId, jobId);

        // 2. Check Redis cache
        try {
            String cachedJson = redisTemplate.opsForValue().get(cacheKey);
            if (cachedJson != null && !cachedJson.isBlank()) {
                log.info("Redis cache hit for match analysis with key: {}", cacheKey);
                MatchDetailResponse cached = objectMapper.readValue(cachedJson, MatchDetailResponse.class);
                // Ensure record exists in DB
                Optional<ResumeJobMatch> existingMatch = matchRepository.findByResumeIdAndJobId(resumeId, jobId);
                if (existingMatch.isPresent()) {
                    return cached;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to read match from Redis cache for key {}: {}", cacheKey, e.getMessage());
        }

        log.info("Calculating hybrid match between Resume {} and Job {} for user {}", resumeId, jobId, currentUser.getId());

        // 3. Stage 1: Deterministic Skill Overlap (50%)
        Set<String> candidateSkills = extractCandidateSkills(resume);
        List<String> requiredJobSkills = extractRequiredJobSkills(job);

        List<String> matchedSkills = requiredJobSkills.stream()
                .filter(req -> candidateSkills.stream().anyMatch(cand -> cand.equalsIgnoreCase(req)))
                .collect(Collectors.toList());

        List<String> missingSkills = requiredJobSkills.stream()
                .filter(req -> candidateSkills.stream().noneMatch(cand -> cand.equalsIgnoreCase(req)))
                .collect(Collectors.toList());

        double sOverlap = requiredJobSkills.isEmpty() ? 100.0 :
                ((double) matchedSkills.size() / requiredJobSkills.size()) * 100.0;

        // 4. Stage 2: AI Contextual Analysis (35%)
        JobMatchResult aiMatchResult = aiClient.matchResumeToJob(resume.getRawText(), job.getRawDescription());
        int cScore = aiMatchResult.experienceRelevanceScore() != null && aiMatchResult.experienceRelevanceScore() > 0 ?
                aiMatchResult.experienceRelevanceScore() : (int) Math.round(sOverlap);

        // 5. Stage 3: Experience & Seniority Fit (15%)
        int eScore = calculateSeniorityScore(resume.getRawText(), job.getTitle(), job.getRawDescription());

        // 6. Hybrid Score Calculation: round(0.50 * S + 0.35 * C + 0.15 * E)
        double weightedScore = (0.50 * sOverlap) + (0.35 * cScore) + (0.15 * eScore);
        int finalScore = Math.min(100, Math.max(0, (int) Math.round(weightedScore)));

        String matchGrade = calculateMatchGrade(finalScore);

        // 7. Assemble Tailoring Suggestions
        List<String> suggestions = new ArrayList<>();
        if (!missingSkills.isEmpty()) {
            suggestions.add("Explicitly incorporate missing core requirements: " + String.join(", ", missingSkills) + ".");
        }
        if (aiMatchResult.tailoringSuggestions() != null) {
            suggestions.addAll(aiMatchResult.tailoringSuggestions());
        }
        if (suggestions.isEmpty()) {
            suggestions.add("Tailor experience bullets to emphasize technologies and business outcomes relevant to " + job.getTitle() + ".");
        }

        // 8. Persist / Update match in DB (Avoid duplicates)
        ResumeJobMatch match = matchRepository.findByResumeIdAndJobId(resumeId, jobId)
                .orElseGet(() -> ResumeJobMatch.builder()
                        .resume(resume)
                        .job(job)
                        .build());

        match.setMatchScore(finalScore);
        match.setMatchedSkills(toJson(matchedSkills));
        match.setMissingSkills(toJson(missingSkills));
        match.setSuggestions(toJson(suggestions));

        ResumeJobMatch savedMatch = matchRepository.save(match);
        log.info("Persisted match record {} with score {} for user {}", savedMatch.getId(), finalScore, currentUser.getId());

        MatchDetailResponse response = MatchDetailResponse.fromEntity(
                savedMatch,
                objectMapper,
                matchGrade,
                cScore,
                (int) Math.round(sOverlap)
        );

        // 9. Cache in Redis (12-hour TTL)
        try {
            String responseJson = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(cacheKey, responseJson, MATCH_CACHE_TTL);
            log.debug("Stored match result in Redis cache with key: {} and TTL 12h", cacheKey);
        } catch (Exception e) {
            log.warn("Failed to cache match result in Redis for key {}: {}", cacheKey, e.getMessage());
        }

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchDetailResponse> getMatches(UUID resumeId, UUID jobId, UserPrincipal currentUser) {
        if (resumeId != null) {
            Resume resume = resumeRepository.findByIdAndUserId(resumeId, currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));
            List<ResumeJobMatch> matches = matchRepository.findByResumeIdOrderByCreatedAtDesc(resume.getId());
            return matches.stream().map(m -> MatchDetailResponse.fromEntity(m, objectMapper)).toList();
        }

        if (jobId != null) {
            Job job = jobRepository.findByIdAndUserId(jobId, currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));
            List<ResumeJobMatch> matches = matchRepository.findByJobIdOrderByCreatedAtDesc(job.getId());
            return matches.stream().map(m -> MatchDetailResponse.fromEntity(m, objectMapper)).toList();
        }

        // If neither filter provided, return all matches for user's resumes
        List<Resume> userResumes = resumeRepository.findByUserIdOrderByCreatedAtDesc(currentUser.getId());
        List<MatchDetailResponse> allMatches = new ArrayList<>();
        for (Resume r : userResumes) {
            List<ResumeJobMatch> matches = matchRepository.findByResumeIdOrderByCreatedAtDesc(r.getId());
            allMatches.addAll(matches.stream().map(m -> MatchDetailResponse.fromEntity(m, objectMapper)).toList());
        }
        return allMatches;
    }

    @Override
    @Transactional(readOnly = true)
    public MatchDetailResponse getMatchById(UUID id, UserPrincipal currentUser) {
        ResumeJobMatch match = matchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Match result not found with id: " + id));

        if (match.getResume() == null || match.getResume().getUser() == null ||
                !match.getResume().getUser().getId().equals(currentUser.getId())) {
            throw new ResourceNotFoundException("Match result not found with id: " + id);
        }

        return MatchDetailResponse.fromEntity(match, objectMapper);
    }

    private Set<String> extractCandidateSkills(Resume resume) {
        Set<String> candidateSkills = new LinkedHashSet<>();

        // Try extracting from parsedData JSON
        if (resume.getParsedData() != null && !resume.getParsedData().isBlank()) {
            try {
                JsonNode root = objectMapper.readTree(resume.getParsedData());
                JsonNode skillsNode = root.path("skills");
                if (skillsNode.isObject()) {
                    addSkillsFromArray(skillsNode.path("languages"), candidateSkills);
                    addSkillsFromArray(skillsNode.path("frameworks"), candidateSkills);
                    addSkillsFromArray(skillsNode.path("databases"), candidateSkills);
                    addSkillsFromArray(skillsNode.path("toolsAndCloud"), candidateSkills);
                }
            } catch (Exception e) {
                log.debug("Could not parse resume parsedData JSON: {}", e.getMessage());
            }
        }

        // Also check raw text against taxonomy to ensure complete coverage
        if (resume.getRawText() != null) {
            candidateSkills.addAll(extractTaxonomySkills(resume.getRawText()));
        }

        return candidateSkills;
    }

    private List<String> extractRequiredJobSkills(Job job) {
        Set<String> required = new LinkedHashSet<>();

        // Try reading from parsedSkills JSON
        if (job.getParsedSkills() != null && !job.getParsedSkills().isBlank() && !job.getParsedSkills().equals("[]")) {
            try {
                List<String> list = objectMapper.readValue(job.getParsedSkills(), new TypeReference<List<String>>() {});
                required.addAll(list);
            } catch (Exception e) {
                log.debug("Could not parse job parsedSkills JSON: {}", e.getMessage());
            }
        }

        // If empty, extract using SkillTaxonomy on job description
        if (required.isEmpty() && job.getRawDescription() != null) {
            required.addAll(extractTaxonomySkills(job.getRawDescription()));
        }

        return new ArrayList<>(required);
    }

    private Set<String> extractTaxonomySkills(String text) {
        Set<String> skills = new LinkedHashSet<>();
        for (String lang : SkillTaxonomy.LANGUAGES) {
            if (SkillTaxonomy.containsSkill(text, lang)) skills.add(lang);
        }
        for (String fw : SkillTaxonomy.FRAMEWORKS) {
            if (SkillTaxonomy.containsSkill(text, fw)) skills.add(fw);
        }
        for (String db : SkillTaxonomy.DATABASES) {
            if (SkillTaxonomy.containsSkill(text, db)) skills.add(db);
        }
        for (String tool : SkillTaxonomy.TOOLS_AND_CLOUD) {
            if (SkillTaxonomy.containsSkill(text, tool)) skills.add(tool);
        }
        return skills;
    }

    private void addSkillsFromArray(JsonNode arrayNode, Set<String> target) {
        if (arrayNode.isArray()) {
            for (JsonNode item : arrayNode) {
                if (item.isTextual() && !item.asText().isBlank()) {
                    target.add(item.asText().trim());
                }
            }
        }
    }

    private int calculateSeniorityScore(String resumeText, String jobTitle, String jobDescription) {
        String combinedJob = (jobTitle + " " + jobDescription).toLowerCase();
        String resumeLower = resumeText != null ? resumeText.toLowerCase() : "";

        boolean jobIsSenior = combinedJob.contains("senior") || combinedJob.contains("lead") || combinedJob.contains("principal") || combinedJob.contains("5+ years");
        boolean resumeHasExperience = resumeLower.contains("senior") || resumeLower.contains("lead") || Pattern.compile("\\b([3-9]|1[0-9])\\+?\\s+years?\\b").matcher(resumeLower).find();

        if (jobIsSenior) {
            return resumeHasExperience ? 90 : 60;
        } else {
            return 85;
        }
    }

    private String calculateMatchGrade(int score) {
        if (score >= 85) return "EXCELLENT";
        if (score >= 70) return "STRONG";
        if (score >= 50) return "MODERATE";
        return "WEAK";
    }

    private String toJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (Exception e) {
            return "[]";
        }
    }

    public static String buildMatchCacheKey(UUID resumeId, UUID jobId) {
        return "match:r:" + resumeId + ":j:" + jobId;
    }
}
