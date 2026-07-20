package com.clinic.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Examination {
    private Integer id;
    private Integer patientId;
    private String examiner;
    private LocalDate examinationDate;
    private String type;
    private String diagnosis;
    private String findings;
    private String therapy;
    private LocalDateTime createdAt;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getPatientId() { return patientId; }
    public void setPatientId(Integer patientId) { this.patientId = patientId; }

    public String getExaminer() { return examiner; }
    public void setExaminer(String examiner) { this.examiner = examiner; }

    public LocalDate getExaminationDate() { return examinationDate; }
    public void setExaminationDate(LocalDate examinationDate) { this.examinationDate = examinationDate; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }

    public String getFindings() { return findings; }
    public void setFindings(String findings) { this.findings = findings; }

    public String getTherapy() { return therapy; }
    public void setTherapy(String therapy) { this.therapy = therapy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
