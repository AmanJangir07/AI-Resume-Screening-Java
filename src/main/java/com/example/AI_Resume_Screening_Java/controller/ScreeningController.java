package com.example.AI_Resume_Screening_Java.controller;

import com.example.AI_Resume_Screening_Java.model.ScreeningResult;
import com.example.AI_Resume_Screening_Java.service.AiMatcherService;
import com.example.AI_Resume_Screening_Java.service.DatabaseService;
import com.example.AI_Resume_Screening_Java.service.FileParserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
public class ScreeningController {

    @Autowired private FileParserService parserService;
    @Autowired private AiMatcherService matcherService;
    @Autowired private DatabaseService dbService;

        @GetMapping("/")
    public String home(@RequestParam(value = "tab", defaultValue = "dashboard") String tab,
                       HttpSession session, Model model) {
        List<Map<String, String>> resumes = dbService.getAllResumes();
        List<ScreeningResult> dbHistory = dbService.getAllHistory();

        String jobTitle = (String) session.getAttribute("jobTitle");
        if (jobTitle == null) jobTitle = "Software Engineer";
        String jobDescription = (String) session.getAttribute("jobDescription");
        if (jobDescription == null) jobDescription = "";

        @SuppressWarnings("unchecked")
        List<ScreeningResult> rankingList = (List<ScreeningResult>) session.getAttribute("rankingList");
        if (rankingList == null) rankingList = new ArrayList<>();

        // Combine DB history with session ranking so History & Analytics are NEVER blank
        List<ScreeningResult> effectiveHistory = !dbHistory.isEmpty() ? dbHistory : rankingList;
        List<ScreeningResult> chartSource = !rankingList.isEmpty() ? rankingList : dbHistory;

        List<String> chartLabels = new ArrayList<>();
        List<Double> chartMatchScores = new ArrayList<>();
        List<Double> chartSkillScores = new ArrayList<>();
        List<Double> chartContextScores = new ArrayList<>();

        for (ScreeningResult r : chartSource) {
            chartLabels.add(r.getCandidateFile());
            chartMatchScores.add(r.getMatchScore());
            chartSkillScores.add(r.getSkillMatch());
            chartContextScores.add(r.getContextMatch());
        }

        Map<String, Integer> skillFreq = new LinkedHashMap<>();
        for (Map<String, String> res : resumes) {
            String sStr = res.get("skills");
            if (sStr != null && !sStr.equals("None") && !sStr.isEmpty()) {
                for (String s : sStr.split(", ")) {
                    skillFreq.put(s, skillFreq.getOrDefault(s, 0) + 1);
                }
            }
        }

        double topScore = effectiveHistory.stream().mapToDouble(ScreeningResult::getMatchScore).max().orElse(0.0);
        long uniqueJobs = effectiveHistory.stream().map(ScreeningResult::getJobTitle).distinct().count();

        model.addAttribute("activeTab", tab);
        model.addAttribute("resumes", resumes);
        model.addAttribute("history", effectiveHistory);
        model.addAttribute("jobTitle", jobTitle);
        model.addAttribute("jobDescription", jobDescription);
        model.addAttribute("rankingList", rankingList);
        model.addAttribute("topScore", topScore);
        model.addAttribute("uniqueJobs", uniqueJobs);

        model.addAttribute("chartLabels", chartLabels);
        model.addAttribute("chartMatchScores", chartMatchScores);
        model.addAttribute("chartSkillScores", chartSkillScores);
        model.addAttribute("chartContextScores", chartContextScores);
        model.addAttribute("skillNames", new ArrayList<>(skillFreq.keySet()));
        model.addAttribute("skillCounts", new ArrayList<>(skillFreq.values()));

        return "index";
    }


    @PostMapping("/upload-resumes")
    public String uploadResumes(@RequestParam("files") List<MultipartFile> files, RedirectAttributes ra) {
        int count = 0;
        try {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String rawText = parserService.extractText(file);
                    String email = parserService.extractEmail(rawText);
                    String phone = parserService.extractPhone(rawText);
                    Set<String> skills = matcherService.extractSkills(rawText);
                    String skillStr = skills.isEmpty() ? "None" : String.join(", ", skills);

                    dbService.saveResume(file.getOriginalFilename(), rawText, email, phone, skillStr);
                    count++;
                }
            }
            ra.addFlashAttribute("msg", "✅ Successfully processed and saved " + count + " resume(s) to database!");
        } catch (Exception e) {
            ra.addFlashAttribute("err", "❌ Error uploading resumes: " + e.getMessage());
        }
        return "redirect:/?tab=upload";
    }

    @PostMapping("/save-jd")
    public String saveJobDescription(@RequestParam("jobTitle") String jobTitle,
                                     @RequestParam("jobDescription") String jobDescription,
                                     HttpSession session, RedirectAttributes ra) {
        if (jobTitle.trim().isEmpty() || jobDescription.trim().isEmpty()) {
            ra.addFlashAttribute("err", "⚠️ Job Title and Job Description cannot be empty!");
        } else {
            session.setAttribute("jobTitle", jobTitle.trim());
            session.setAttribute("jobDescription", jobDescription.trim());
            ra.addFlashAttribute("msg", "✅ Job Description saved for: " + jobTitle.trim());
        }
        return "redirect:/?tab=jd";
    }

    @PostMapping("/run-ranking")
    public String runRanking(HttpSession session, RedirectAttributes ra) {
        String jobTitle = (String) session.getAttribute("jobTitle");
        String jobDescription = (String) session.getAttribute("jobDescription");
        List<Map<String, String>> savedResumes = dbService.getAllResumes();

        if (savedResumes.isEmpty()) {
            ra.addFlashAttribute("err", "⚠️ Please upload resumes first!");
            return "redirect:/?tab=ranking";
        }
        if (jobDescription == null || jobDescription.trim().isEmpty()) {
            ra.addFlashAttribute("err", "⚠️ Please enter and save a Job Description first!");
            return "redirect:/?tab=ranking";
        }

        List<ScreeningResult> results = new ArrayList<>();
        for (Map<String, String> r : savedResumes) {
            ScreeningResult res = matcherService.evaluate(
                    r.get("filename"), r.get("raw_text"), jobTitle, jobDescription, r.get("email"), r.get("phone")
            );
            dbService.saveResult(res);
            results.add(res);
        }

        results.sort(Comparator.comparingDouble(ScreeningResult::getMatchScore).reversed());
        session.setAttribute("rankingList", results);
        ra.addFlashAttribute("msg", "✅ AI Matching complete! Results saved to Screening History & Analytics.");
        return "redirect:/?tab=ranking";
    }

    @GetMapping("/export-csv")
    public ResponseEntity<byte[]> exportCsv() {
        List<ScreeningResult> all = dbService.getAllHistory();
        StringBuilder sb = new StringBuilder("ID,Job Title,Candidate File,Verdict,Match Score (%),Skill Match (%),Context Match (%),Email,Phone,Matched Skills,Missing Skills,Date\n");
        for (ScreeningResult r : all) {
            sb.append(String.format("%d,\"%s\",\"%s\",\"%s\",%.2f,%.2f,%.2f,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"\n",
                    r.getId(), r.getJobTitle(), r.getCandidateFile(), r.getFitVerdict(),
                    r.getMatchScore(), r.getSkillMatch(), r.getContextMatch(),
                    r.getEmail(), r.getPhone(), r.getMatchedSkills(), r.getMissingSkills(), r.getScreenedAt()));
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=candidate_screening_report.csv")
                .contentType(MediaType.TEXT_PLAIN)
                .body(sb.toString().getBytes());
    }

    @PostMapping("/clear-db")
    public String clearDatabase(HttpSession session, RedirectAttributes ra) {
        dbService.clearAll();
        session.removeAttribute("rankingList");
        ra.addFlashAttribute("msg", "🗑️ All database records cleared.");
        return "redirect:/?tab=history";
    }
}
