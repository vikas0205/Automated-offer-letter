package com.nexacraft.hr.document;

import com.nexacraft.hr.company.CompanySettings;
import com.nexacraft.hr.company.FileStorageService;
import com.nexacraft.hr.offer.OfferLetter;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.model.XWPFHeaderFooterPolicy;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.*;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
public class ApachePoiDocxOfferGenerator {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final FileStorageService fileStorageService;
    private final OfferDocumentRenderer renderer;

    public ApachePoiDocxOfferGenerator(FileStorageService fileStorageService, OfferDocumentRenderer renderer) {
        this.fileStorageService = fileStorageService;
        this.renderer = renderer;
    }

    public byte[] generateDocx(
            OfferLetter offer,
            CompanySettings settings,
            OfferDocumentModels.CompensationSnapshot comp,
            List<OfferDocumentModels.ResponsibilityItem> responsibilities,
            List<OfferDocumentModels.SectionItem> sections,
            OfferDocumentModels.StylingConfig styling
    ) {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // Configure Page Margins
            CTSectPr sectPr = doc.getDocument().getBody().addNewSectPr();
            CTPageMar pageMar = sectPr.addNewPgMar();
            pageMar.setLeft(BigInteger.valueOf(900));
            pageMar.setRight(BigInteger.valueOf(900));
            pageMar.setTop(BigInteger.valueOf(900));
            pageMar.setBottom(BigInteger.valueOf(900));

            // Footer with page numbers
            XWPFHeaderFooterPolicy policy = new XWPFHeaderFooterPolicy(doc, sectPr);
            XWPFFooter footer = policy.createFooter(XWPFHeaderFooterPolicy.DEFAULT);
            XWPFParagraph fp = footer.createParagraph();
            fp.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun fr = fp.createRun();
            fr.setFontSize(8);
            fr.setColor("64748B");
            String footerText = styling != null && styling.footerText() != null && !styling.footerText().isBlank()
                    ? styling.footerText() : settings.getDocumentFooter();
            fr.setText((footerText != null ? footerText : settings.getCompanyName()) + "   |   Page ");
            fp.getCTP().addNewFldSimple().setInstr("PAGE \\* MERGEFORMAT");
            XWPFRun frOf = fp.createRun();
            frOf.setFontSize(8);
            frOf.setColor("64748B");
            frOf.setText(" of ");
            fp.getCTP().addNewFldSimple().setInstr("NUMPAGES \\* MERGEFORMAT");

            // Letterhead Table
            XWPFTable lh = doc.createTable(1, 2);
            lh.setWidth("100%");
            XWPFTableRow lhRow = lh.getRow(0);
            XWPFParagraph leftP = lhRow.getCell(0).getParagraphs().get(0);
            byte[] logoBytes = fileStorageService.readBytes(settings.getLogoPath());
            if (logoBytes != null && (styling == null || !Boolean.FALSE.equals(styling.showLogo()))) {
                XWPFRun imgRun = leftP.createRun();
                imgRun.addPicture(new ByteArrayInputStream(logoBytes), Document.PICTURE_TYPE_PNG, "logo.png", Units.toEMU(52), Units.toEMU(40));
                imgRun.addBreak();
            }
            XWPFRun orgRun = leftP.createRun();
            orgRun.setBold(true);
            orgRun.setFontSize(14);
            orgRun.setColor("0F172A");
            orgRun.setText(settings.getLetterheadTitle() != null && !settings.getLetterheadTitle().isBlank()
                    ? settings.getLetterheadTitle() : settings.getCompanyName());
            if (settings.getAddress() != null) {
                orgRun.addBreak();
                XWPFRun addrRun = leftP.createRun();
                addrRun.setFontSize(9);
                addrRun.setColor("475569");
                addrRun.setText(settings.getAddress());
            }

            XWPFParagraph rightP = lhRow.getCell(1).getParagraphs().get(0);
            rightP.setAlignment(ParagraphAlignment.RIGHT);
            XWPFRun contactRun = rightP.createRun();
            contactRun.setFontSize(9);
            contactRun.setColor("334155");
            contactRun.setText("Email: " + settings.getOfficialEmail());
            if (settings.getContactNumber() != null) {
                contactRun.addBreak();
                contactRun.setText("Phone: " + settings.getContactNumber());
            }
            if (settings.getWebsite() != null) {
                contactRun.addBreak();
                contactRun.setText("Web: " + settings.getWebsite());
            }

            // Document Header Title
            String headerTitle = styling != null && styling.headerTitle() != null && !styling.headerTitle().isBlank()
                    ? styling.headerTitle() : "OFFER OF EMPLOYMENT";
            XWPFParagraph titleP = doc.createParagraph();
            titleP.setAlignment(ParagraphAlignment.CENTER);
            titleP.setSpacingBefore(200);
            titleP.setSpacingAfter(140);
            XWPFRun titleRun = titleP.createRun();
            titleRun.setBold(true);
            titleRun.setFontSize(13);
            titleRun.setColor("1E3A8A");
            titleRun.setText(headerTitle.toUpperCase());

            // Offer metadata
            XWPFParagraph metaP = doc.createParagraph();
            metaP.setSpacingAfter(120);
            XWPFRun mr = metaP.createRun();
            mr.setFontSize(10);
            mr.setBold(true);
            mr.setText("Offer Number: " + offer.getOfferNumber() + "   |   Candidate ID: " + offer.getCandidate().getCandidateCode()
                    + "   |   Issue Date: " + (offer.getOfferIssueDate() != null ? DATE_FMT.format(offer.getOfferIssueDate()) : "Draft")
                    + "   |   Version: v" + offer.getCurrentVersion());

            // Candidate Block
            XWPFParagraph candP = doc.createParagraph();
            candP.setSpacingAfter(120);
            XWPFRun cr = candP.createRun();
            cr.setFontSize(10);
            cr.setBold(true);
            cr.setText("To, " + offer.getCandidate().getFullName());
            cr.addBreak();
            XWPFRun cr2 = candP.createRun();
            cr2.setFontSize(10);
            cr2.setText("Email: " + offer.getCandidate().getEmail() + " | Contact: " + offer.getCandidate().getPhone());
            if (offer.getCandidate().getAddress() != null && !offer.getCandidate().getAddress().isBlank()) {
                cr2.addBreak();
                cr2.setText(offer.getCandidate().getAddress());
            }

            Map<String, String> vars = renderer.buildVariables(offer, settings, comp, responsibilities);
            String subject = renderer.applyVars(offer.getSubjectLine() != null ? offer.getSubjectLine()
                    : "Offer of Employment for the Position of " + offer.getEffectiveDesignation(), vars);

            XWPFParagraph subjP = doc.createParagraph();
            subjP.setSpacingAfter(120);
            XWPFRun sr = subjP.createRun();
            sr.setBold(true);
            sr.setFontSize(10.5);
            sr.setColor("1E3A8A");
            sr.setText("Subject: " + subject);

            String intro = renderer.applyVars(offer.getIntroText() != null ? offer.getIntroText() : "", vars);
            if (!intro.isBlank()) {
                XWPFParagraph introP = doc.createParagraph();
                introP.setSpacingAfter(120);
                XWPFRun ir = introP.createRun();
                ir.setFontSize(10);
                ir.setText(intro);
            }

            // Employment Details Table
            addHeading(doc, "Employment & Engagement Details");
            XWPFTable empTbl = doc.createTable(5, 4);
            empTbl.setWidth("100%");
            setRow(empTbl.getRow(0), "Company", settings.getCompanyName(), "Department", offer.getDepartment().getName());
            setRow(empTbl.getRow(1), "Designation", offer.getEffectiveDesignation(), "Employment Type", offer.getEmploymentType());
            setRow(empTbl.getRow(2), "Work Mode", ns(offer.getWorkMode()), "Work Location", ns(offer.getWorkLocation()));
            setRow(empTbl.getRow(3), "Joining Date", offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "TBD",
                    "Working Schedule", ns(offer.getWorkingDays()) + " | " + ns(offer.getWorkingHours()));
            setRow(empTbl.getRow(4), "Reporting Manager", ns(offer.getReportingManager() != null ? offer.getReportingManager() : offer.getReportingAuthority()),
                    "Notice Period", ns(offer.getNoticePeriod()));

            // Compensation Table
            addHeading(doc, "Compensation & Payment Terms");
            String cur = comp.currency() != null ? comp.currency() : "INR";
            XWPFTable compTbl = doc.createTable(1, 4);
            compTbl.setWidth("100%");
            setRow(compTbl.getRow(0), "Model", comp.compensationType().replace('_', ' '), "Frequency", ns(comp.paymentFrequency()));
            if (comp.monthlySalary() != null || comp.annualCtc() != null) {
                setRow(compTbl.createRow(), "Monthly Salary", comp.monthlySalary() != null ? cur + " " + fmt(comp.monthlySalary()) : "N/A",
                        "Annual CTC", comp.annualCtc() != null ? cur + " " + fmt(comp.annualCtc()) : "N/A");
            }
            if (comp.monthlyStipend() != null || comp.hourlyRate() != null) {
                setRow(compTbl.createRow(), "Monthly Stipend", comp.monthlyStipend() != null ? cur + " " + fmt(comp.monthlyStipend()) : "N/A",
                        "Hourly Rate", comp.hourlyRate() != null ? cur + " " + fmt(comp.hourlyRate()) : "N/A");
            }
            if (comp.commissionPercentage() != null) {
                setRow(compTbl.createRow(), "Commission Rate", comp.commissionPercentage() + "% of Eligible Verified Team Sales",
                        "Fixed Salary", "Not Applicable");
            }
            if (comp.conversionCalculationMethod() != null) {
                String methodLabel = "PROGRESSIVE_SLAB".equals(comp.conversionCalculationMethod())
                        ? "Progressive Slab-Wise" : "Final Slab Rate Applied to All Eligible Conversions";
                setRow(compTbl.createRow(), "Calculation Method", methodLabel, "Fixed Salary",
                        comp.monthlySalary() != null ? cur + " " + fmt(comp.monthlySalary()) : "Not Applicable");
            }

            if (comp.slabs() != null && !comp.slabs().isEmpty()) {
                XWPFTable slabTbl = doc.createTable(comp.slabs().size() + 1, 2);
                slabTbl.setWidth("100%");
                slabTbl.getRow(0).getCell(0).setText("Monthly Verified Conversions");
                slabTbl.getRow(0).getCell(1).setText("Pay Per Conversion");
                for (int i = 0; i < comp.slabs().size(); i++) {
                    OfferDocumentModels.SlabSnapshot sl = comp.slabs().get(i);
                    String range = sl.maxUnits() != null ? sl.minUnits() + " - " + sl.maxUnits() : sl.minUnits() + " and above";
                    slabTbl.getRow(i + 1).getCell(0).setText(range);
                    slabTbl.getRow(i + 1).getCell(1).setText(cur + " " + fmt(sl.ratePerUnit()));
                }
            }

            // Dynamic Sections
            for (OfferDocumentModels.SectionItem sec : sections) {
                if (!sec.enabled()) continue;
                XWPFParagraph secH = doc.createParagraph();
                if (sec.pageBreakBefore()) {
                    secH.setPageBreak(true);
                }
                secH.setSpacingBefore(160);
                secH.setSpacingAfter(60);
                XWPFRun sh = secH.createRun();
                sh.setBold(true);
                sh.setFontSize(11);
                sh.setColor("1E3A8A");
                sh.setText(sec.sectionTitle());

                if ("RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()) || sec.content().contains("{{responsibilitiesList}}")) {
                    for (OfferDocumentModels.ResponsibilityItem item : responsibilities) {
                        XWPFParagraph bp = doc.createParagraph();
                        bp.setIndentationLeft(300);
                        bp.setSpacingAfter(40);
                        XWPFRun br = bp.createRun();
                        br.setBold(true);
                        br.setFontSize(10);
                        br.setText("• " + item.title() + ": ");
                        XWPFRun br2 = bp.createRun();
                        br2.setFontSize(10);
                        br2.setText(item.description());
                    }
                } else {
                    XWPFParagraph p = doc.createParagraph();
                    p.setSpacingAfter(80);
                    XWPFRun pr = p.createRun();
                    pr.setFontSize(10);
                    pr.setText(renderer.applyVars(sec.content(), vars));
                }
            }

            // Signature Block
            XWPFTable sigTbl = doc.createTable(1, 2);
            sigTbl.setWidth("100%");
            XWPFParagraph leftSig = sigTbl.getRow(0).getCell(0).getParagraphs().get(0);
            XWPFRun lsr = leftSig.createRun();
            lsr.setBold(true);
            lsr.setText("For " + settings.getCompanyName());
            lsr.addBreak();
            byte[] sigBytes = fileStorageService.readBytes(settings.getSignatureImagePath());
            if (sigBytes != null && (styling == null || !Boolean.FALSE.equals(styling.showSignature()))) {
                XWPFRun sir = leftSig.createRun();
                sir.addPicture(new ByteArrayInputStream(sigBytes), Document.PICTURE_TYPE_PNG, "sig.png", Units.toEMU(90), Units.toEMU(34));
                sir.addBreak();
            } else {
                lsr.addBreak();
                lsr.addBreak();
            }
            XWPFRun lsr2 = leftSig.createRun();
            lsr2.setText(ns(settings.getAuthorizedSignatoryName()) + " (" + ns(settings.getAuthorizedSignatoryDesignation()) + ")");

            XWPFParagraph rightSig = sigTbl.getRow(0).getCell(1).getParagraphs().get(0);
            XWPFRun rsr = rightSig.createRun();
            rsr.setBold(true);
            rsr.setText("Candidate Acceptance & Declaration");
            rsr.addBreak();
            XWPFRun rsr2 = rightSig.createRun();
            rsr2.setFontSize(9.5);
            rsr2.setText("I accept this offer and its terms.\n\nSignature: ____________________\n" + offer.getCandidate().getFullName() + " | Date: __________");

            doc.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Offer Letter DOCX", e);
        }
    }

    private void addHeading(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(160);
        p.setSpacingAfter(60);
        XWPFRun r = p.createRun();
        r.setBold(true);
        r.setFontSize(11);
        r.setColor("1E3A8A");
        r.setText(text);
    }

    private void setRow(XWPFTableRow row, String k1, String v1, String k2, String v2) {
        row.getCell(0).setText(k1);
        row.getCell(1).setText(v1);
        row.getCell(2).setText(k2);
        row.getCell(3).setText(v2);
    }

    private String fmt(BigDecimal v) { return v == null ? "0.00" : String.format("%,.2f", v); }
    private String ns(String s) { return s == null ? "" : s; }
}
