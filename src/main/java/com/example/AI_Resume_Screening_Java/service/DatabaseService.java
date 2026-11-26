package com.example.AI_Resume_Screening_Java.service;

import com.example.AI_Resume_Screening_Java.model.ScreeningResult;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DatabaseService {

    private static final String DB_URL = "jdbc:sqlite:ai_resume_java.db";

    @PostConstruct
    public void init() {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS resumes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    filename TEXT UNIQUE,
                    raw_text TEXT,
                    email TEXT,
                    phone TEXT,
                    skills TEXT,
                    uploaded_at TEXT
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS screening_results (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    job_title TEXT,
                    candidate_file TEXT,
                    fit_verdict TEXT,
                    match_score REAL,
                    skill_match REAL,
                    context_match REAL,
                    email TEXT,
                    phone TEXT,
                    matched_skills TEXT,
                    missing_skills TEXT,
                    screened_at TEXT
                )
            """);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void saveResume(String filename, String rawText, String email, String phone, String skills) {
        String sql = """
            INSERT OR REPLACE INTO resumes (filename, raw_text, email, phone, skills, uploaded_at)
            VALUES (?, ?, ?, ?, ?, ?)
        """;
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, filename);
            ps.setString(2, rawText);
            ps.setString(3, email);
            ps.setString(4, phone);
            ps.setString(5, skills);
            ps.setString(6, now);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Map<String, String>> getAllResumes() {
        List<Map<String, String>> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM resumes ORDER BY id DESC")) {
            while (rs.next()) {
                Map<String, String> map = new HashMap<>();
                map.put("filename", rs.getString("filename"));
                map.put("raw_text", rs.getString("raw_text"));
                map.put("email", rs.getString("email"));
                map.put("phone", rs.getString("phone"));
                map.put("skills", rs.getString("skills"));
                map.put("uploaded_at", rs.getString("uploaded_at"));
                list.add(map);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void saveResult(ScreeningResult r) {
        String sql = """
            INSERT INTO screening_results (job_title, candidate_file, fit_verdict, match_score, skill_match, context_match, email, phone, matched_skills, missing_skills, screened_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getJobTitle());
            ps.setString(2, r.getCandidateFile());
            ps.setString(3, r.getFitVerdict());
            ps.setDouble(4, r.getMatchScore());
            ps.setDouble(5, r.getSkillMatch());
            ps.setDouble(6, r.getContextMatch());
            ps.setString(7, r.getEmail());
            ps.setString(8, r.getPhone());
            ps.setString(9, r.getMatchedSkills());
            ps.setString(10, r.getMissingSkills());
            ps.setString(11, now);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<ScreeningResult> getAllHistory() {
        List<ScreeningResult> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM screening_results ORDER BY id DESC")) {
            while (rs.next()) {
                ScreeningResult r = new ScreeningResult();
                r.setId(rs.getInt("id"));
                r.setJobTitle(rs.getString("job_title"));
                r.setCandidateFile(rs.getString("candidate_file"));
                r.setFitVerdict(rs.getString("fit_verdict"));
                r.setMatchScore(rs.getDouble("match_score"));
                r.setSkillMatch(rs.getDouble("skill_match"));
                r.setContextMatch(rs.getDouble("context_match"));
                r.setEmail(rs.getString("email"));
                r.setPhone(rs.getString("phone"));
                r.setMatchedSkills(rs.getString("matched_skills"));
                r.setMissingSkills(rs.getString("missing_skills"));
                r.setScreenedAt(rs.getString("screened_at"));
                list.add(r);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void clearAll() {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM resumes");
            stmt.execute("DELETE FROM screening_results");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
