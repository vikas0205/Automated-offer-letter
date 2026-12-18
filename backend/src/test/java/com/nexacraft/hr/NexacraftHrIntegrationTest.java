package com.nexacraft.hr;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexacraft.hr.compensation.CompensationService;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import com.nexacraft.hr.department.Designation;
import com.nexacraft.hr.department.DesignationRepository;
import com.nexacraft.hr.template.OfferLetterTemplate;
import com.nexacraft.hr.template.OfferLetterTemplateRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NexacraftHrIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired DepartmentRepository departmentRepository;
    @Autowired DesignationRepository designationRepository;
    @Autowired OfferLetterTemplateRepository templateRepository;
    @Autowired CompensationService compensationService;

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.get("data").get("accessToken").asText();
    }

    @Test
    void compensationCalculationsWorkAccurately() {
        // Telecaller Final Slab Rate: 15 conversions -> 11-20 slab -> 15 * 400 = 6000
        var finalSlabRes = compensationService.calculate(new CompensationService.CalculateRequest(
                null, "CONVERSION_BASED", null, null, null, null, null,
                null, null, 15, "FINAL_SLAB_RATE_ALL",
                List.of(
                        new CompensationService.SlabInput(1, 1, 10, new BigDecimal("300"), BigDecimal.ZERO, "1-10"),
                        new CompensationService.SlabInput(2, 11, 20, new BigDecimal("400"), BigDecimal.ZERO, "11-20")
                )
        ));
        assertThat(finalSlabRes.totalPayout()).isEqualByComparingTo("6000.00");
        assertThat(finalSlabRes.calculationMethod()).isEqualTo("FINAL_SLAB_RATE_ALL");

        // Telecaller Progressive Slab: 10*300 + 5*400 = 5000
        var progRes = compensationService.calculate(new CompensationService.CalculateRequest(
                null, "CONVERSION_BASED", null, null, null, null, null,
                null, null, 15, "PROGRESSIVE_SLAB",
                List.of(
                        new CompensationService.SlabInput(1, 1, 10, new BigDecimal("300"), BigDecimal.ZERO, "1-10"),
                        new CompensationService.SlabInput(2, 11, 20, new BigDecimal("400"), BigDecimal.ZERO, "11-20")
                )
        ));
        assertThat(progRes.totalPayout()).isEqualByComparingTo("5000.00");

        // Freelance HR 12% Commission: 100,000 * 12% = 12,000
        var commRes = compensationService.calculate(new CompensationService.CalculateRequest(
                null, "COMMISSION_BASED", null, null, null, null, null,
                new BigDecimal("12"), new BigDecimal("100000"), null, null, null
        ));
        assertThat(commRes.totalPayout()).isEqualByComparingTo("12000.00");
    }

    @Test
    void fullEndToEndWorkflowAcrossAllThreeDepartmentsAndRbac() throws Exception {
        String adminToken = login("admin@nexacraft.com", "Admin@12345");

        Department techDept = departmentRepository.findByCode("TECHNICAL").orElseThrow();
        Department hrDept = departmentRepository.findByCode("FREELANCE_HR").orElseThrow();
        Department telDept = departmentRepository.findByCode("TELECALLER").orElseThrow();

        Designation aiSwDev = designationRepository.findByCode("TECH_AI_SW").orElseThrow();
        Designation hrTl = designationRepository.findByCode("HR_FREELANCE_TL").orElseThrow();
        Designation telSales = designationRepository.findByCode("TEL_SALES").orElseThrow();

        OfferLetterTemplate techTpl = templateRepository.findByCode("TPL_TECH_DEFAULT").orElseThrow();

        // Create a TECHNICAL_HR user and an APPROVER user to verify RBAC
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Tech Recruiter",
                                "email", "tech.hr@nexacraft.com",
                                "password", "TechHr@12345",
                                "departmentId", techDept.getId(),
                                "roleCodes", List.of("TECHNICAL_HR")
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Offer Approver",
                                "email", "approver@nexacraft.com",
                                "password", "Approver@12345",
                                "roleCodes", List.of("APPROVER")
                        ))))
                .andExpect(status().isOk());

        String techHrToken = login("tech.hr@nexacraft.com", "TechHr@12345");
        String approverToken = login("approver@nexacraft.com", "Approver@12345");

        // 1. Register Technical Candidate via TECHNICAL_HR
        MvcResult techCandRes = mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + techHrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Aarav Sharma",
                                "email", "aarav.sharma@example.com",
                                "phone", "9876543210",
                                "departmentId", techDept.getId(),
                                "designationId", aiSwDev.getId(),
                                "qualification", "B.Tech CSE",
                                "employmentPreference", "Full-Time",
                                "workMode", "Hybrid",
                                "status", "SELECTED"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode techCand = objectMapper.readTree(techCandRes.getResponse().getContentAsString()).get("data");
        long techCandId = techCand.get("id").asLong();
        assertThat(techCand.get("candidateCode").asText()).startsWith("NEX");

        // Duplicate candidate detection (same email / phone -> 409)
        mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + techHrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Duplicate Candidate",
                                "email", "aarav.sharma@example.com",
                                "phone", "9876543210",
                                "departmentId", techDept.getId()
                        ))))
                .andExpect(status().isConflict());

        // TECHNICAL_HR cannot register candidate in TELECALLER department
        mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + techHrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Cross Dept Candidate",
                                "email", "cross@example.com",
                                "phone", "9111111111",
                                "departmentId", telDept.getId()
                        ))))
                .andExpect(status().isForbidden());

        // 2. Create Technical Offer Draft
        Map<String, Object> techOfferReq = Map.ofEntries(
                Map.entry("candidateId", techCandId),
                Map.entry("departmentId", techDept.getId()),
                Map.entry("designationId", aiSwDev.getId()),
                Map.entry("templateId", techTpl.getId()),
                Map.entry("employmentType", "Full-Time"),
                Map.entry("workMode", "Hybrid"),
                Map.entry("joiningDate", LocalDate.now().plusDays(15).toString()),
                Map.entry("workLocation", "Bengaluru"),
                Map.entry("workingDays", "5 Days"),
                Map.entry("workingHours", "9:30 AM - 6:30 PM"),
                Map.entry("reportingManager", "CTO"),
                Map.entry("reportingAuthority", "Director"),
                Map.entry("probationPeriod", "3 Months"),
                Map.entry("noticePeriod", "30 Days"),
                Map.entry("subjectLine", "Offer of Employment for AI Software Developer"),
                Map.entry("introText", "Welcome {{candidateName}} to NexaCraft."),
                Map.entry("compensation", Map.of(
                        "structureName", "Technical Full-Time",
                        "compensationType", "ANNUAL_CTC",
                        "currency", "INR",
                        "monthlySalary", 50000,
                        "annualCtc", 600000,
                        "paymentFrequency", "MONTHLY"
                )),
                Map.entry("responsibilities", List.of(
                        Map.of("title", "AI Engineering", "description", "Build and deploy AI software services.")
                )),
                Map.entry("sections", List.of(
                        Map.of("sectionKey", "RESPONSIBILITIES", "sectionTitle", "Roles & Responsibilities", "content", "{{responsibilitiesList}}", "sortOrder", 1, "enabled", true, "pageBreakBefore", false),
                        Map.of("sectionKey", "CONFIDENTIALITY", "sectionTitle", "Confidentiality", "content", "Strict IP protection applies.", "sortOrder", 2, "enabled", true, "pageBreakBefore", true)
                ))
        );

        // Omitting required Candidate & Employment fields must return 400 (Offer Expiry Date stays optional)
        mockMvc.perform(post("/api/offers")
                        .header("Authorization", "Bearer " + techHrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "candidateId", techCandId,
                                "departmentId", techDept.getId(),
                                "employmentType", "Full-Time",
                                "compensation", Map.of("structureName", "X", "compensationType", "ANNUAL_CTC", "currency", "INR"),
                                "responsibilities", List.of(),
                                "sections", List.of()
                        ))))
                .andExpect(status().isBadRequest());

        MvcResult techOfferRes = mockMvc.perform(post("/api/offers")
                        .header("Authorization", "Bearer " + techHrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(techOfferReq)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode techOffer = objectMapper.readTree(techOfferRes.getResponse().getContentAsString()).get("data");
        long techOfferId = techOffer.get("id").asLong();
        String originalOfferNumber = techOffer.get("offerNumber").asText();
        assertThat(originalOfferNumber).startsWith("NC-TECH-");
        String assignedEmployeeCode = techOffer.get("employeeCode").asText();
        assertThat(assignedEmployeeCode).matches("NC-OFF-\\d{4}-\\d{4}");
        assertThat(techOffer.get("renderedHtml").asText()).contains(assignedEmployeeCode);
        assertThat(techOffer.get("renderedHtml").asText()).contains("/company/branding-asset/logo");

        mockMvc.perform(get("/api/company/branding-asset/logo"))
                .andExpect(status().isOk());

        // Submit for approval
        mockMvc.perform(post("/api/offers/" + techOfferId + "/submit")
                        .header("Authorization", "Bearer " + techHrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        // TECHNICAL_HR cannot approve or issue!
        mockMvc.perform(post("/api/offers/" + techOfferId + "/approve")
                        .header("Authorization", "Bearer " + techHrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // APPROVER rejects first with comments, then revised & resubmitted, then approved
        mockMvc.perform(post("/api/offers/" + techOfferId + "/reject")
                        .header("Authorization", "Bearer " + approverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Please adjust probation clause\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"));

        mockMvc.perform(put("/api/offers/" + techOfferId)
                        .header("Authorization", "Bearer " + techHrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(techOfferReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.currentVersion").value(2));

        mockMvc.perform(post("/api/offers/" + techOfferId + "/submit")
                        .header("Authorization", "Bearer " + techHrToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/offers/" + techOfferId + "/approve")
                        .header("Authorization", "Bearer " + approverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Approved for issue\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // APPROVER cannot issue (only SUPER_ADMIN / HR_ADMIN)
        mockMvc.perform(post("/api/offers/" + techOfferId + "/issue")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isForbidden());

        // SUPER_ADMIN issues official offer
        mockMvc.perform(post("/api/offers/" + techOfferId + "/issue")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ISSUED"))
                .andExpect(jsonPath("$.data.hasPdf").value(true))
                .andExpect(jsonPath("$.data.hasDocx").value(true));

        // Download PDF and DOCX bytes and verify headers
        MvcResult pdfRes = mockMvc.perform(get("/api/offers/" + techOfferId + "/download/pdf")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(pdfRes.getResponse().getContentAsByteArray()).startsWith("%PDF".getBytes());

        MvcResult docxRes = mockMvc.perform(get("/api/offers/" + techOfferId + "/download/docx")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(docxRes.getResponse().getContentAsByteArray()).startsWith("PK".getBytes());

        // Update template and verify issued offer snapshot remains unchanged!
        mockMvc.perform(put("/api/templates/" + techTpl.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Updated Tech Template Name",
                                "departmentId", techDept.getId(),
                                "headerTitle", "CHANGED HEADER",
                                "subjectTemplate", "CHANGED SUBJECT",
                                "introText", "CHANGED INTRO"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/offers/" + techOfferId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.offer.introText").value("Welcome {{candidateName}} to NexaCraft."))
                .andExpect(jsonPath("$.data.offer.templateVersionUsed").value(techTpl.getCurrentVersion()));

        // Record candidate acceptance & convert to Employee
        mockMvc.perform(post("/api/offers/" + techOfferId + "/accept")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"acceptanceStatus\":\"ACCEPTED\",\"comments\":\"Happy to join\",\"onboardingCompleted\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"));

        MvcResult empRes = mockMvc.perform(post("/api/employees/from-candidate/" + techCandId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode emp = objectMapper.readTree(empRes.getResponse().getContentAsString()).get("data");
        assertThat(emp.get("employeeCode").asText()).matches("NC-OFF-\\d{4}-\\d{4}");
        assertThat(emp.get("employeeCode").asText()).isEqualTo(assignedEmployeeCode);

        // Duplicate employee creation from same offer must fail with 409
        mockMvc.perform(post("/api/employees/from-candidate/" + techCandId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        // 3. Freelance HR & Telecaller Candidates + Offers + Dashboard + Reports
        MvcResult hrCandRes = mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Priya Nair",
                                "email", "priya.nair@example.com",
                                "phone", "9876500001",
                                "departmentId", hrDept.getId(),
                                "designationId", hrTl.getId(),
                                "employmentPreference", "Freelance",
                                "workMode", "100% Work From Home",
                                "status", "SELECTED"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long hrCandId = objectMapper.readTree(hrCandRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        mockMvc.perform(post("/api/offers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("candidateId", hrCandId),
                                Map.entry("departmentId", hrDept.getId()),
                                Map.entry("designationId", hrTl.getId()),
                                Map.entry("employmentType", "Freelance"),
                                Map.entry("workMode", "100% Work From Home"),
                                Map.entry("workLocation", "Remote / Work From Home"),
                                Map.entry("joiningDate", LocalDate.now().plusDays(10).toString()),
                                Map.entry("workingDays", "5-6 Days per Week"),
                                Map.entry("workingHours", "Flexible / Daily Reporting"),
                                Map.entry("reportingManager", "HR Operations Lead"),
                                Map.entry("reportingAuthority", "Management"),
                                Map.entry("probationPeriod", "1 Month"),
                                Map.entry("noticePeriod", "15 Calendar Days"),
                                Map.entry("subjectLine", "Freelance Appointment and Offer Letter"),
                                Map.entry("introText", "Welcome to NexaCraft Freelance HR Team."),
                                Map.entry("compensation", Map.of(
                                        "structureName", "Freelance 12% Commission",
                                        "compensationType", "COMMISSION_BASED",
                                        "currency", "INR",
                                        "commissionPercentage", 12,
                                        "paymentFrequency", "MONTHLY"
                                )),
                                Map.entry("responsibilities", List.of(Map.of("title", "Team Formation", "description", "Recruit 10-member HR team."))),
                                Map.entry("sections", List.of(Map.of("sectionKey", "COMMISSION", "sectionTitle", "Commission", "content", "{{compensationSummary}}", "sortOrder", 1, "enabled", true, "pageBreakBefore", false)))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.offerNumber").value(org.hamcrest.Matchers.startsWith("NC-HR-")));

        MvcResult telCandRes = mockMvc.perform(post("/api/candidates")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Rohan Verma",
                                "email", "rohan.verma@example.com",
                                "phone", "9876500002",
                                "departmentId", telDept.getId(),
                                "designationId", telSales.getId(),
                                "employmentPreference", "Performance-Based",
                                "workMode", "Work From Home",
                                "status", "SELECTED"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long telCandId = objectMapper.readTree(telCandRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        mockMvc.perform(post("/api/offers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("candidateId", telCandId),
                                Map.entry("departmentId", telDept.getId()),
                                Map.entry("designationId", telSales.getId()),
                                Map.entry("employmentType", "Performance-Based"),
                                Map.entry("workMode", "Work From Home"),
                                Map.entry("workLocation", "Work From Home"),
                                Map.entry("joiningDate", LocalDate.now().plusDays(7).toString()),
                                Map.entry("workingDays", "6 Days per Week"),
                                Map.entry("workingHours", "5:00 PM - 9:00 PM"),
                                Map.entry("reportingManager", "Sales Team Lead"),
                                Map.entry("reportingAuthority", "Head of Sales"),
                                Map.entry("probationPeriod", "15 Days Training"),
                                Map.entry("noticePeriod", "15 Calendar Days"),
                                Map.entry("subjectLine", "Offer of Employment for Telecaller - Sales"),
                                Map.entry("introText", "Welcome to NexaCraft Telecaller Sales Team."),
                                Map.entry("compensation", Map.of(
                                        "structureName", "Telecaller Slabs",
                                        "compensationType", "CONVERSION_BASED",
                                        "currency", "INR",
                                        "conversionCalculationMethod", "FINAL_SLAB_RATE_ALL",
                                        "slabs", List.of(
                                                Map.of("slabOrder", 1, "minUnits", 1, "maxUnits", 10, "ratePerUnit", 300),
                                                Map.of("slabOrder", 2, "minUnits", 11, "maxUnits", 20, "ratePerUnit", 400)
                                        )
                                )),
                                Map.entry("responsibilities", List.of(Map.of("title", "Sales Calling", "description", "Contact prospects and close conversions."))),
                                Map.entry("sections", List.of(Map.of("sectionKey", "COMP", "sectionTitle", "Slabs", "content", "{{compensationSummary}}", "sortOrder", 1, "enabled", true, "pageBreakBefore", false)))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.offerNumber").value(org.hamcrest.Matchers.startsWith("NC-TEL-")));

        // Verify real DB Dashboard Summary, Specification search endpoints & Reports
        mockMvc.perform(get("/api/dashboard/summary").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statistics.totalCandidates").value(3))
                .andExpect(jsonPath("$.data.statistics.totalEmployees").value(1));

        mockMvc.perform(get("/api/candidates?archived=false&size=50").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3));
        mockMvc.perform(get("/api/candidates?archived=false&search=Priya&status=OFFER_DRAFTED")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/offers?size=50").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3));
        mockMvc.perform(get("/api/offers?search=Priya").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/employees?size=50").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/audit-logs?size=50").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").isNumber());

        mockMvc.perform(get("/api/reports/recruitment/export?format=xlsx").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/reports/offers/export?format=pdf").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
