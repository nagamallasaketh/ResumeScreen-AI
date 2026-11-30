package com.resumescreening.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts technical skills from free-form resume text by matching phrases
 * against a curated skills dictionary (~95 entries). Matching is
 * case-insensitive and boundary-aware so "Java" does not match "JavaScript".
 */
@Service
public class SkillExtractorService {

    public static final List<String> SKILLS = List.of(
            // Languages
            "Java", "Python", "JavaScript", "TypeScript", "C++", "C#", "Go", "Kotlin",
            "Swift", "PHP", "Ruby", "Rust", "Dart", "SQL", "R",
            // JVM / Java ecosystem
            "Spring Boot", "Spring Framework", "Spring Security", "Hibernate", "JPA",
            "Maven", "Gradle", "JUnit", "Mockito",
            // Python ecosystem
            "Django", "Flask", "FastAPI",
            // Data / AI / ML
            "Pandas", "NumPy", "scikit-learn", "TensorFlow", "PyTorch",
            "Machine Learning", "Deep Learning", "NLP", "Natural Language Processing",
            "Generative AI", "LLMs", "LangChain", "Data Analysis", "Data Visualization",
            "Statistics", "Power BI", "Tableau", "Excel",
            // Web frontend
            "React", "Angular", "Vue.js", "Next.js", "HTML", "CSS",
            "Tailwind CSS", "Bootstrap", "jQuery",
            // Web backend / APIs
            "Node.js", "Express.js", "REST API", "GraphQL", "Microservices",
            // Databases
            "MySQL", "PostgreSQL", "MongoDB", "Redis", "Oracle Database", "SQLite",
            "Elasticsearch", "Firebase",
            // Mobile
            "Flutter", "Android", "React Native",
            // DevOps / Cloud
            "Docker", "Kubernetes", "Jenkins", "Git", "GitHub", "GitLab",
            "AWS", "Azure", "Google Cloud", "Terraform", "Ansible", "CI/CD",
            "Linux", "Nginx", "Apache Kafka", "RabbitMQ",
            // Testing / tooling
            "Selenium", "Cypress", "Playwright", "Postman", "JIRA",
            "IntelliJ IDEA", "VS Code", "Figma",
            // CS fundamentals & practices
            "OOP", "Data Structures", "Algorithms", "System Design",
            "Computer Networks", "Operating Systems", "DBMS",
            "Agile", "Scrum"
    );

    private final List<SkillPattern> patterns;

    public SkillExtractorService() {
        List<SkillPattern> list = new ArrayList<>();
        for (String skill : SKILLS) {
            // Boundary-aware: char classes include symbols so "C++", ".NET"-style
            // tokens and "CI/CD" behave correctly, and "Java" won't match "JavaScript".
            String regex = "(?<![A-Za-z0-9_+#./-])" + Pattern.quote(skill)
                    + "(?![A-Za-z0-9_+#./-])";
            list.add(new SkillPattern(skill,
                    Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)));
        }
        this.patterns = List.copyOf(list);
    }

    /** All dictionary skills found in the text, in dictionary order, de-duplicated. */
    public Set<String> extractSkills(String text) {
        Set<String> found = new LinkedHashSet<>();
        if (text == null || text.isBlank()) {
            return found;
        }
        for (SkillPattern sp : patterns) {
            if (sp.pattern().matcher(text).find()) {
                found.add(sp.skill());
            }
        }
        return found;
    }

    /** Number of (non-overlapping) occurrences of a skill phrase in the text. */
    public int countOccurrences(String skill, String text) {
        if (skill == null || text == null || text.isBlank()) {
            return 0;
        }
        Pattern p = patterns.stream()
                .filter(sp -> sp.skill().equals(skill))
                .map(SkillPattern::pattern)
                .findFirst()
                .orElseGet(() -> Pattern.compile(
                        "(?<![A-Za-z0-9_+#./-])" + Pattern.quote(skill) + "(?![A-Za-z0-9_+#./-])",
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        Matcher m = p.matcher(text);
        int count = 0;
        while (m.find()) {
            count++;
        }
        return count;
    }

    /** Maps a raw skill name to its canonical dictionary form when it matches (case-insensitive). */
    public String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        Optional<String> canonical = SKILLS.stream()
                .filter(s -> s.equalsIgnoreCase(trimmed))
                .findFirst();
        return canonical.orElse(trimmed);
    }

    /** Parses a comma-separated required-skills string into canonical, de-duplicated names. */
    public List<String> parseRequiredSkills(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        Set<String> out = new LinkedHashSet<>();
        for (String part : csv.split(",")) {
            String normalized = normalize(part);
            if (normalized != null) {
                out.add(normalized);
            }
        }
        return List.copyOf(out);
    }

    private record SkillPattern(String skill, Pattern pattern) {}
}
