package com.nexacraft.hr.document;

import com.nexacraft.hr.company.CompanySettings;
import com.nexacraft.hr.offer.OfferLetter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OfferDocumentRenderer {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public String renderHtml(
            OfferLetter offer,
            CompanySettings settings,
            OfferDocumentModels.CompensationSnapshot comp,
            List<OfferDocumentModels.ResponsibilityItem> responsibilities,
            List<OfferDocumentModels.SectionItem> sections,
            OfferDocumentModels.StylingConfig styling,
            String baseApiUrl
    ) {
        String headerTitle = styling != null && styling.headerTitle() != null && !styling.headerTitle().isBlank()
                ? styling.headerTitle()
                : defaultHeaderTitle(offer.getDepartment().getCode());
        String footerText = styling != null && styling.footerText() != null && !styling.footerText().isBlank()
                ? styling.footerText()
                : settings.getDocumentFooter();
        String fontSize = styling != null && styling.fontSize() != null ? styling.fontSize() : "13px";
        String spacing = styling != null && styling.paragraphSpacing() != null ? styling.paragraphSpacing() : "12px";

        Map<String, String> vars = buildVariables(offer, settings, comp, responsibilities);
        String subject = applyVars(offer.getSubjectLine() != null ? offer.getSubjectLine()
                : "Offer of Employment for the Position of " + offer.getEffectiveDesignation(), vars);
        String intro = applyVars(offer.getIntroText() != null ? offer.getIntroText() : "", vars);

        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"nc-offer-doc\" style=\"font-family:'Inter',Arial,sans-serif;font-size:")
          .append(esc(fontSize)).append(";line-height:1.55;color:#0f172a;\">");

        // Letterhead
        sb.append("<div style=\"display:flex;justify-content:space-between;align-items:flex-start;border-bottom:3px solid #1e3a8a;padding-bottom:14px;margin-bottom:18px;\">");
        sb.append("<div style=\"display:flex;align-items:center;gap:14px;\">");
        if (settings.getLogoPath() != null && !settings.getLogoPath().isBlank()
                && (styling == null || !Boolean.FALSE.equals(styling.showLogo()))) {
            sb.append("<img src=\"").append(esc(baseApiUrl)).append("/company/branding-asset/logo\" alt=\"Logo\" style=\"height:54px;object-fit:contain;\"/>");
        }
        sb.append("<div>")
          .append("<div style=\"font-size:19px;font-weight:700;color:#0f172a;letter-spacing:0.3px;\">")
          .append(esc(settings.getLetterheadTitle() != null && !settings.getLetterheadTitle().isBlank()
                  ? settings.getLetterheadTitle() : settings.getCompanyName()))
          .append("</div>");
        if (settings.getLetterheadSubtitle() != null && !settings.getLetterheadSubtitle().isBlank()) {
            sb.append("<div style=\"font-size:11px;color:#1e40af;font-weight:600;\">")
              .append(esc(settings.getLetterheadSubtitle())).append("</div>");
        }
        sb.append("<div style=\"font-size:11px;color:#475569;margin-top:3px;\">")
          .append(esc(nullSafe(settings.getAddress()))).append("</div>");
        sb.append("</div></div>");

        sb.append("<div style=\"text-align:right;font-size:11px;color:#334155;\">")
          .append("<div><strong>Email:</strong> ").append(esc(settings.getOfficialEmail())).append("</div>")
          .append(settings.getContactNumber() != null ? "<div><strong>Phone:</strong> " + esc(settings.getContactNumber()) + "</div>" : "")
          .append(settings.getWebsite() != null ? "<div><strong>Web:</strong> " + esc(settings.getWebsite()) + "</div>" : "")
          .append("</div></div>");

        // Title & Metadata bar
        sb.append("<div style=\"text-align:center;margin:14px 0 18px;\">")
          .append("<div style=\"font-size:16px;font-weight:700;color:#1e3a8a;letter-spacing:0.8px;text-transform:uppercase;\">")
          .append(esc(headerTitle)).append("</div></div>");

        sb.append("<div style=\"display:flex;justify-content:space-between;background:#f8fafc;border:1px solid #e2e8f0;border-radius:6px;padding:10px 14px;margin-bottom:16px;font-size:12px;\">")
          .append("<div><strong>Offer Number:</strong> ").append(esc(offer.getOfferNumber()))
          .append("<br/><strong>Candidate ID:</strong> ").append(esc(offer.getCandidate().getCandidateCode())).append("</div>")
          .append("<div style=\"text-align:right;\"><strong>Issue Date:</strong> ")
          .append(offer.getOfferIssueDate() != null ? DATE_FMT.format(offer.getOfferIssueDate()) : "Draft Preview")
          .append("<br/><strong>Version:</strong> v").append(offer.getCurrentVersion()).append("</div>")
          .append("</div>");

        // Candidate Block
        sb.append("<div style=\"margin-bottom:14px;\">")
          .append("<div><strong>To,</strong></div>")
          .append("<div style=\"font-weight:600;font-size:14px;\">").append(esc(offer.getCandidate().getFullName())).append("</div>")
          .append("<div>Email: ").append(esc(offer.getCandidate().getEmail())).append(" | Phone: ").append(esc(offer.getCandidate().getPhone())).append("</div>")
          .append(offer.getCandidate().getAddress() != null ? "<div>" + esc(offer.getCandidate().getAddress()) + "</div>" : "")
          .append("</div>");

        // Subject & Intro
        sb.append("<div style=\"margin-bottom:14px;padding:8px 12px;background:#eff6ff;border-left:4px solid #1d4ed8;\">")
          .append("<strong>Subject:</strong> ").append(esc(subject)).append("</div>");
        if (!intro.isBlank()) {
            sb.append("<p style=\"margin-bottom:").append(esc(spacing)).append(";\">").append(esc(intro)).append("</p>");
        }

        // Employment Summary Table
        sb.append("<h3 style=\"font-size:13.5px;color:#1e3a8a;border-bottom:1px solid #cbd5e1;padding-bottom:4px;margin:14px 0 8px;\">Employment & Engagement Summary</h3>");
        sb.append("<table style=\"width:100%;border-collapse:collapse;margin-bottom:14px;font-size:12px;\">");
        addTableRow(sb, "Company Name", settings.getCompanyName(), "Department", offer.getDepartment().getName());
        addTableRow(sb, "Designation", offer.getEffectiveDesignation(), "Employment Type", offer.getEmploymentType());
        addTableRow(sb, "Work Mode", nullSafe(offer.getWorkMode()), "Work Location", nullSafe(offer.getWorkLocation()));
        addTableRow(sb, "Joining / Effective Date", offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "TBD",
                "Working Days & Hours", nullSafe(offer.getWorkingDays()) + " | " + nullSafe(offer.getWorkingHours()));
        addTableRow(sb, "Reporting Manager / Authority", firstNonBlank(offer.getReportingManager(), offer.getReportingAuthority(), "Management"),
                "Notice / Probation Period", firstNonBlank(offer.getNoticePeriod(), "As per policy", "") +
                        (offer.getProbationPeriod() != null && !offer.getProbationPeriod().isBlank() ? " / " + offer.getProbationPeriod() : ""));
        sb.append("</table>");

        // Compensation Table
        sb.append("<h3 style=\"font-size:13.5px;color:#1e3a8a;border-bottom:1px solid #cbd5e1;padding-bottom:4px;margin:14px 0 8px;\">Compensation & Payment Terms</h3>");
        sb.append(renderCompensationHtml(comp));

        // Sections
        for (OfferDocumentModels.SectionItem sec : sections) {
            if (!sec.enabled()) continue;
            if (sec.pageBreakBefore()) {
                sb.append("<div class=\"nc-page-break\" style=\"page-break-before:always;border-top:1px dashed #94a3b8;margin:18px 0 12px;padding-top:6px;text-align:center;font-size:10px;color:#64748b;\">— Page Break —</div>");
            }
            sb.append("<div style=\"margin-bottom:").append(esc(spacing)).append(";\">");
            sb.append("<h4 style=\"font-size:13px;font-weight:700;color:#0f172a;margin:10px 0 5px;\">").append(esc(sec.sectionTitle())).append("</h4>");

            if ("RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()) || sec.content().contains("{{responsibilitiesList}}")) {
                sb.append("<ul style=\"margin:4px 0 8px 18px;padding:0;\">");
                for (OfferDocumentModels.ResponsibilityItem item : responsibilities) {
                    sb.append("<li style=\"margin-bottom:4px;\"><strong>").append(esc(item.title())).append(":</strong> ")
                      .append(esc(item.description())).append("</li>");
                }
                sb.append("</ul>");
            } else {
                String resolved = applyVars(sec.content(), vars);
                sb.append("<div style=\"white-space:pre-line;color:#1e293b;\">").append(esc(resolved)).append("</div>");
            }
            sb.append("</div>");
        }

        // Acceptance & Signatory Block
        sb.append("<div style=\"display:grid;grid-template-columns:1fr 1fr;gap:24px;margin-top:26px;padding-top:16px;border-top:1px solid #cbd5e1;\">");
        sb.append("<div>")
          .append("<div style=\"font-weight:700;color:#0f172a;margin-bottom:8px;\">For ").append(esc(settings.getCompanyName())).append("</div>");
        if (settings.getSignatureImagePath() != null && !settings.getSignatureImagePath().isBlank()
                && (styling == null || !Boolean.FALSE.equals(styling.showSignature()))) {
            sb.append("<img src=\"").append(esc(baseApiUrl)).append("/company/branding-asset/signature\" alt=\"Signature\" style=\"height:44px;object-fit:contain;margin-bottom:4px;\"/>");
        } else {
            sb.append("<div style=\"height:38px;\"></div>");
        }
        if (settings.getCompanySealPath() != null && !settings.getCompanySealPath().isBlank()
                && (styling == null || !Boolean.FALSE.equals(styling.showSeal()))) {
            sb.append("<img src=\"").append(esc(baseApiUrl)).append("/company/branding-asset/seal\" alt=\"Seal\" style=\"height:48px;object-fit:contain;margin-left:10px;\"/>");
        }
        sb.append("<div style=\"border-top:1px solid #475569;padding-top:4px;font-size:12px;\">")
          .append("<strong>").append(esc(nullSafe(settings.getAuthorizedSignatoryName()))).append("</strong><br/>")
          .append(esc(nullSafe(settings.getAuthorizedSignatoryDesignation())))
          .append("</div></div>");

        sb.append("<div>")
          .append("<div style=\"font-weight:700;color:#0f172a;margin-bottom:8px;\">Candidate Acceptance & Declaration</div>")
          .append("<div style=\"font-size:11.5px;color:#334155;margin-bottom:24px;\">I accept the above offer and agree to abide by the terms and policies of ")
          .append(esc(settings.getCompanyName())).append(".</div>")
          .append("<div style=\"border-top:1px solid #475569;padding-top:4px;font-size:12px;\">")
          .append("<strong>").append(esc(offer.getCandidate().getFullName())).append("</strong><br/>Date: ______________________")
          .append("</div></div>");
        sb.append("</div>");

        // Footer
        if (footerText != null && !footerText.isBlank()) {
            sb.append("<div style=\"margin-top:24px;padding-top:8px;border-top:1px solid #e2e8f0;text-align:center;font-size:10.5px;color:#64748b;\">")
              .append(esc(applyVars(footerText, vars))).append("</div>");
        }

        sb.append("</div>");
        return sb.toString();
    }

    public Map<String, String> buildVariables(
            OfferLetter offer,
            CompanySettings settings,
            OfferDocumentModels.CompensationSnapshot comp,
            List<OfferDocumentModels.ResponsibilityItem> responsibilities
    ) {
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("offerNumber", nullSafe(offer.getOfferNumber()));
        vars.put("candidateName", offer.getCandidate().getFullName());
        vars.put("candidateCode", offer.getCandidate().getCandidateCode());
        vars.put("designation", offer.getEffectiveDesignation());
        vars.put("departmentName", offer.getDepartment().getName());
        vars.put("employmentType", nullSafe(offer.getEmploymentType()));
        vars.put("workMode", firstNonBlank(offer.getWorkMode(), "As assigned", ""));
        vars.put("workLocation", firstNonBlank(offer.getWorkLocation(), "Bengaluru / Remote", ""));
        vars.put("joiningDate", offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "To be confirmed");
        vars.put("workingDays", firstNonBlank(offer.getWorkingDays(), "As per company schedule", ""));
        vars.put("workingHours", firstNonBlank(offer.getWorkingHours(), "Standard shift hours", ""));
        vars.put("reportingManager", firstNonBlank(offer.getReportingManager(), offer.getReportingAuthority(), "Reporting Manager"));
        vars.put("reportingAuthority", firstNonBlank(offer.getReportingAuthority(), offer.getReportingManager(), "Management"));
        vars.put("probationPeriod", firstNonBlank(offer.getProbationPeriod(), "3 Months", ""));
        vars.put("noticePeriod", firstNonBlank(offer.getNoticePeriod(), "15 Calendar Days", ""));
        vars.put("officialEmail", settings.getOfficialEmail());
        vars.put("companyName", settings.getCompanyName());
        vars.put("compensationSummary", buildCompensationSummaryText(comp));

        StringBuilder respText = new StringBuilder();
        for (OfferDocumentModels.ResponsibilityItem r : responsibilities) {
            respText.append("• ").append(r.title()).append(": ").append(r.description()).append("\n");
        }
        vars.put("responsibilitiesList", respText.toString().trim());
        return vars;
    }

    public String buildCompensationSummaryText(OfferDocumentModels.CompensationSnapshot comp) {
        if (comp == null) return "As mutually agreed.";
        StringBuilder sb = new StringBuilder();
        String cur = comp.currency() != null ? comp.currency() : "INR";
        sb.append("Compensation Model: ").append(comp.compensationType().replace('_', ' '));
        if (comp.monthlySalary() != null) sb.append(" | Monthly Salary: ").append(cur).append(" ").append(fmtNum(comp.monthlySalary()));
        if (comp.annualCtc() != null) sb.append(" | Annual CTC: ").append(cur).append(" ").append(fmtNum(comp.annualCtc()));
        if (comp.monthlyStipend() != null) sb.append(" | Monthly Stipend: ").append(cur).append(" ").append(fmtNum(comp.monthlyStipend()));
        if (comp.hourlyRate() != null) sb.append(" | Hourly Rate: ").append(cur).append(" ").append(fmtNum(comp.hourlyRate()));
        if (comp.commissionPercentage() != null) sb.append(" | Commission Rate: ").append(comp.commissionPercentage()).append("% on eligible verified total team sales");
        if (comp.conversionCalculationMethod() != null) {
            String methodLabel = "PROGRESSIVE_SLAB".equals(comp.conversionCalculationMethod())
                    ? "Progressive Slab-Wise Calculation"
                    : "Final Slab Rate Applied to All Eligible Conversions";
            sb.append(" | Calculation Method: ").append(methodLabel);
        }
        if (comp.paymentFrequency() != null) sb.append(" | Payment Frequency: ").append(comp.paymentFrequency());
        if (comp.incentiveDetails() != null && !comp.incentiveDetails().isBlank()) sb.append("\nIncentives / Formula: ").append(comp.incentiveDetails());
        if (comp.verificationCriteria() != null && !comp.verificationCriteria().isBlank()) sb.append("\nVerification Criteria: ").append(comp.verificationCriteria());
        if (comp.exclusions() != null && !comp.exclusions().isBlank()) sb.append("\nExclusions: ").append(comp.exclusions());
        if (comp.paymentConditions() != null && !comp.paymentConditions().isBlank()) sb.append("\nPayment Conditions: ").append(comp.paymentConditions());
        return sb.toString();
    }

    private String renderCompensationHtml(OfferDocumentModels.CompensationSnapshot comp) {
        StringBuilder sb = new StringBuilder();
        String cur = comp.currency() != null ? comp.currency() : "INR";
        sb.append("<table style=\"width:100%;border-collapse:collapse;margin-bottom:10px;font-size:12px;\">");
        addTableRow(sb, "Compensation Type", comp.compensationType().replace('_', ' '),
                "Payment Frequency", nullSafe(comp.paymentFrequency()));
        if (comp.monthlySalary() != null || comp.annualCtc() != null) {
            addTableRow(sb, "Monthly Salary", comp.monthlySalary() != null ? cur + " " + fmtNum(comp.monthlySalary()) : "N/A",
                    "Annual CTC", comp.annualCtc() != null ? cur + " " + fmtNum(comp.annualCtc()) : "N/A");
        }
        if (comp.monthlyStipend() != null || comp.hourlyRate() != null) {
            addTableRow(sb, "Monthly Stipend", comp.monthlyStipend() != null ? cur + " " + fmtNum(comp.monthlyStipend()) : "N/A",
                    "Hourly Rate", comp.hourlyRate() != null ? cur + " " + fmtNum(comp.hourlyRate()) : "N/A");
        }
        if (comp.commissionPercentage() != null) {
            addTableRow(sb, "Commission Percentage", comp.commissionPercentage() + "% of Eligible Verified Team Sales",
                    "Fixed Salary", "Not Applicable (unless configured)");
        }
        if (comp.conversionCalculationMethod() != null) {
            String methodLabel = "PROGRESSIVE_SLAB".equals(comp.conversionCalculationMethod())
                    ? "Progressive Slab-Wise Calculation"
                    : "Final Slab Rate Applied to All Eligible Conversions";
            addTableRow(sb, "Slab Calculation Method", methodLabel, "Fixed Salary", comp.monthlySalary() != null ? cur + " " + fmtNum(comp.monthlySalary()) : "Not Applicable");
        }
        sb.append("</table>");

        if (comp.slabs() != null && !comp.slabs().isEmpty()) {
            sb.append("<div style=\"font-weight:600;font-size:12px;margin:6px 0 4px;\">Conversion Payment Slab Schedule:</div>");
            sb.append("<table style=\"width:100%;border-collapse:collapse;margin-bottom:10px;font-size:12px;\">");
            sb.append("<thead><tr style=\"background:#1e3a8a;color:#fff;\">")
              .append("<th style=\"padding:6px 8px;text-align:left;border:1px solid #cbd5e1;\">Monthly Verified Conversions</th>")
              .append("<th style=\"padding:6px 8px;text-align:right;border:1px solid #cbd5e1;\">Pay Per Conversion</th>")
              .append("</tr></thead><tbody>");
            for (OfferDocumentModels.SlabSnapshot sl : comp.slabs()) {
                String range = sl.maxUnits() != null ? sl.minUnits() + " – " + sl.maxUnits() : sl.minUnits() + " and above";
                sb.append("<tr><td style=\"padding:5px 8px;border:1px solid #cbd5e1;\">").append(esc(range)).append("</td>")
                  .append("<td style=\"padding:5px 8px;border:1px solid #cbd5e1;text-align:right;font-weight:600;\">")
                  .append(cur).append(" ").append(fmtNum(sl.ratePerUnit())).append("</td></tr>");
            }
            sb.append("</tbody></table>");
        }

        if (comp.incentiveDetails() != null && !comp.incentiveDetails().isBlank()) {
            sb.append("<div style=\"font-size:11.5px;margin-bottom:4px;\"><strong>Incentives / Formula:</strong> ").append(esc(comp.incentiveDetails())).append("</div>");
        }
        if (comp.verificationCriteria() != null && !comp.verificationCriteria().isBlank()) {
            sb.append("<div style=\"font-size:11.5px;margin-bottom:4px;\"><strong>Verification Criteria:</strong> ").append(esc(comp.verificationCriteria())).append("</div>");
        }
        if (comp.exclusions() != null && !comp.exclusions().isBlank()) {
            sb.append("<div style=\"font-size:11.5px;margin-bottom:4px;\"><strong>Exclusions:</strong> ").append(esc(comp.exclusions())).append("</div>");
        }
        if (comp.paymentConditions() != null && !comp.paymentConditions().isBlank()) {
            sb.append("<div style=\"font-size:11.5px;margin-bottom:8px;\"><strong>Payment Conditions:</strong> ").append(esc(comp.paymentConditions())).append("</div>");
        }
        return sb.toString();
    }

    private void addTableRow(StringBuilder sb, String k1, String v1, String k2, String v2) {
        sb.append("<tr>")
          .append("<td style=\"padding:6px 8px;border:1px solid #cbd5e1;background:#f8fafc;font-weight:600;width:22%;\">").append(esc(k1)).append("</td>")
          .append("<td style=\"padding:6px 8px;border:1px solid #cbd5e1;width:28%;\">").append(esc(v1)).append("</td>")
          .append("<td style=\"padding:6px 8px;border:1px solid #cbd5e1;background:#f8fafc;font-weight:600;width:22%;\">").append(esc(k2)).append("</td>")
          .append("<td style=\"padding:6px 8px;border:1px solid #cbd5e1;width:28%;\">").append(esc(v2)).append("</td>")
          .append("</tr>");
    }

    public String applyVars(String text, Map<String, String> vars) {
        if (text == null) return "";
        String out = text;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            out = out.replace("{{" + e.getKey() + "}}", e.getValue() != null ? e.getValue() : "");
        }
        return out;
    }

    private String defaultHeaderTitle(String deptCode) {
        return switch (deptCode) {
            case "FREELANCE_HR" -> "FREELANCE APPOINTMENT AND OFFER LETTER";
            case "TELECALLER" -> "OFFER LETTER";
            default -> "OFFER OF EMPLOYMENT";
        };
    }

    private String fmtNum(BigDecimal v) {
        return v == null ? "0.00" : String.format("%,.2f", v);
    }

    private String nullSafe(String s) { return s == null ? "" : s; }

    private String firstNonBlank(String a, String b, String fallback) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return fallback;
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
