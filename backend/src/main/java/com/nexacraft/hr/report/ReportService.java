package com.nexacraft.hr.report;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.nexacraft.hr.candidate.Candidate;
import com.nexacraft.hr.candidate.CandidateRepository;
import com.nexacraft.hr.company.CompanySettings;
import com.nexacraft.hr.company.CompanySettingsRepository;
import com.nexacraft.hr.employee.Employee;
import com.nexacraft.hr.employee.EmployeeRepository;
import com.nexacraft.hr.offer.OfferLetter;
import com.nexacraft.hr.offer.OfferLetterRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

@Service
public class ReportService {
    private final CandidateRepository candidateRepository;
    private final OfferLetterRepository offerRepository;
    private final EmployeeRepository employeeRepository;
    private final CompanySettingsRepository companySettingsRepository;

    public ReportService(
            CandidateRepository candidateRepository,
            OfferLetterRepository offerRepository,
            EmployeeRepository employeeRepository,
            CompanySettingsRepository companySettingsRepository
    ) {
        this.candidateRepository = candidateRepository;
        this.offerRepository = offerRepository;
        this.employeeRepository = employeeRepository;
        this.companySettingsRepository = companySettingsRepository;
    }

    public record ReportTable(String title, List<String> columns, List<List<String>> rows) {}

    public ReportTable buildReport(
            String reportType,
            LocalDate fromDate,
            LocalDate toDate,
            Long departmentId,
            Long designationId,
            String employmentType,
            String candidateStatus,
            String offerStatus
    ) {
        String type = reportType != null ? reportType.toUpperCase() : "RECRUITMENT";
        return switch (type) {
            case "OFFERS", "OFFER_GENERATION", "OFFER_ACCEPTANCE", "PENDING_APPROVAL" ->
                    buildOffersReport(type, fromDate, toDate, departmentId, designationId, employmentType, offerStatus);
            case "EMPLOYEES", "EMPLOYEE" ->
                    buildEmployeesReport(fromDate, toDate, departmentId, designationId, employmentType);
            default ->
                    buildRecruitmentReport(type, fromDate, toDate, departmentId, designationId, employmentType, candidateStatus);
        };
    }

    private ReportTable buildRecruitmentReport(
            String type, LocalDate fromDate, LocalDate toDate, Long departmentId, Long designationId, String employmentType, String candidateStatus
    ) {
        List<Candidate> list = candidateRepository.findByArchivedFalseOrderByCreatedAtDesc().stream()
                .filter(c -> departmentId == null || c.getDepartment().getId().equals(departmentId))
                .filter(c -> designationId == null || (c.getDesignation() != null && c.getDesignation().getId().equals(designationId)))
                .filter(c -> employmentType == null || employmentType.isBlank() || employmentType.equalsIgnoreCase(c.getEmploymentPreference()))
                .filter(c -> candidateStatus == null || candidateStatus.isBlank() || candidateStatus.equalsIgnoreCase(c.getStatus()))
                .filter(c -> fromDate == null || (c.getRegistrationDate() != null && !c.getRegistrationDate().isBefore(fromDate)))
                .filter(c -> toDate == null || (c.getRegistrationDate() != null && !c.getRegistrationDate().isAfter(toDate)))
                .toList();

        List<String> cols = List.of("Candidate ID", "Full Name", "Email", "Phone", "Department", "Designation", "Employment Pref", "Status", "Reg Date");
        List<List<String>> rows = list.stream().map(c -> List.of(
                ns(c.getCandidateCode()),
                ns(c.getFullName()),
                ns(c.getEmail()),
                ns(c.getPhone()),
                c.getDepartment().getName(),
                ns(c.getEffectiveDesignation()),
                ns(c.getEmploymentPreference()),
                ns(c.getStatus()),
                c.getRegistrationDate() != null ? c.getRegistrationDate().toString() : ""
        )).toList();

        return new ReportTable("NexaCraft " + type.replace('_', ' ') + " Report", cols, rows);
    }

    private ReportTable buildOffersReport(
            String type, LocalDate fromDate, LocalDate toDate, Long departmentId, Long designationId, String employmentType, String offerStatus
    ) {
        String effectiveStatus = "PENDING_APPROVAL".equals(type) ? "PENDING_APPROVAL" : offerStatus;
        List<OfferLetter> list = offerRepository.findAll().stream()
                .filter(o -> departmentId == null || o.getDepartment().getId().equals(departmentId))
                .filter(o -> designationId == null || (o.getDesignation() != null && o.getDesignation().getId().equals(designationId)))
                .filter(o -> employmentType == null || employmentType.isBlank() || employmentType.equalsIgnoreCase(o.getEmploymentType()))
                .filter(o -> effectiveStatus == null || effectiveStatus.isBlank() || effectiveStatus.equalsIgnoreCase(o.getStatus()))
                .filter(o -> !"OFFER_ACCEPTANCE".equals(type) || !"PENDING".equals(o.getAcceptanceStatus()) || "ISSUED".equals(o.getStatus()))
                .filter(o -> fromDate == null || !o.getCreatedAt().atZone(java.time.ZoneOffset.UTC).toLocalDate().isBefore(fromDate))
                .filter(o -> toDate == null || !o.getCreatedAt().atZone(java.time.ZoneOffset.UTC).toLocalDate().isAfter(toDate))
                .toList();

        List<String> cols = List.of("Offer Number", "Candidate", "Department", "Designation", "Employment Type", "Offer Status", "Acceptance", "Joining Date", "Version");
        List<List<String>> rows = list.stream().map(o -> List.of(
                ns(o.getOfferNumber()),
                o.getCandidate().getFullName(),
                o.getDepartment().getName(),
                ns(o.getEffectiveDesignation()),
                ns(o.getEmploymentType()),
                ns(o.getStatus()),
                ns(o.getAcceptanceStatus()),
                o.getJoiningDate() != null ? o.getJoiningDate().toString() : "",
                "v" + o.getCurrentVersion()
        )).toList();

        return new ReportTable("NexaCraft " + type.replace('_', ' ') + " Report", cols, rows);
    }

    private ReportTable buildEmployeesReport(LocalDate fromDate, LocalDate toDate, Long departmentId, Long designationId, String employmentType) {
        List<Employee> list = employeeRepository.findAll().stream()
                .filter(e -> departmentId == null || e.getDepartment().getId().equals(departmentId))
                .filter(e -> designationId == null || (e.getDesignation() != null && e.getDesignation().getId().equals(designationId)))
                .filter(e -> employmentType == null || employmentType.isBlank() || employmentType.equalsIgnoreCase(e.getEmploymentType()))
                .filter(e -> fromDate == null || (e.getJoiningDate() != null && !e.getJoiningDate().isBefore(fromDate)))
                .filter(e -> toDate == null || (e.getJoiningDate() != null && !e.getJoiningDate().isAfter(toDate)))
                .toList();

        List<String> cols = List.of("Employee ID", "Full Name", "Email", "Department", "Designation", "Employment Type", "Work Mode", "Joining Date", "Status");
        List<List<String>> rows = list.stream().map(e -> List.of(
                ns(e.getEmployeeCode()),
                ns(e.getFullName()),
                ns(e.getEmail()),
                e.getDepartment().getName(),
                ns(e.getEffectiveDesignation()),
                ns(e.getEmploymentType()),
                ns(e.getWorkMode()),
                e.getJoiningDate() != null ? e.getJoiningDate().toString() : "",
                ns(e.getEmploymentStatus())
        )).toList();

        return new ReportTable("NexaCraft Employee & Freelancer Directory Report", cols, rows);
    }

    public byte[] exportCsv(ReportTable table) {
        StringBuilder sb = new StringBuilder();
        sb.append(csvLine(table.columns())).append("\n");
        for (List<String> row : table.rows()) {
            sb.append(csvLine(row)).append("\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportExcel(ReportTable table) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Report");
            Row header = sheet.createRow(0);
            for (int i = 0; i < table.columns().size(); i++) {
                header.createCell(i).setCellValue(table.columns().get(i));
            }
            for (int r = 0; r < table.rows().size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<String> vals = table.rows().get(r);
                for (int c = 0; c < vals.size(); c++) {
                    row.createCell(c).setCellValue(vals.get(c));
                }
            }
            for (int i = 0; i < table.columns().size(); i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to export Excel report", e);
        }
    }

    public byte[] exportPdf(ReportTable table) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 28, 28, 32, 32);
            PdfWriter.getInstance(doc, out);
            doc.open();
            CompanySettings settings = companySettingsRepository.findFirstByOrderByIdAsc().orElse(null);
            String company = settings != null ? settings.getCompanyName() : "NexaCraft Private Limited";

            Font fH = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(30, 58, 138));
            Font fSub = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            Font fTh = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);
            Font fTd = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);

            doc.add(new Paragraph(company + " — " + table.title(), fH));
            doc.add(new Paragraph("Generated: " + LocalDate.now() + " | Total Records: " + table.rows().size(), fSub));
            doc.add(new Paragraph(" "));

            PdfPTable pdfTbl = new PdfPTable(table.columns().size());
            pdfTbl.setWidthPercentage(100);
            for (String col : table.columns()) {
                PdfPCell c = new PdfPCell(new Phrase(col, fTh));
                c.setBackgroundColor(new Color(30, 58, 138));
                c.setPadding(5);
                pdfTbl.addCell(c);
            }
            for (List<String> row : table.rows()) {
                for (String val : row) {
                    PdfPCell c = new PdfPCell(new Phrase(val, fTd));
                    c.setPadding(4);
                    pdfTbl.addCell(c);
                }
            }
            doc.add(pdfTbl);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to export PDF report", e);
        }
    }

    private String csvLine(List<String> values) {
        return values.stream()
                .map(v -> "\"" + (v != null ? v.replace("\"", "\"\"") : "") + "\"")
                .reduce((a, b) -> a + "," + b)
                .orElse("");
    }

    private String ns(String s) { return s == null ? "" : s; }
}
