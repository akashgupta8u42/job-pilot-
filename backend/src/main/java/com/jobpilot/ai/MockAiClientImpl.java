package com.jobpilot.ai;

import com.jobpilot.dto.ai.JobMatchResult;
import com.jobpilot.dto.ai.JobRequirementsResult;
import com.jobpilot.dto.ai.ResumeAnalysisResult;
import com.jobpilot.dto.ai.SkillsDto;
import com.jobpilot.util.SkillTaxonomy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component("mockAiClient")
public class MockAiClientImpl implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(MockAiClientImpl.class);

    private static final Pattern ACTION_VERB_PATTERN = Pattern.compile(
            "^[\\s•\\-*]*\\b(built|developed|engineered|implemented|designed|created|led|managed|optimized|architected|deployed|automated|maintained|configured)\\b",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public ResumeAnalysisResult analyzeResume(String rawResumeText) {
        log.debug("Executing Mock AI resume analysis");

        if (!StringUtils.hasText(rawResumeText)) {
            return new ResumeAnalysisResult(
                    "Candidate profile with no text content provided.",
                    SkillsDto.empty(),
                    List.of(),
                    List.of("Resume uploaded"),
                    List.of("Please provide detailed resume text for comprehensive analysis.")
            );
        }

        // 1. Categorized Skills Extraction
        List<String> detectedLanguages = extractCategorySkills(rawResumeText, SkillTaxonomy.LANGUAGES);
        List<String> detectedFrameworks = extractCategorySkills(rawResumeText, SkillTaxonomy.FRAMEWORKS);
        List<String> detectedDatabases = extractCategorySkills(rawResumeText, SkillTaxonomy.DATABASES);
        List<String> detectedTools = extractCategorySkills(rawResumeText, SkillTaxonomy.TOOLS_AND_CLOUD);

        SkillsDto skills = new SkillsDto(
                detectedLanguages,
                detectedFrameworks,
                detectedDatabases,
                detectedTools
        );

        // 2. Summary Generation
        String summary = generateSummary(rawResumeText, detectedLanguages, detectedFrameworks);

        // 3. Experience Highlights
        List<String> highlights = extractHighlights(rawResumeText);
        if (highlights.isEmpty() && (!detectedLanguages.isEmpty() || !detectedFrameworks.isEmpty())) {
            highlights = generateFallbackHighlights(detectedLanguages, detectedFrameworks, detectedDatabases);
        }

        // 4. Strengths
        List<String> strengths = generateStrengths(detectedLanguages, detectedFrameworks, detectedDatabases, detectedTools);

        // 5. Improvement Areas
        List<String> improvementAreas = generateImprovementAreas(rawResumeText, detectedTools);

        return new ResumeAnalysisResult(
                summary,
                skills,
                highlights,
                strengths,
                improvementAreas
        );
    }

    @Override
    public JobRequirementsResult extractJobRequirements(String rawJobDescription) {
        log.debug("Executing Mock AI job requirements extraction");

        if (!StringUtils.hasText(rawJobDescription)) {
            return new JobRequirementsResult(
                    "Software Engineer",
                    List.of("Java", "Spring Boot"),
                    List.of("Docker", "AWS"),
                    "Mid-Level",
                    List.of("Design and develop scalable applications"),
                    List.of("Bachelor's degree in Computer Science or equivalent")
            );
        }

        Set<String> allDetected = new LinkedHashSet<>();
        allDetected.addAll(extractCategorySkills(rawJobDescription, SkillTaxonomy.LANGUAGES));
        allDetected.addAll(extractCategorySkills(rawJobDescription, SkillTaxonomy.FRAMEWORKS));
        allDetected.addAll(extractCategorySkills(rawJobDescription, SkillTaxonomy.DATABASES));
        allDetected.addAll(extractCategorySkills(rawJobDescription, SkillTaxonomy.TOOLS_AND_CLOUD));

        List<String> skillsList = new ArrayList<>(allDetected);
        List<String> requiredSkills;
        List<String> niceToHaveSkills;

        if (skillsList.size() > 4) {
            requiredSkills = skillsList.subList(0, skillsList.size() - 2);
            niceToHaveSkills = skillsList.subList(skillsList.size() - 2, skillsList.size());
        } else if (!skillsList.isEmpty()) {
            requiredSkills = skillsList;
            niceToHaveSkills = List.of();
        } else {
            requiredSkills = List.of("Java", "Spring Boot", "SQL");
            niceToHaveSkills = List.of("Docker", "Cloud Platforms");
        }

        String title = extractJobTitle(rawJobDescription);
        String experienceLevel = extractExperienceLevel(rawJobDescription);

        return new JobRequirementsResult(
                title,
                requiredSkills,
                niceToHaveSkills,
                experienceLevel,
                List.of("Design, implement, and maintain high-performance software systems",
                        "Collaborate with cross-functional teams to define and ship features"),
                List.of("Proven experience with core engineering principles and clean code",
                        "Strong problem-solving and analytical abilities")
        );
    }

    @Override
    public JobMatchResult matchResumeToJob(String rawResumeText, String rawJobDescription) {
        log.debug("Executing Mock AI resume-to-job matching");

        JobRequirementsResult jobReqs = extractJobRequirements(rawJobDescription);
        ResumeAnalysisResult resumeAnalysis = analyzeResume(rawResumeText);

        Set<String> resumeSkills = new LinkedHashSet<>();
        resumeSkills.addAll(resumeAnalysis.skills().languages());
        resumeSkills.addAll(resumeAnalysis.skills().frameworks());
        resumeSkills.addAll(resumeAnalysis.skills().databases());
        resumeSkills.addAll(resumeAnalysis.skills().toolsAndCloud());

        List<String> required = jobReqs.requiredSkills();
        List<String> matchedSkills = required.stream()
                .filter(req -> resumeSkills.stream().anyMatch(rs -> rs.equalsIgnoreCase(req)))
                .collect(Collectors.toList());

        List<String> missingSkills = required.stream()
                .filter(req -> resumeSkills.stream().noneMatch(rs -> rs.equalsIgnoreCase(req)))
                .collect(Collectors.toList());

        int overlapScore = required.isEmpty() ? 70 : (int) Math.round(((double) matchedSkills.size() / required.size()) * 100);
        int contextScore = Math.min(100, overlapScore + (resumeSkills.size() > 5 ? 10 : 0));
        int seniorityScore = 80;

        int finalScore = Math.min(100, (int) Math.round(0.50 * overlapScore + 0.35 * contextScore + 0.15 * seniorityScore));

        String matchGrade;
        if (finalScore >= 85) {
            matchGrade = "EXCELLENT";
        } else if (finalScore >= 70) {
            matchGrade = "STRONG";
        } else if (finalScore >= 50) {
            matchGrade = "MODERATE";
        } else {
            matchGrade = "WEAK";
        }

        List<String> tailoringSuggestions = new ArrayList<>();
        if (!missingSkills.isEmpty()) {
            tailoringSuggestions.add("Explicitly incorporate missing core requirements: " + String.join(", ", missingSkills) + ".");
        }
        tailoringSuggestions.add("Quantify project bullet points with measurable outcomes (e.g., latency, throughput, users).");
        tailoringSuggestions.add("Tailor summary section to closely reflect the target position title: " + jobReqs.title() + ".");

        return new JobMatchResult(
                finalScore,
                matchGrade,
                matchedSkills,
                missingSkills,
                contextScore,
                overlapScore,
                tailoringSuggestions
        );
    }

    private List<String> extractCategorySkills(String text, List<String> categorySkills) {
        return categorySkills.stream()
                .filter(skill -> SkillTaxonomy.containsSkill(text, skill))
                .collect(Collectors.toList());
    }

    private String generateSummary(String rawText, List<String> languages, List<String> frameworks) {
        String[] lines = rawText.split("\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.length() > 50 && !trimmed.startsWith("•") && !trimmed.startsWith("-") && !trimmed.startsWith("*")) {
                if (trimmed.toLowerCase().contains("developer") || trimmed.toLowerCase().contains("engineer") || trimmed.toLowerCase().contains("experience")) {
                    return trimmed;
                }
            }
        }

        StringBuilder sb = new StringBuilder("Software Engineer");
        if (!languages.isEmpty() || !frameworks.isEmpty()) {
            sb.append(" specializing in ");
            List<String> topSkills = new ArrayList<>();
            topSkills.addAll(languages.stream().limit(2).toList());
            topSkills.addAll(frameworks.stream().limit(2).toList());
            sb.append(String.join(", ", topSkills));
            sb.append(" with a focus on scalable systems and modern software architecture.");
        } else {
            sb.append(" with experience developing clean, maintainable software solutions.");
        }
        return sb.toString();
    }

    private List<String> extractHighlights(String rawText) {
        return Arrays.stream(rawText.split("\n"))
                .map(String::trim)
                .filter(line -> line.length() > 25 && line.length() < 300)
                .filter(line -> line.startsWith("•") || line.startsWith("-") || line.startsWith("*") || ACTION_VERB_PATTERN.matcher(line).find())
                .map(line -> line.replaceAll("^[\\s•\\-*]+", "").trim())
                .limit(5)
                .collect(Collectors.toList());
    }

    private List<String> generateFallbackHighlights(List<String> languages, List<String> frameworks, List<String> databases) {
        List<String> highlights = new ArrayList<>();
        if (!frameworks.isEmpty()) {
            highlights.add("Engineered scalable backend services and REST APIs utilizing " + frameworks.get(0) + ".");
        }
        if (!languages.isEmpty()) {
            highlights.add("Developed clean, type-safe modules and algorithms using " + languages.get(0) + ".");
        }
        if (!databases.isEmpty()) {
            highlights.add("Integrated high-reliability data persistence layers with " + databases.get(0) + ".");
        }
        return highlights;
    }

    private List<String> generateStrengths(List<String> languages, List<String> frameworks, List<String> databases, List<String> tools) {
        List<String> strengths = new ArrayList<>();
        if (languages.contains("Java") || frameworks.contains("Spring Boot") || databases.contains("PostgreSQL")) {
            strengths.add("Solid backend foundation with Java/Spring Boot and relational database design.");
        }
        if (languages.contains("TypeScript") || frameworks.contains("React") || frameworks.contains("Angular")) {
            strengths.add("Modern frontend capability with component-driven web frameworks.");
        }
        if (tools.contains("Docker") || tools.contains("Kubernetes") || tools.contains("CI/CD") || tools.contains("AWS")) {
            strengths.add("Hands-on containerization, cloud deployment, and CI/CD workflow exposure.");
        }
        if (strengths.isEmpty()) {
            strengths.add("Demonstrated versatility across foundational software engineering competencies.");
            strengths.add("Clear structure and technical keyword alignment.");
        }
        return strengths;
    }

    private List<String> generateImprovementAreas(String rawText, List<String> tools) {
        List<String> areas = new ArrayList<>();
        if (!rawText.contains("%") && !Pattern.compile("\\b\\d+(k|ms|s|x|%)\\b", Pattern.CASE_INSENSITIVE).matcher(rawText).find()) {
            areas.add("Add quantifiable business and performance metrics (e.g., % throughput improvement, users supported) to project bullets.");
        }
        if (!tools.contains("CI/CD") && !tools.contains("Git") && !tools.contains("Docker")) {
            areas.add("Explicitly highlight DevOps tools, containerization (Docker), and automated CI/CD pipeline experience.");
        }
        if (!rawText.toLowerCase().contains("junit") && !rawText.toLowerCase().contains("test") && !rawText.toLowerCase().contains("mock")) {
            areas.add("Include automated testing frameworks (e.g., JUnit, Mockito, Integration Testing) to demonstrate code quality.");
        }
        if (areas.isEmpty()) {
            areas.add("Ensure recent project descriptions highlight modern architectural patterns and leadership contributions.");
        }
        return areas;
    }

    private String extractJobTitle(String text) {
        String lower = text.toLowerCase();
        if (lower.contains("senior java developer") || lower.contains("senior backend")) {
            return "Senior Backend Engineer";
        } else if (lower.contains("full stack") || lower.contains("fullstack")) {
            return "Full Stack Engineer";
        } else if (lower.contains("frontend") || lower.contains("react")) {
            return "Frontend Engineer";
        } else if (lower.contains("devops") || lower.contains("cloud engineer")) {
            return "DevOps / Cloud Engineer";
        }
        return "Software Engineer";
    }

    private String extractExperienceLevel(String text) {
        String lower = text.toLowerCase();
        if (lower.contains("senior") || lower.contains("lead") || lower.contains("5+ years")) {
            return "Senior (5+ years)";
        } else if (lower.contains("entry") || lower.contains("junior") || lower.contains("intern") || lower.contains("graduate")) {
            return "Entry-Level / Junior (0-2 years)";
        }
        return "Mid-Level (2-5 years)";
    }
}
