package com.resumescreening.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Scores how well a resume matches a job posting.
 *
 * <p>How it works (honest, no black box):
 * <ol>
 *   <li>Skills are extracted from the resume with {@link SkillExtractorService}
 *       (dictionary phrase matching).</li>
 *   <li>A vocabulary is built from the union of the job's required skills and
 *       the resume's extracted skills.</li>
 *   <li>Each side becomes a vector of TF-IDF weights: TF = how often the skill
 *       phrase appears in that document; IDF = log-smoothed rarity of the skill
 *       across a background corpus (all job descriptions + all student resumes
 *       currently in the system). Rare skills like "Kubernetes" therefore count
 *       more than ubiquitous ones like "Git".</li>
 *   <li>Cosine similarity of the two vectors, scaled to 0-100, is the match %.</li>
 * </ol>
 */
@Service
public class MatchScoringService {

    private final SkillExtractorService extractor;

    public MatchScoringService(SkillExtractorService extractor) {
        this.extractor = extractor;
    }

    public record MatchResult(
            double score,
            List<String> matchedSkills,
            List<String> missingSkills
    ) {}

    /**
     * @param requiredSkills canonical required skill names for the job
     * @param jobText        job title + description (for TF on the job side)
     * @param resumeText     candidate resume text
     * @param corpusDocs     background documents used for IDF (job descriptions + resumes)
     */
    public MatchResult computeMatch(List<String> requiredSkills,
                                    String jobText,
                                    String resumeText,
                                    List<String> corpusDocs) {
        Set<String> resumeSkills = extractor.extractSkills(resumeText);
        List<String> vocabulary = new ArrayList<>(new LinkedHashSet<>() {{
            addAll(requiredSkills);
            addAll(resumeSkills);
        }});

        int n = Math.max(corpusDocs.size(), 1);
        double[] jobVec = new double[vocabulary.size()];
        double[] resumeVec = new double[vocabulary.size()];

        for (int i = 0; i < vocabulary.size(); i++) {
            String skill = vocabulary.get(i);
            double idf = idf(skill, corpusDocs, n);

            int jobTf = extractor.countOccurrences(skill, jobText);
            if (requiredSkills.contains(skill) && jobTf == 0) {
                jobTf = 1; // required skills carry a base weight even if not repeated in the description
            }
            int resumeTf = extractor.countOccurrences(skill, resumeText);

            jobVec[i] = jobTf * idf;
            resumeVec[i] = resumeTf * idf;
        }

        double score = cosine(jobVec, resumeVec) * 100.0;
        score = Math.round(score * 10.0) / 10.0;

        List<String> matched = requiredSkills.stream()
                .filter(resumeSkills::contains)
                .toList();
        List<String> missing = requiredSkills.stream()
                .filter(s -> !resumeSkills.contains(s))
                .toList();

        return new MatchResult(score, matched, missing);
    }

    private double idf(String skill, List<String> corpusDocs, int n) {
        long df = corpusDocs.stream()
                .filter(doc -> extractor.countOccurrences(skill, doc) > 0)
                .count();
        // Smoothed IDF: always >= 1, rarer skills score higher
        return Math.log((n + 1.0) / (df + 1.0)) + 1.0;
    }

    private double cosine(double[] a, double[] b) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
