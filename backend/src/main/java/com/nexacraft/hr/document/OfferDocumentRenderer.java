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
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String DEFAULT_HR_CONTACTS =
            "SRIDHAR - Founder's Office Associated\n" +
            "JEEVANPRASATH M - Assistant HR Manager\n" +
            "CONTACT NUMBER: 7871797667\n" +
            "CONTACT NUMBER: 7339346465";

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
        String hrContacts = styling != null && styling.hrContactsText() != null && !styling.hrContactsText().isBlank()
                ? styling.hrContactsText()
                : DEFAULT_HR_CONTACTS;

        Map<String, String> vars = buildVariables(offer, settings, comp, responsibilities);
        String subject = applyVars(offer.getSubjectLine() != null ? offer.getSubjectLine()
                : "Offer of Employment for the Position of " + offer.getEffectiveDesignation() + ".", vars);
        String intro = applyVars(offer.getIntroText() != null ? offer.getIntroText() : "", vars);

        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"nc-offer-doc\" style=\"font-family:'Georgia','Times New Roman',serif;font-size:")
          .append(esc(fontSize)).append(";line-height:1.58;color:#0f172a;position:relative;\">");

        // Top Wave Banner
        sb.append("<div style=\"height:14px;background:linear-gradient(90deg,#1e3a8a 0%,#2563eb 55%,#7e22ce 100%);border-radius:4px 4px 0 0;margin-bottom:14px;\"></div>");

        // Letterhead
        sb.append("<div style=\"display:flex;justify-content:space-between;align-items:center;border-bottom:2px solid #2563eb;padding-bottom:14px;margin-bottom:14px;\">");
        sb.append("<div style=\"display:flex;align-items:center;gap:12px;\">");
        if (settings.getLogoPath() != null && !settings.getLogoPath().isBlank()
                && (styling == null || !Boolean.FALSE.equals(styling.showLogo()))) {
            sb.append("<img src=\"").append(esc(baseApiUrl)).append("/company/branding-asset/logo\" alt=\"Logo\" style=\"height:52px;object-fit:contain;\"/>");
        } else {
            sb.append("<div style=\"width:44px;height:44px;border-radius:10px;background:linear-gradient(135deg,#1e3a8a,#7e22ce);color:#fff;display:flex;align-items:center;justify-content:center;font-family:Arial,sans-serif;font-weight:800;font-size:20px;\">N</div>");
        }
        sb.append("<div>")
          .append("<div style=\"font-family:Arial,sans-serif;font-size:22px;font-weight:800;color:#0f172a;letter-spacing:0.6px;line-height:1.1;\">")
          .append(esc(settings.getLetterheadTitle() != null && !settings.getLetterheadTitle().isBlank()
                  ? settings.getLetterheadTitle() : settings.getCompanyName()))
          .append("</div>");
        if (settings.getLetterheadSubtitle() != null && !settings.getLetterheadSubtitle().isBlank()) {
            sb.append("<div style=\"font-family:Arial,sans-serif;font-size:11px;color:#475569;font-weight:500;margin-top:2px;\">")
              .append(esc(settings.getLetterheadSubtitle())).append("</div>");
        }
        sb.append("</div></div>");

        sb.append("<div style=\"border-left:1.5px solid #334155;padding-left:14px;font-family:Arial,sans-serif;font-size:10.5px;color:#1e293b;line-height:1.55;\">")
          .append(settings.getContactNumber() != null ? "<div>📞 " + esc(settings.getContactNumber()) + "</div>" : "")
          .append("<div>✉ ").append(esc(settings.getOfficialEmail())).append("</div>")
          .append(settings.getWebsite() != null ? "<div>🌐 " + esc(settings.getWebsite().replace("https://", "")) + "</div>" : "")
          .append(settings.getAddress() != null ? "<div style=\"max-width:250px;\">📍 " + esc(settings.getAddress()) + "</div>" : "")
          .append("</div></div>");

        // Document Title
        sb.append("<div style=\"text-align:center;margin:8px 0 14px;\">")
          .append("<div style=\"font-size:15px;font-weight:700;color:#0f172a;letter-spacing:0.6px;text-transform:uppercase;\">")
          .append(esc(headerTitle)).append("</div></div>");

        // Offer Number & Date
        sb.append("<div style=\"margin-bottom:14px;font-size:13px;\">")
          .append("<div><strong>Offer Number:</strong> ").append(esc(offer.getOfferNumber())).append("</div>")
          .append("<div><strong>Date:</strong> ")
          .append(offer.getOfferIssueDate() != null ? DATE_FMT.format(offer.getOfferIssueDate()) : DATE_FMT.format(java.time.LocalDate.now()))
          .append(" <span style=\"color:#64748b;font-size:11px;\">(v").append(offer.getCurrentVersion()).append(")</span></div>")
          .append("</div>");

        // Candidate Block
        sb.append("<div style=\"margin-bottom:14px;line-height:1.45;\">")
          .append("<div><strong>To,</strong></div>")
          .append("<div style=\"font-weight:700;margin-top:4px;\">").append(esc(offer.getCandidate().getFullName())).append("</div>")
          .append("<div style=\"color:#1d4ed8;text-decoration:underline;\">").append(esc(offer.getCandidate().getEmail())).append("</div>")
          .append("<div>").append(esc(offer.getCandidate().getPhone())).append("</div>")
          .append(offer.getCandidate().getAddress() != null && !offer.getCandidate().getAddress().isBlank()
                  ? "<div>" + esc(offer.getCandidate().getAddress()) + "</div>" : "")
          .append("</div>");

        // Subject & Greeting/Intro
        sb.append("<div style=\"margin-bottom:12px;\"><strong>Subject: ").append(esc(subject)).append("</strong></div>");
        sb.append("<div style=\"margin-bottom:10px;\">Dear <strong>").append(esc(offer.getCandidate().getFullName())).append("</strong>,</div>");
        if (!intro.isBlank()) {
            sb.append("<div style=\"white-space:pre-line;margin-bottom:").append(esc(spacing)).append(";\">").append(esc(intro)).append("</div>");
        }

        // Section 1: Employment Details
        sb.append("<h4 style=\"font-size:13.5px;font-weight:700;color:#0f172a;margin:12px 0 6px;\">1. Employment Details</h4>");
        sb.append("<ul style=\"margin:4px 0 12px 20px;padding:0;line-height:1.65;\">");
        addBullet(sb, "Candidate Name", offer.getCandidate().getFullName());
        addBullet(sb, "Candidate / Employee ID", offer.getCandidate().getCandidateCode());
        addBullet(sb, "Designation", offer.getEffectiveDesignation());
        addBullet(sb, "Department", offer.getDepartment().getName());
        addBullet(sb, "Employment Type", offer.getEmploymentType());
        addBullet(sb, "Work Mode", firstNonBlank(offer.getWorkMode(), "Work From Home or Work From Office", ""));
        addBullet(sb, "Reporting To", firstNonBlank(offer.getReportingManager(), offer.getReportingAuthority(), "Management"));
        addBullet(sb, "Date of Joining", offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "To be confirmed");
        addBullet(sb, "Work Location", firstNonBlank(offer.getWorkLocation(), "Bengaluru / Remote", ""));
        if (offer.getWorkingDays() != null && !offer.getWorkingDays().isBlank()) {
            addBullet(sb, "Working Schedule", offer.getWorkingDays() + (offer.getWorkingHours() != null ? " | " + offer.getWorkingHours() : ""));
        }
        sb.append("</ul>");

        // Section 2: Salary and Compensation
        sb.append("<h4 style=\"font-size:13.5px;font-weight:700;color:#0f172a;margin:12px 0 6px;\">2. Salary and Compensation</h4>");
        sb.append(renderCompensationHtml(comp));

        // Sections 3..N
        for (OfferDocumentModels.SectionItem sec : sections) {
            if (!sec.enabled()) continue;
            if ("EMPLOYMENT_DETAILS".equalsIgnoreCase(sec.sectionKey())
                    || "COMPENSATION".equalsIgnoreCase(sec.sectionKey())) {
                continue;
            }
            if (sec.pageBreakBefore()) {
                sb.append("<div class=\"nc-page-break\" style=\"page-break-before:always;border-top:1px dashed #94a3b8;margin:18px 0 12px;padding-top:6px;text-align:center;font-size:10px;color:#64748b;\">— Page Break —</div>");
            }
            sb.append("<div style=\"margin-bottom:").append(esc(spacing)).append(";\">");
            sb.append("<h4 style=\"font-size:13.5px;font-weight:700;color:#0f172a;margin:10px 0 5px;\">").append(esc(sec.sectionTitle())).append("</h4>");

            boolean hasRespToken = sec.content().contains("{{responsibilitiesList}}");
            String resolved = applyVars(sec.content().replace("{{responsibilitiesList}}", ""), vars).trim();
            if (!resolved.isBlank()) {
                sb.append("<div style=\"white-space:pre-line;color:#1e293b;\">").append(esc(resolved)).append("</div>");
            }
            if ((hasRespToken || "ROLES_RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()) || "RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()))
                    && responsibilities != null && !responsibilities.isEmpty()) {
                sb.append("<ul style=\"margin:6px 0 8px 20px;padding:0;\">");
                for (OfferDocumentModels.ResponsibilityItem item : responsibilities) {
                    sb.append("<li style=\"margin-bottom:3px;\"><strong>").append(esc(item.title())).append(":</strong> ")
                      .append(esc(item.description())).append("</li>");
                }
                sb.append("</ul>");
            }
            sb.append("</div>");
        }

        // Candidate Acceptance & Signatory Block
        sb.append("<div style=\"margin-top:20px;padding-top:14px;border-top:1px solid #cbd5e1;\">");
        sb.append("<div style=\"font-weight:700;text-transform:uppercase;margin-bottom:6px;\">CANDIDATE ACCEPTANCE</div>");
        sb.append("<p style=\"margin-bottom:18px;\">I, <strong>").append(esc(offer.getCandidate().getFullName()))
          .append("</strong>, hereby accept the employment offer from ").append(esc(settings.getCompanyName()))
          .append(" and agree to the applicable terms and conditions stated in this letter.</p>");

        sb.append("<div style=\"display:flex;justify-content:space-between;align-items:flex-end;gap:24px;margin-bottom:18px;\">");
        sb.append("<div>")
          .append("<div style=\"font-weight:700;margin-bottom:8px;\">For ").append(esc(settings.getCompanyName().toUpperCase())).append("</div>")
          .append("<div style=\"display:flex;align-items:center;gap:12px;margin-bottom:6px;\">");
        if (settings.getSignatureImagePath() != null && !settings.getSignatureImagePath().isBlank()
                && (styling == null || !Boolean.FALSE.equals(styling.showSignature()))) {
            sb.append("<img src=\"").append(esc(baseApiUrl)).append("/company/branding-asset/signature\" alt=\"Signature\" style=\"height:46px;object-fit:contain;\"/>");
        }
        if (settings.getCompanySealPath() != null && !settings.getCompanySealPath().isBlank()
                && (styling == null || !Boolean.FALSE.equals(styling.showSeal()))) {
            sb.append("<img src=\"").append(esc(baseApiUrl)).append("/company/branding-asset/seal\" alt=\"Seal\" style=\"height:54px;object-fit:contain;\"/>");
        }
        sb.append("</div>")
          .append("<div style=\"font-size:12.5px;\">")
          .append("<div>").append(esc(nullSafe(settings.getAuthorizedSignatoryName()))).append("</div>")
          .append("<div>").append(esc(nullSafe(settings.getAuthorizedSignatoryDesignation()))).append("</div>")
          .append("</div></div>");

        sb.append("<div style=\"min-width:220px;font-size:12px;\">")
          .append("<div style=\"height:42px;\"></div>")
          .append("<div style=\"border-top:1px solid #475569;padding-top:4px;\">")
          .append("<strong>").append(esc(offer.getCandidate().getFullName())).append("</strong><br/>Candidate Signature &amp; Date")
          .append("</div></div>");
        sb.append("</div>");

        // HR Contacts for Queries
        sb.append("<div style=\"margin-top:14px;font-size:12.5px;\">")
          .append("<div style=\"font-weight:700;margin-bottom:4px;\">For any queries or clarification, please contact:</div>")
          .append("<div style=\"white-space:pre-line;font-weight:700;line-height:1.6;\">").append(esc(hrContacts)).append("</div>")
          .append("</div>");
        sb.append("</div>");

        // Bottom Wave Banner
        sb.append("<div style=\"margin-top:24px;padding:10px 18px;background:linear-gradient(90deg,#0f172a 0%,#1e3a8a 55%,#7e22ce 100%);color:#ffffff;font-family:Arial,sans-serif;font-size:10px;font-weight:600;letter-spacing:0.8px;display:flex;justify-content:space-between;border-radius:0 0 4px 4px;\">")
          .append("<span>").append(esc(footerText != null && !footerText.isBlank() ? footerText : "IDEAS / WEBSITES / BRANDS / GROWTH")).append("</span>")
          .append("<span>LET'S BUILD SOMETHING GREAT</span>")
          .append("</div>");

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
        vars.put("workMode", firstNonBlank(offer.getWorkMode(), "Work From Home or Work From Office", ""));
        vars.put("workLocation", firstNonBlank(offer.getWorkLocation(), "Bengaluru / Remote", ""));
        vars.put("joiningDate", offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "To be confirmed");
        vars.put("offerExpiryDate", offer.getExpiryDate() != null ? DATE_FMT.format(offer.getExpiryDate())
                : (offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "the joining date"));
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
        if (comp.salaryRange() != null && !comp.salaryRange().isBlank()) {
            sb.append("Monthly Salary/Stipend: ").append(comp.salaryRange());
        } else if (comp.monthlySalary() != null) {
            sb.append("Monthly Salary: ").append(cur).append(" ").append(fmtNum(comp.monthlySalary()));
        } else if (comp.monthlyStipend() != null) {
            sb.append("Monthly Stipend: ").append(cur).append(" ").append(fmtNum(comp.monthlyStipend()));
        }
        if (comp.annualCtc() != null) sb.append(" | Annual CTC: ").append(cur).append(" ").append(fmtNum(comp.annualCtc()));
        if (comp.hourlyRate() != null) sb.append(" | Hourly Rate: ").append(cur).append(" ").append(fmtNum(comp.hourlyRate()));
        if (comp.commissionPercentage() != null) sb.append("Commission Rate: ").append(comp.commissionPercentage()).append("% on eligible verified total team sales");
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
        String sym = "INR".equalsIgnoreCase(cur) ? "₹" : cur + " ";
        sb.append("<p style=\"margin:0 0 6px;\">Your salary or stipend will be as follows:</p>");
        sb.append("<ul style=\"margin:4px 0 10px 20px;padding:0;line-height:1.65;\">");

        if (comp.salaryRange() != null && !comp.salaryRange().isBlank()) {
            addBullet(sb, "Monthly Salary/Stipend", comp.salaryRange());
        } else if (comp.monthlySalary() != null) {
            addBullet(sb, "Monthly Salary/Stipend", sym + fmtNum(comp.monthlySalary()));
        } else if (comp.monthlyStipend() != null) {
            addBullet(sb, "Monthly Stipend", sym + fmtNum(comp.monthlyStipend()));
        }
        if (comp.annualCtc() != null) {
            addBullet(sb, "Annual CTC (if applicable)", sym + fmtNum(comp.annualCtc()));
        }
        if (comp.hourlyRate() != null) {
            addBullet(sb, "Hourly Rate", sym + fmtNum(comp.hourlyRate()));
        }
        if (comp.commissionPercentage() != null) {
            addBullet(sb, "Commission Percentage", comp.commissionPercentage() + "% on eligible verified total team sales");
            addBullet(sb, "Fixed Monthly Salary", "Not Applicable (unless explicitly configured)");
        }
        if (comp.conversionCalculationMethod() != null) {
            String methodLabel = "PROGRESSIVE_SLAB".equals(comp.conversionCalculationMethod())
                    ? "Progressive Slab-Wise Calculation"
                    : "Final Slab Rate Applied to All Eligible Conversions";
            addBullet(sb, "Slab Calculation Method", methodLabel);
        }
        if (comp.paymentFrequency() != null) {
            addBullet(sb, "Payment Frequency", comp.paymentFrequency());
        }
        sb.append("</ul>");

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
                  .append(sym).append(fmtNum(sl.ratePerUnit())).append("</td></tr>");
            }
            sb.append("</tbody></table>");
        }

        sb.append("<p style=\"margin:4px 0 10px;\">The detailed salary structure, payment schedule, and applicable benefits will be communicated separately or provided in the compensation annexure.</p>");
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

    private void addBullet(StringBuilder sb, String label, String value) {
        sb.append("<li><strong>").append(esc(label)).append(":</strong> ").append(esc(value)).append("</li>");
    }

    private String defaultHeaderTitle(String deptCode) {
        return switch (deptCode) {
            case "FREELANCE_HR" -> "FREELANCE APPOINTMENT AND OFFER LETTER";
            default -> "OFFER LETTER";
        };
    }

    public String applyVars(String text, Map<String, String> vars) {
        if (text == null) return "";
        String out = text;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            out = out.replace("{{" + e.getKey() + "}}", e.getValue() != null ? e.getValue() : "");
        }
        return out;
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
