package com.example.AI_Resume_Screening_Java.model;

public class ScreeningResult {
    private int id;
    private String candidateFile;
    private String jobTitle;
    private String fitVerdict;
    private double matchScore;
    private double skillMatch;
    private double contextMatch;
    private String email;
    private String phone;
    private String matchedSkills;
    private String missingSkills;
    private String screenedAt;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getCandidateFile() { return candidateFile; }
    public void setCandidateFile(String candidateFile) { this.candidateFile = candidateFile; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public String getFitVerdict() { return fitVerdict; }
    public void setFitVerdict(String fitVerdict) { this.fitVerdict = fitVerdict; }
    public double getMatchScore() { return matchScore; }
    public void setMatchScore(double matchScore) { this.matchScore = matchScore; }
    public double getSkillMatch() { return skillMatch; }
    public void setSkillMatch(double skillMatch) { this.skillMatch = skillMatch; }
    public double getContextMatch() { return contextMatch; }
    public void setContextMatch(double contextMatch) { this.contextMatch = contextMatch; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getMatchedSkills() { return matchedSkills; }
    public void setMatchedSkills(String matchedSkills) { this.matchedSkills = matchedSkills; }
    public String getMissingSkills() { return missingSkills; }
    public void setMissingSkills(String missingSkills) { this.missingSkills = missingSkills; }
    public String getScreenedAt() { return screenedAt; }
    public void setScreenedAt(String screenedAt) { this.screenedAt = screenedAt; }
}
