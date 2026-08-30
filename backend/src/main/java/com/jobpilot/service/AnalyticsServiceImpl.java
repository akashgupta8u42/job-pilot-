package com.jobpilot.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.analytics.FunnelStatsResponse;
import com.jobpilot.dto.analytics.SkillAnalyticsResponse;
import com.jobpilot.dto.analytics.SkillDemandDto;
import com.jobpilot.dto.analytics.VelocityPointDto;
import com.jobpilot.dto.analytics.VelocityResponse;
import com.jobpilot.model.Application;
import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.util.SkillTaxonomy;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsServiceImpl.class);

    private final ApplicationRepository applicationRepository;
    private final ApplicationTimelineRepository timelineRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public FunnelStatsResponse getFunnelStats(UserPrincipal currentUser) {
        UUID userId = currentUser.getId();
        log.info("Computing funnel analytics for user: {}", userId);

        List<Application> applications = applicationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<ApplicationTimeline> allTimelines = timelineRepository.findAllByUserIdOrderByEventDateAsc(userId);

        Map<UUID, List<ApplicationTimeline>> timelinesByApp = allTimelines.stream()
                .filter(t -> t.getApplication() != null)
                .collect(Collectors.groupingBy(t -> t.getApplication().getId()));

        long totalApplications = applications.size();
        long appliedCount = 0;
        long screeningCount = 0;
        long interviewingCount = 0;
        long offerCount = 0;
        long acceptedCount = 0;
        long rejectedCount = 0;
        long withdrawnCount = 0;

        Map<ApplicationStatus, Long> stageBreakdown = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            stageBreakdown.put(status, 0L);
        }

        for (Application app : applications) {
            ApplicationStatus currentStatus = app.getStatus();
            stageBreakdown.put(currentStatus, stageBreakdown.get(currentStatus) + 1);

            Set<ApplicationStatus> reachedStages = EnumSet.noneOf(ApplicationStatus.class);

            // Add stages implied by current status
            addImpliedStages(reachedStages, currentStatus);

            // If appliedDate is explicitly populated or not wishlist, it reached APPLIED
            if (app.getAppliedDate() != null || currentStatus != ApplicationStatus.WISHLIST) {
                reachedStages.add(ApplicationStatus.APPLIED);
            }

            // Check historical timeline events
            List<ApplicationTimeline> appTimelines = timelinesByApp.getOrDefault(app.getId(), Collections.emptyList());
            for (ApplicationTimeline t : appTimelines) {
                if (t.getNewStatus() != null) {
                    addImpliedStages(reachedStages, t.getNewStatus());
                }
            }

            if (reachedStages.contains(ApplicationStatus.APPLIED)) {
                appliedCount++;
            }
            if (reachedStages.contains(ApplicationStatus.SCREENING)) {
                screeningCount++;
            }
            if (reachedStages.contains(ApplicationStatus.INTERVIEWING)) {
                interviewingCount++;
            }
            if (reachedStages.contains(ApplicationStatus.OFFER)) {
                offerCount++;
            }

            if (currentStatus == ApplicationStatus.ACCEPTED) {
                acceptedCount++;
            } else if (currentStatus == ApplicationStatus.REJECTED) {
                rejectedCount++;
            } else if (currentStatus == ApplicationStatus.WITHDRAWN) {
                withdrawnCount++;
            }
        }

        double screeningRate = appliedCount > 0 ? (screeningCount * 100.0) / appliedCount : 0.0;
        double interviewRate = screeningCount > 0 ? (interviewingCount * 100.0) / screeningCount : 0.0;
        double offerRate = appliedCount > 0 ? (offerCount * 100.0) / appliedCount : 0.0;
        double acceptanceRate = offerCount > 0 ? (acceptedCount * 100.0) / offerCount : 0.0;

        return new FunnelStatsResponse(
                totalApplications,
                appliedCount,
                screeningCount,
                interviewingCount,
                offerCount,
                acceptedCount,
                rejectedCount,
                withdrawnCount,
                screeningRate,
                interviewRate,
                offerRate,
                acceptanceRate,
                stageBreakdown
        );
    }

    private void addImpliedStages(Set<ApplicationStatus> stages, ApplicationStatus status) {
        if (status == null) return;
        stages.add(status);
        switch (status) {
            case ACCEPTED:
                stages.add(ApplicationStatus.OFFER);
                stages.add(ApplicationStatus.INTERVIEWING);
                stages.add(ApplicationStatus.SCREENING);
                stages.add(ApplicationStatus.APPLIED);
                break;
            case OFFER:
                stages.add(ApplicationStatus.INTERVIEWING);
                stages.add(ApplicationStatus.SCREENING);
                stages.add(ApplicationStatus.APPLIED);
                break;
            case INTERVIEWING:
                stages.add(ApplicationStatus.SCREENING);
                stages.add(ApplicationStatus.APPLIED);
                break;
            case SCREENING:
            case REJECTED:
            case WITHDRAWN:
            case APPLIED:
                stages.add(ApplicationStatus.APPLIED);
                break;
            case WISHLIST:
            default:
                break;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SkillAnalyticsResponse getSkillAnalytics(UserPrincipal currentUser) {
        UUID userId = currentUser.getId();
        log.info("Computing skill demand analytics for user: {}", userId);

        List<Job> jobs = jobRepository.findByUserIdOrderByCreatedAtDesc(userId);
        Optional<Resume> primaryResumeOpt = resumeRepository.findByUserIdAndIsPrimaryTrue(userId);

        Set<String> candidateSkills = new HashSet<>();
        if (primaryResumeOpt.isPresent()) {
            Resume resume = primaryResumeOpt.get();
            if (resume.getParsedData() != null && !resume.getParsedData().isBlank()) {
                try {
                    JsonNode root = objectMapper.readTree(resume.getParsedData());
                    JsonNode skillsNode = root.get("skills");
                    if (skillsNode != null && skillsNode.isObject()) {
                        skillsNode.fields().forEachRemaining(entry -> {
                            if (entry.getValue().isArray()) {
                                for (JsonNode item : entry.getValue()) {
                                    candidateSkills.add(SkillTaxonomy.normalize(item.asText()).toLowerCase().trim());
                                }
                            }
                        });
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse skills JSON from primary resume, falling back to taxonomy extract", e);
                }
            }
            if (resume.getRawText() != null && !resume.getRawText().isBlank()) {
                for (String s : SkillTaxonomy.extractSkills(resume.getRawText())) {
                    candidateSkills.add(SkillTaxonomy.normalize(s).toLowerCase().trim());
                }
            }
        }

        Map<String, Integer> skillFrequencyMap = new HashMap<>();
        for (Job job : jobs) {
            Set<String> jobSkills = new HashSet<>();
            if (job.getParsedSkills() != null && !job.getParsedSkills().isBlank()) {
                try {
                    List<String> parsedList = objectMapper.readValue(job.getParsedSkills(), new TypeReference<>() {});
                    for (String s : parsedList) {
                        jobSkills.add(SkillTaxonomy.normalize(s));
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse job skills JSON, falling back to taxonomy extract", e);
                }
            }
            if (jobSkills.isEmpty() && job.getRawDescription() != null) {
                jobSkills.addAll(SkillTaxonomy.extractSkills(job.getRawDescription()));
            }

            for (String skill : jobSkills) {
                skillFrequencyMap.merge(skill, 1, Integer::sum);
            }
        }

        int totalJobsAnalyzed = jobs.size();
        int totalUniqueSkills = skillFrequencyMap.size();

        // Sort descending by frequency, then ascending alphabetically by skill name
        List<Map.Entry<String, Integer>> sortedSkills = skillFrequencyMap.entrySet().stream()
                .sorted(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(10)
                .toList();

        List<SkillDemandDto> topDemandedSkills = new ArrayList<>();
        int matchedCount = 0;

        for (Map.Entry<String, Integer> entry : sortedSkills) {
            String skill = entry.getKey();
            int count = entry.getValue();
            double percentage = totalJobsAnalyzed > 0 ? (count * 100.0) / totalJobsAnalyzed : 0.0;
            boolean inPrimary = candidateSkills.contains(skill.toLowerCase());

            if (inPrimary) {
                matchedCount++;
            }

            topDemandedSkills.add(new SkillDemandDto(skill, count, percentage, inPrimary));
        }

        int missingCount = topDemandedSkills.size() - matchedCount;

        return new SkillAnalyticsResponse(
                totalJobsAnalyzed,
                totalUniqueSkills,
                matchedCount,
                missingCount,
                topDemandedSkills
        );
    }

    @Override
    @Transactional(readOnly = true)
    public VelocityResponse getVelocityStats(UserPrincipal currentUser, String timeframe) {
        UUID userId = currentUser.getId();
        String tf = (timeframe != null && timeframe.equalsIgnoreCase("monthly")) ? "monthly" : "weekly";
        log.info("Computing application velocity ({}) for user: {}", tf, userId);

        List<Application> applications = applicationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<ApplicationTimeline> allTimelines = timelineRepository.findAllByUserIdOrderByEventDateAsc(userId);

        Map<UUID, List<ApplicationTimeline>> timelinesByApp = allTimelines.stream()
                .filter(t -> t.getApplication() != null)
                .collect(Collectors.groupingBy(t -> t.getApplication().getId()));

        // 1. Calculate Average Response Time
        List<Double> responseTimesInDays = new ArrayList<>();

        for (Application app : applications) {
            List<ApplicationTimeline> appTimelines = timelinesByApp.getOrDefault(app.getId(), Collections.emptyList());

            ApplicationTimeline appliedEvent = null;
            for (ApplicationTimeline t : appTimelines) {
                if (t.getNewStatus() == ApplicationStatus.APPLIED) {
                    appliedEvent = t;
                    break;
                }
            }

            if (appliedEvent != null) {
                ApplicationTimeline responseEvent = null;
                for (ApplicationTimeline t : appTimelines) {
                    if (t.getEventDate() != null && t.getEventDate().isAfter(appliedEvent.getEventDate())) {
                        ApplicationStatus st = t.getNewStatus();
                        if (st == ApplicationStatus.SCREENING || st == ApplicationStatus.INTERVIEWING ||
                                st == ApplicationStatus.REJECTED || st == ApplicationStatus.OFFER) {
                            responseEvent = t;
                            break;
                        }
                    }
                }

                if (responseEvent != null) {
                    long durationSeconds = ChronoUnit.SECONDS.between(appliedEvent.getEventDate(), responseEvent.getEventDate());
                    if (durationSeconds < 0) durationSeconds = 0;
                    double days = durationSeconds / 86400.0;
                    responseTimesInDays.add(days);
                }
            }
        }

        double averageResponseTimeDays = responseTimesInDays.isEmpty() ? 0.0
                : responseTimesInDays.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

        // 2. Calculate Velocity Points
        List<VelocityPointDto> velocityPoints = new ArrayList<>();
        LocalDate today = LocalDate.now();

        if ("weekly".equals(tf)) {
            // Last 8 weeks
            WeekFields weekFields = WeekFields.of(Locale.getDefault());
            LocalDate currentWeekMonday = today.with(DayOfWeek.MONDAY);

            for (int i = 7; i >= 0; i--) {
                LocalDate weekStart = currentWeekMonday.minusWeeks(i);
                LocalDate weekEnd = weekStart.plusDays(6);
                int weekNumber = weekStart.get(weekFields.weekOfWeekBasedYear());
                int year = weekStart.get(weekFields.weekBasedYear());
                String period = String.format("%d-W%02d", year, weekNumber);
                String label = weekStart.format(DateTimeFormatter.ofPattern("MMM d")) + " - " + weekEnd.format(DateTimeFormatter.ofPattern("MMM d"));

                long count = countApplicationsInDateRange(applications, weekStart, weekEnd);
                velocityPoints.add(new VelocityPointDto(period, label, count, weekStart, weekEnd));
            }
        } else {
            // Last 6 months
            YearMonth currentMonth = YearMonth.from(today);
            for (int i = 5; i >= 0; i--) {
                YearMonth ym = currentMonth.minusMonths(i);
                LocalDate start = ym.atDay(1);
                LocalDate end = ym.atEndOfMonth();
                String period = ym.toString();
                String label = start.format(DateTimeFormatter.ofPattern("MMM yyyy"));

                long count = countApplicationsInDateRange(applications, start, end);
                velocityPoints.add(new VelocityPointDto(period, label, count, start, end));
            }
        }

        long totalSubmitted = velocityPoints.stream().mapToLong(VelocityPointDto::applicationCount).sum();
        double averagePerPeriod = velocityPoints.isEmpty() ? 0.0 : (double) totalSubmitted / velocityPoints.size();

        return new VelocityResponse(
                tf,
                totalSubmitted,
                averagePerPeriod,
                averageResponseTimeDays,
                velocityPoints
        );
    }

    private long countApplicationsInDateRange(List<Application> applications, LocalDate start, LocalDate end) {
        long count = 0;
        for (Application app : applications) {
            LocalDate date = app.getAppliedDate();
            if (date == null && app.getCreatedAt() != null) {
                date = app.getCreatedAt().toLocalDate();
            }
            if (date != null && !date.isBefore(start) && !date.isAfter(end) && app.getStatus() != ApplicationStatus.WISHLIST) {
                count++;
            }
        }
        return count;
    }
}
