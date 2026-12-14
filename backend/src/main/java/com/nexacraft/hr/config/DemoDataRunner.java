package com.nexacraft.hr.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexacraft.hr.candidate.Candidate;
import com.nexacraft.hr.candidate.CandidateRepository;
import com.nexacraft.hr.company.DocumentSequenceService;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import com.nexacraft.hr.department.Designation;
import com.nexacraft.hr.department.DesignationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
@Profile("!test")
@Order(2)
public class DemoDataRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataRunner.class);

    private final CandidateRepository candidateRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final DocumentSequenceService sequenceService;
    private final ObjectMapper objectMapper;

    public DemoDataRunner(
            CandidateRepository candidateRepository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            DocumentSequenceService sequenceService,
            ObjectMapper objectMapper
    ) {
        this.candidateRepository = candidateRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.sequenceService = sequenceService;
        this.objectMapper = objectMapper;
    }

    private record DemoCandidateSeed(
            String fullName,
            String email,
            String phone,
            String address,
            String departmentCode,
            String designationCode,
            String qualification,
            String collegeUniversity,
            Integer graduationYear,
            BigDecimal experienceYears,
            String employmentPreference,
            String workMode,
            String availability,
            LocalDate availableJoiningDate,
            String candidateSource,
            String status,
            String selectionStatus,
            String interviewFeedback,
            Map<String, Object> profile
    ) {}

    @Override
    @Transactional
    public void run(String... args) {
        List<DemoCandidateSeed> seeds = List.of(
                new DemoCandidateSeed(
                        "Aarav Sharma",
                        "aarav.sharma@nexacraft-demo.in",
                        "+919842101101",
                        "RS Puram, Coimbatore, Tamil Nadu",
                        "TECHNICAL",
                        "TECH_AI_SW",
                        "B.E. Computer Science & Engineering",
                        "PSG College of Technology",
                        2024,
                        new BigDecimal("1.5"),
                        "Full-Time",
                        "Hybrid",
                        "Immediate / 15 Days",
                        LocalDate.now().plusDays(15),
                        "Referral",
                        "SELECTED",
                        "SELECTED",
                        "Strong Python, LLM integration, and Spring Boot backend fundamentals.",
                        Map.of(
                                "technicalSkills", "Python, Spring Boot, React, TypeScript, REST APIs",
                                "programmingLanguages", "Java, Python, TypeScript",
                                "frameworks", "Spring Boot, FastAPI, React",
                                "databaseKnowledge", "PostgreSQL, Redis",
                                "github", "https://github.com/aarav-sharma-demo",
                                "linkedin", "https://linkedin.com/in/aarav-sharma-demo"
                        )
                ),
                new DemoCandidateSeed(
                        "Karthik Subramanian",
                        "karthik.subramanian@nexacraft-demo.in",
                        "+919842101102",
                        "Chennimalai Road, Erode, Tamil Nadu",
                        "TECHNICAL",
                        "TECH_JAVA_FS",
                        "B.Tech Information Technology",
                        "Bannari Amman Institute of Technology",
                        2023,
                        new BigDecimal("2.0"),
                        "Full-Time",
                        "On-Site",
                        "Immediate",
                        LocalDate.now().plusDays(10),
                        "Direct Portal",
                        "SELECTED",
                        "SELECTED",
                        "Solid Java 21, Spring Security, JPA, and React architecture skills.",
                        Map.of(
                                "technicalSkills", "Java 21, Spring Boot, PostgreSQL, React, Docker",
                                "programmingLanguages", "Java, JavaScript, SQL",
                                "frameworks", "Spring Boot, Hibernate, React",
                                "databaseKnowledge", "PostgreSQL, MySQL",
                                "github", "https://github.com/karthik-subramanian-demo"
                        )
                ),
                new DemoCandidateSeed(
                        "Divya Krishnan",
                        "divya.krishnan@nexacraft-demo.in",
                        "+919842101103",
                        "Perundurai, Erode, Tamil Nadu",
                        "TECHNICAL",
                        "TECH_TRAINEE",
                        "B.E. Electronics & Communication",
                        "Kongu Engineering College",
                        2025,
                        BigDecimal.ZERO,
                        "Trainee",
                        "On-Site",
                        "Immediate",
                        LocalDate.now().plusDays(7),
                        "Campus Drive",
                        "INTERVIEWED",
                        "PENDING",
                        "Good problem-solving ability; recommended for Trainee Software Developer track.",
                        Map.of(
                                "technicalSkills", "Java, HTML, CSS, React Basics, SQL",
                                "programmingLanguages", "Java, C++",
                                "internshipExperience", "6-month Web Development Intern"
                        )
                ),
                new DemoCandidateSeed(
                        "Priya Dharshini",
                        "priya.dharshini@nexacraft-demo.in",
                        "+919842102101",
                        "T. Nagar, Chennai, Tamil Nadu",
                        "FREELANCE_HR",
                        "HR_FREELANCE_TL",
                        "MBA Human Resource Management",
                        "University of Madras",
                        2021,
                        new BigDecimal("3.0"),
                        "Freelance",
                        "100% Work From Home",
                        "Immediate",
                        LocalDate.now().plusDays(7),
                        "LinkedIn",
                        "SELECTED",
                        "SELECTED",
                        "Experienced in managing 10+ freelance recruiters and product sales coordination.",
                        Map.of(
                                "hrExperience", "3 Years in Talent Acquisition & HR Operations",
                                "recruitmentExperience", "Technical and Non-Technical hiring across Tamil Nadu",
                                "candidateSourcingExperience", "LinkedIn, Naukri, Campus & Referral Networks",
                                "communicationSkills", "English, Tamil (Fluent)",
                                "teamManagementExperience", "Led 12-member remote recruitment team",
                                "recruitmentTargets", "10+ monthly onboarding closures",
                                "expectedCommission", "12% on eligible verified team product sales",
                                "workAvailability", "5-6 Days per Week, Flexible Remote"
                        )
                ),
                new DemoCandidateSeed(
                        "Sneha Menon",
                        "sneha.menon@nexacraft-demo.in",
                        "+919842102102",
                        "Edappally, Kochi, Kerala",
                        "FREELANCE_HR",
                        "HR_FREELANCE_REC",
                        "BBA Human Resources",
                        "MG University",
                        2023,
                        new BigDecimal("1.5"),
                        "Commission-Based",
                        "100% Work From Home",
                        "Immediate",
                        LocalDate.now().plusDays(10),
                        "Job Board",
                        "SCREENING",
                        "PENDING",
                        "Strong candidate screening and interview scheduling track record.",
                        Map.of(
                                "hrExperience", "1.5 Years Recruitment Sourcing",
                                "candidateSourcingExperience", "Naukri, LinkedIn, Social Channels",
                                "communicationSkills", "English, Malayalam, Tamil",
                                "workAvailability", "5 Days per Week Remote"
                        )
                ),
                new DemoCandidateSeed(
                        "Rohan Verma",
                        "rohan.verma@nexacraft-demo.in",
                        "+919842103101",
                        "Indiranagar, Bengaluru, Karnataka",
                        "TELECALLER",
                        "TEL_SALES",
                        "B.Com Commerce",
                        "Bangalore University",
                        2023,
                        new BigDecimal("1.5"),
                        "Performance-Based",
                        "Work From Home",
                        "5:00 PM - 9:00 PM IST",
                        LocalDate.now().plusDays(5),
                        "Walk-In / Referral",
                        "SELECTED",
                        "SELECTED",
                        "Persuasive outbound caller with consistent conversion closing record.",
                        Map.of(
                                "languagesKnown", "English, Hindi, Kannada",
                                "communicationSkills", "Clear outbound pitch and objection handling",
                                "callingExperience", "1.5 Years SaaS & EdTech Outbound Calling",
                                "salesExperience", "15-25 monthly verified conversions",
                                "leadGenerationExperience", "Cold calling and product demo scheduling",
                                "availableWorkingHours", "5:00 PM - 9:00 PM IST",
                                "expectedCompensation", "Performance-Based Conversion Slabs"
                        )
                ),
                new DemoCandidateSeed(
                        "Kavya Natarajan",
                        "kavya.natarajan@nexacraft-demo.in",
                        "+919842103102",
                        "Fairlands, Salem, Tamil Nadu",
                        "TELECALLER",
                        "TEL_CS_EXEC",
                        "B.A. English Literature",
                        "Periyar University",
                        2024,
                        new BigDecimal("1.0"),
                        "Part-Time",
                        "Work From Home",
                        "5:00 PM - 9:00 PM IST",
                        LocalDate.now().plusDays(7),
                        "Referral",
                        "INTERVIEW_SCHEDULED",
                        "PENDING",
                        "Articulate customer handling skills in Tamil and English.",
                        Map.of(
                                "languagesKnown", "Tamil, English",
                                "communicationSkills", "Warm customer support and follow-up cadence",
                                "callingExperience", "1 Year Customer Support",
                                "customerHandlingExperience", "Ticket resolution and onboarding calls",
                                "availableWorkingHours", "Evening Shift (5:00 PM - 9:00 PM)"
                        )
                )
        );

        int inserted = 0;
        for (DemoCandidateSeed seed : seeds) {
            if (candidateRepository.existsByEmailIgnoreCase(seed.email()) || candidateRepository.existsByPhone(seed.phone())) {
                continue;
            }
            Department dept = departmentRepository.findByCode(seed.departmentCode()).orElse(null);
            if (dept == null) continue;
            Designation desig = designationRepository.findByCode(seed.designationCode()).orElse(null);

            Candidate c = new Candidate();
            c.setCandidateCode(sequenceService.nextCandidateCode());
            c.setFullName(seed.fullName());
            c.setEmail(seed.email());
            c.setPhone(seed.phone());
            c.setAddress(seed.address());
            c.setDepartment(dept);
            c.setDesignation(desig);
            c.setQualification(seed.qualification());
            c.setCollegeUniversity(seed.collegeUniversity());
            c.setGraduationYear(seed.graduationYear());
            c.setExperienceYears(seed.experienceYears());
            c.setEmploymentPreference(seed.employmentPreference());
            c.setWorkMode(seed.workMode());
            c.setAvailability(seed.availability());
            c.setAvailableJoiningDate(seed.availableJoiningDate());
            c.setRegistrationDate(LocalDate.now());
            c.setCandidateSource(seed.candidateSource());
            c.setStatus(seed.status());
            c.setSelectionStatus(seed.selectionStatus());
            c.setInterviewFeedback(seed.interviewFeedback());
            try {
                c.setDepartmentProfileJson(objectMapper.writeValueAsString(seed.profile()));
            } catch (Exception ignored) {
                c.setDepartmentProfileJson("{}");
            }
            candidateRepository.save(c);
            inserted++;
        }

        if (inserted > 0) {
            log.info("Seeded {} demo candidates across Technical, Freelance HR, and Telecaller departments", inserted);
        }
    }
}
