package com.example.AI_Resume_Screening_Java.service;

import com.example.AI_Resume_Screening_Java.model.ScreeningResult;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class AiMatcherService {

    private static final List<String> SKILLS_DB = Arrays.asList(
            "java", "spring boot", "python", "javascript", "typescript", "html", "css", "sql",
            "mysql", "postgresql", "mongodb", "machine learning", "deep learning", "nlp",
            "data analysis", "aws", "azure", "docker", "kubernetes", "git", "react", "angular",
            "node.js", "rest api", "microservices", "excel", "power bi", "tableau", "agile", "scrum"
    );

    public Set<String> extractSkills(String text) {
        String lower = text.toLowerCase();
        Set<String> found = new TreeSet<>();
        for (String skill : SKILLS_DB) {
            Pattern p = Pattern.compile("\\b" + Pattern.quote(skill) + "\\b");
            if (p.matcher(lower).find()) {
                found.add(skill);
            }
        }
        return found;
    }

    public double calculateCosineSimilarity(String text1, String text2) {
        Map<String, Integer> freq1 = getWordFrequencies(text1);
        Map<String, Integer> freq2 = getWordFrequencies(text2);

        Set<String> allWords = new HashSet<>(freq1.keySet());
        allWords.addAll(freq2.keySet());

        double dotProduct = 0.0, norm1 = 0.0, norm2 = 0.0;
        for (String word : allWords) {
            int v1 = freq1.getOrDefault(word, 0);
            int v2 = freq2.getOrDefault(word, 0);
            dotProduct += v1 * v2;
            norm1 += v1 * v1;
            norm2 += v2 * v2;
        }
        if (norm1 == 0 || norm2 == 0) return 0.0;
        return Math.round((dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2))) * 10000.0) / 100.0;
    }

    private Map<String, Integer> getWordFrequencies(String text) {
        Map<String, Integer> map = new HashMap<>();
        String cleaned = text.toLowerCase().replaceAll("[^a-zA-Z\\s]", " ");
        for (String token : cleaned.split("\\s+")) {
            if (token.length() > 2) {
                map.put(token, map.getOrDefault(token, 0) + 1);
            }
        }
        return map;
    }

    public ScreeningResult evaluate(String fileName, String resumeText, String jobTitle, String jdText, String email, String phone) {
        Set<String> resSkills = extractSkills(resumeText);
        Set<String> jdSkills = extractSkills(jdText);

        Set<String> matched = new TreeSet<>(resSkills);
        matched.retainAll(jdSkills);

        Set<String> missing = new TreeSet<>(jdSkills);
        missing.removeAll(resSkills);

        double contextScore = calculateCosineSimilarity(resumeText, jdText);
        double skillScore = jdSkills.isEmpty() ? contextScore : ((double) matched.size() / jdSkills.size()) * 100.0;
        skillScore = Math.round(skillScore * 100.0) / 100.0;

        double finalScore = Math.round(((0.6 * skillScore) + (0.4 * contextScore)) * 100.0) / 100.0;

        String verdict;
        if (finalScore >= 75) verdict = "🟢 Strong Fit (Shortlist)";
        else if (finalScore >= 50) verdict = "🟡 Moderate Fit (Review)";
        else verdict = "🔴 Low Fit (Mismatch)";

        ScreeningResult res = new ScreeningResult();
        res.setCandidateFile(fileName);
        res.setJobTitle(jobTitle);
        res.setFitVerdict(verdict);
        res.setMatchScore(finalScore);
        res.setSkillMatch(skillScore);
        res.setContextMatch(contextScore);
        res.setEmail(email);
        res.setPhone(phone);
        res.setMatchedSkills(matched.isEmpty() ? "None" : String.join(", ", matched));
        res.setMissingSkills(missing.isEmpty() ? "None" : String.join(", ", missing));
        return res;
    }
}
