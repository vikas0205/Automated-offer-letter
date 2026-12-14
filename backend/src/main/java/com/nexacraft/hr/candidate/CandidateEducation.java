package com.nexacraft.hr.candidate;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "candidate_education")
public class CandidateEducation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "candidate_id", nullable = false)
    private Long candidateId;

    @Column(nullable = false, length = 150)
    private String degree;

    @Column(nullable = false, length = 200)
    private String institution;

    @Column(length = 150)
    private String specialization;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(name = "grade_or_percentage", length = 50)
    private String gradeOrPercentage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getCandidateId() { return candidateId; }
    public void setCandidateId(Long candidateId) { this.candidateId = candidateId; }
    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }
    public String getInstitution() { return institution; }
    public void setInstitution(String institution) { this.institution = institution; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }
    public String getGradeOrPercentage() { return gradeOrPercentage; }
    public void setGradeOrPercentage(String gradeOrPercentage) { this.gradeOrPercentage = gradeOrPercentage; }
}
