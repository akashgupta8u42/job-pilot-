package com.jobpilot.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class SkillTaxonomy {

    private SkillTaxonomy() {
        // Utility class
    }

    public static final List<String> LANGUAGES = List.of(
            "Java", "Python", "JavaScript", "TypeScript", "C++", "C#", "Go", "Rust",
            "Ruby", "PHP", "SQL", "HTML", "CSS", "Kotlin", "Swift", "Scala", "Shell/Bash", "R"
    );

    public static final List<String> FRAMEWORKS = List.of(
            "Spring Boot", "Spring", "React", "Angular", "Vue", "Node.js", "Express",
            "Next.js", "Django", "Flask", "FastAPI", ".NET", "ASP.NET", "Hibernate", "Tailwind CSS"
    );

    public static final List<String> DATABASES = List.of(
            "PostgreSQL", "MySQL", "MongoDB", "Redis", "SQLite", "Oracle",
            "Cassandra", "Elasticsearch", "DynamoDB", "MariaDB"
    );

    public static final List<String> TOOLS_AND_CLOUD = List.of(
            "Docker", "Kubernetes", "AWS", "GCP", "Azure", "Git", "GitHub", "GitLab",
            "Jenkins", "Linux", "Maven", "Gradle", "CI/CD", "Terraform", "Postman",
            "Kafka", "RabbitMQ", "REST APIs", "GraphQL", "Microservices"
    );

    // Map of Canonical Skill Name -> Pattern matcher for raw text (case-insensitive boundary checks)
    private static final Map<String, Pattern> SKILL_PATTERNS = buildSkillPatterns();

    private static Map<String, Pattern> buildSkillPatterns() {
        Map<String, Pattern> patterns = new LinkedHashMap<>();

        addPattern(patterns, "Java", "\\bjava\\b(?!script)");
        addPattern(patterns, "JavaScript", "\\b(javascript|js)\\b");
        addPattern(patterns, "TypeScript", "\\b(typescript|ts)\\b");
        addPattern(patterns, "Python", "\\bpython\\b");
        addPattern(patterns, "C++", "\\bc\\+\\+\\b|\\bcpp\\b");
        addPattern(patterns, "C#", "\\bc#\\b|\\bcsharp\\b");
        addPattern(patterns, "Go", "\\b(golang|go)\\b");
        addPattern(patterns, "Rust", "\\brust\\b");
        addPattern(patterns, "Ruby", "\\bruby\\b");
        addPattern(patterns, "PHP", "\\bphp\\b");
        addPattern(patterns, "SQL", "\\bsql\\b");
        addPattern(patterns, "HTML", "\\bhtml5?\\b");
        addPattern(patterns, "CSS", "\\bcss3?\\b");
        addPattern(patterns, "Kotlin", "\\bkotlin\\b");
        addPattern(patterns, "Swift", "\\bswift\\b");
        addPattern(patterns, "Scala", "\\bscala\\b");
        addPattern(patterns, "Shell/Bash", "\\b(bash|shell|powershell)\\b");
        addPattern(patterns, "R", "\\br\\s+programming\\b|\\br-lang\\b");

        addPattern(patterns, "Spring Boot", "\\bspring[- ]?boot\\b");
        addPattern(patterns, "Spring", "\\bspring(\\s+framework)?\\b(?![- ]?boot)");
        addPattern(patterns, "React", "\\breact(\\.?js)?\\b");
        addPattern(patterns, "Angular", "\\bangular(\\.?js)?\\b");
        addPattern(patterns, "Vue", "\\bvue(\\.?js)?\\b");
        addPattern(patterns, "Node.js", "\\bnode(\\.?js)?\\b");
        addPattern(patterns, "Express", "\\bexpress(\\.?js)?\\b");
        addPattern(patterns, "Next.js", "\\bnext(\\.?js)?\\b");
        addPattern(patterns, "Django", "\\bdjango\\b");
        addPattern(patterns, "Flask", "\\bflask\\b");
        addPattern(patterns, "FastAPI", "\\bfastapi\\b");
        addPattern(patterns, ".NET", "\\b\\.net\\b|\\bdotnet\\b");
        addPattern(patterns, "ASP.NET", "\\basp\\.net\\b");
        addPattern(patterns, "Hibernate", "\\bhibernate\\b");
        addPattern(patterns, "Tailwind CSS", "\\btailwind(\\s*css)?\\b");

        addPattern(patterns, "PostgreSQL", "\\b(postgres|postgresql)\\b");
        addPattern(patterns, "MySQL", "\\bmysql\\b");
        addPattern(patterns, "MongoDB", "\\b(mongo|mongodb)\\b");
        addPattern(patterns, "Redis", "\\bredis\\b");
        addPattern(patterns, "SQLite", "\\bsqlite\\b");
        addPattern(patterns, "Oracle", "\\boracle(\\s+db)?\\b");
        addPattern(patterns, "Cassandra", "\\bcassandra\\b");
        addPattern(patterns, "Elasticsearch", "\\belasticsearch\\b|\\belastic\\b");
        addPattern(patterns, "DynamoDB", "\\bdynamodb\\b");
        addPattern(patterns, "MariaDB", "\\bmariadb\\b");

        addPattern(patterns, "Docker", "\\bdocker\\b");
        addPattern(patterns, "Kubernetes", "\\b(kubernetes|k8s)\\b");
        addPattern(patterns, "AWS", "\\b(aws|amazon web services)\\b");
        addPattern(patterns, "GCP", "\\b(gcp|google cloud(\\s+platform)?)\\b");
        addPattern(patterns, "Azure", "\\b(azure|microsoft azure)\\b");
        addPattern(patterns, "Git", "\\bgit\\b");
        addPattern(patterns, "GitHub", "\\bgithub\\b");
        addPattern(patterns, "GitLab", "\\bgitlab\\b");
        addPattern(patterns, "Jenkins", "\\bjenkins\\b");
        addPattern(patterns, "Linux", "\\blinux\\b|\\bubuntu\\b");
        addPattern(patterns, "Maven", "\\bmaven\\b");
        addPattern(patterns, "Gradle", "\\bgradle\\b");
        addPattern(patterns, "CI/CD", "\\bci/cd\\b|\\bci-cd\\b|\\bcontinuous integration\\b");
        addPattern(patterns, "Terraform", "\\bterraform\\b");
        addPattern(patterns, "Postman", "\\bpostman\\b");
        addPattern(patterns, "Kafka", "\\b(apache )?kafka\\b");
        addPattern(patterns, "RabbitMQ", "\\brabbitmq\\b");
        addPattern(patterns, "REST APIs", "\\b(rest|restful)(\\s+apis?)?\\b");
        addPattern(patterns, "GraphQL", "\\bgraphql\\b");
        addPattern(patterns, "Microservices", "\\bmicroservices?\\b");

        return Collections.unmodifiableMap(patterns);
    }

    private static void addPattern(Map<String, Pattern> map, String skillName, String regex) {
        map.put(skillName, Pattern.compile(regex, Pattern.CASE_INSENSITIVE));
    }

    public static boolean containsSkill(String text, String canonicalSkillName) {
        if (text == null || text.isBlank()) {
            return false;
        }
        Pattern pattern = SKILL_PATTERNS.get(canonicalSkillName);
        if (pattern != null) {
            return pattern.matcher(text).find();
        }
        return text.toLowerCase().contains(canonicalSkillName.toLowerCase());
    }

    public static List<String> extractSkills(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }
        List<String> matched = new java.util.ArrayList<>();
        for (String skill : SKILL_PATTERNS.keySet()) {
            if (containsSkill(text, skill)) {
                matched.add(skill);
            }
        }
        return Collections.unmodifiableList(matched);
    }

    public static String normalize(String skill) {
        if (skill == null || skill.isBlank()) {
            return "";
        }
        String trimmed = skill.trim();
        for (String canonical : SKILL_PATTERNS.keySet()) {
            if (canonical.equalsIgnoreCase(trimmed) || containsSkill(trimmed, canonical)) {
                return canonical;
            }
        }
        return trimmed;
    }

    public static java.util.Set<String> getAllCanonicalSkills() {
        return SKILL_PATTERNS.keySet();
    }
}
