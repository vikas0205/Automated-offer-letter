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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
public class ApachePoiDocxOfferGenerator {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String DEFAULT_HR_CONTACTS =
            "SRIDHAR - Founder's Office Associated\n" +
            "JEEVANPRASATH M - Assistant HR Manager\n" +
            "CONTACT NUMBER: 7871797667\n" +
            "CONTACT NUMBER: 7339346465";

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
            CTSectPr sectPr = doc.getDocument().getBody().addNewSectPr();
            CTPageMar pageMar = sectPr.addNewPgMar();
            pageMar.setLeft(BigInteger.valueOf(900));
            pageMar.setRight(BigInteger.valueOf(900));
            pageMar.setTop(BigInteger.valueOf(900));
            pageMar.setBottom(BigInteger.valueOf(900));

            // Footer with NexaCraft tagline + page numbers
            XWPFHeaderFooterPolicy policy = new XWPFHeaderFooterPolicy(doc, sectPr);
            XWPFFooter footer = policy.createFooter(XWPFHeaderFooterPolicy.DEFAULT);
            XWPFParagraph fp = footer.createParagraph();
            fp.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun fr = fp.createRun();
            fr.setFontSize(8);
            fr.setColor("64748B");
            String footerText = styling != null && styling.footerText() != null && !styling.footerText().isBlank()
                    ? styling.footerText() : "IDEAS / WEBSITES / BRANDS / GROWTH — LET'S BUILD SOMETHING GREAT";
            fr.setText(footerText + "   |   Page ");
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
            byte[] logoBytes = (styling == null || !Boolean.FALSE.equals(styling.showLogo()))
                    ? fileStorageService.readLogoBytesOrDefault(settings.getLogoPath()) : null;
            if (logoBytes != null) {
                XWPFRun imgRun = leftP.createRun();
                imgRun.addPicture(new ByteArrayInputStream(logoBytes), Document.PICTURE_TYPE_PNG, "logo.png", Units.toEMU(48), Units.toEMU(48));
                imgRun.addBreak();
            }
            XWPFRun orgRun = leftP.createRun();
            orgRun.setBold(true);
            orgRun.setFontSize(15);
            orgRun.setColor("0F172A");
            orgRun.setText(settings.getLetterheadTitle() != null && !settings.getLetterheadTitle().isBlank()
                    ? settings.getLetterheadTitle() : settings.getCompanyName());
            if (settings.getLetterheadSubtitle() != null) {
                orgRun.addBreak();
                XWPFRun subRun = leftP.createRun();
                subRun.setFontSize(9.5);
                subRun.setColor("475569");
                subRun.setText(settings.getLetterheadSubtitle());
            }

            XWPFParagraph rightP = lhRow.getCell(1).getParagraphs().get(0);
            rightP.setAlignment(ParagraphAlignment.RIGHT);
            XWPFRun contactRun = rightP.createRun();
            contactRun.setFontSize(9);
            contactRun.setColor("334155");
            if (settings.getContactNumber() != null) {
                contactRun.setText(settings.getContactNumber());
                contactRun.addBreak();
            }
            contactRun.setText(settings.getOfficialEmail());
            if (settings.getWebsite() != null) {
                contactRun.addBreak();
                contactRun.setText(settings.getWebsite().replace("https://", ""));
            }
            if (settings.getAddress() != null) {
                contactRun.addBreak();
                contactRun.setText(settings.getAddress());
            }

            // Title
            String headerTitle = styling != null && styling.headerTitle() != null && !styling.headerTitle().isBlank()
                    ? styling.headerTitle()
                    : ("FREELANCE_HR".equals(offer.getDepartment().getCode()) ? "FREELANCE APPOINTMENT AND OFFER LETTER" : "OFFER LETTER");
            XWPFParagraph titleP = doc.createParagraph();
            titleP.setAlignment(ParagraphAlignment.CENTER);
            titleP.setSpacingBefore(180);
            titleP.setSpacingAfter(120);
            XWPFRun titleRun = titleP.createRun();
            titleRun.setBold(true);
            titleRun.setFontSize(13);
            titleRun.setColor("0F172A");
            titleRun.setText(headerTitle.toUpperCase());

            // Offer Number & Date
            XWPFParagraph metaP = doc.createParagraph();
            metaP.setSpacingAfter(100);
            XWPFRun mr = metaP.createRun();
            mr.setBold(true);
            mr.setFontSize(10.5);
            mr.setText("Offer Number: " + offer.getOfferNumber());
            mr.addBreak();
            mr.setText("Date: " + (offer.getOfferIssueDate() != null ? DATE_FMT.format(offer.getOfferIssueDate()) : DATE_FMT.format(LocalDate.now())));

            // Candidate Details
            XWPFParagraph candP = doc.createParagraph();
            candP.setSpacingAfter(100);
            XWPFRun cr = candP.createRun();
            cr.setBold(true);
            cr.setFontSize(10.5);
            cr.setText("To,");
            cr.addBreak();
            cr.setText(offer.getCandidate().getFullName());
            cr.addBreak();
            XWPFRun cr2 = candP.createRun();
            cr2.setFontSize(10.5);
            cr2.setText(offer.getCandidate().getEmail() + "\n" + offer.getCandidate().getPhone());

            Map<String, String> vars = renderer.buildVariables(offer, settings, comp, responsibilities);
            String subject = renderer.applyVars(offer.getSubjectLine() != null ? offer.getSubjectLine()
                    : "Offer of Employment for the Position of " + offer.getEffectiveDesignation() + ".", vars);

            XWPFParagraph subjP = doc.createParagraph();
            subjP.setSpacingAfter(100);
            XWPFRun sr = subjP.createRun();
            sr.setBold(true);
            sr.setFontSize(10.5);
            sr.setText("Subject: " + subject);

            XWPFParagraph dearP = doc.createParagraph();
            dearP.setSpacingAfter(80);
            XWPFRun dr = dearP.createRun();
            dr.setFontSize(10.5);
            dr.setText("Dear " + offer.getCandidate().getFullName() + ",");

            String intro = renderer.applyVars(offer.getIntroText() != null ? offer.getIntroText() : "", vars);
            if (!intro.isBlank()) {
                XWPFParagraph introP = doc.createParagraph();
                introP.setSpacingAfter(100);
                XWPFRun ir = introP.createRun();
                ir.setFontSize(10.5);
                ir.setText(intro);
            }

            // 1. Employment Details
            addHeading(doc, "1. Employment Details");
            addBullet(doc, "Candidate Name", offer.getCandidate().getFullName());
            addBullet(doc, "Candidate ID", offer.getCandidate().getCandidateCode());
            if (offer.getEmployeeCode() != null && !offer.getEmployeeCode().isBlank()) {
                addBullet(doc, "Employee ID", offer.getEmployeeCode());
            }
            addBullet(doc, "Designation", offer.getEffectiveDesignation());
            addBullet(doc, "Department", offer.getDepartment().getName());
            addBullet(doc, "Employment Type", offer.getEmploymentType());
            addBullet(doc, "Work Mode", ns(offer.getWorkMode()));
            addBullet(doc, "Reporting To", ns(offer.getReportingManager() != null ? offer.getReportingManager() : offer.getReportingAuthority()));
            addBullet(doc, "Date of Joining", offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "To be confirmed");
            addBullet(doc, "Work Location", ns(offer.getWorkLocation()));

            // 2. Salary and Compensation
            addHeading(doc, "2. Salary and Compensation");
            XWPFParagraph salP = doc.createParagraph();
            salP.setSpacingAfter(60);
            XWPFRun salR = salP.createRun();
            salR.setFontSize(10.5);
            salR.setText("Your salary or stipend will be as follows:");

            String cur = comp.currency() != null ? comp.currency() : "INR";
            String sym = "INR".equalsIgnoreCase(cur) ? "INR " : cur + " ";
            if (comp.salaryRange() != null && !comp.salaryRange().isBlank()) {
                addBullet(doc, "Monthly Salary/Stipend", comp.salaryRange());
            } else if (comp.monthlySalary() != null) {
                addBullet(doc, "Monthly Salary/Stipend", sym + fmt(comp.monthlySalary()));
            } else if (comp.monthlyStipend() != null) {
                addBullet(doc, "Monthly Stipend", sym + fmt(comp.monthlyStipend()));
            }
            if (comp.annualCtc() != null) addBullet(doc, "Annual CTC (if applicable)", sym + fmt(comp.annualCtc()));
            if (comp.commissionPercentage() != null) addBullet(doc, "Commission Rate", comp.commissionPercentage() + "% of Eligible Verified Team Sales");

            if (comp.slabs() != null && !comp.slabs().isEmpty()) {
                XWPFTable slabTbl = doc.createTable(comp.slabs().size() + 1, 2);
                slabTbl.setWidth("100%");
                slabTbl.getRow(0).getCell(0).setText("Monthly Verified Conversions");
                slabTbl.getRow(0).getCell(1).setText("Pay Per Conversion");
                for (int i = 0; i < comp.slabs().size(); i++) {
                    OfferDocumentModels.SlabSnapshot sl = comp.slabs().get(i);
                    String range = sl.maxUnits() != null ? sl.minUnits() + " - " + sl.maxUnits() : sl.minUnits() + " and above";
                    slabTbl.getRow(i + 1).getCell(0).setText(range);
                    slabTbl.getRow(i + 1).getCell(1).setText(sym + fmt(sl.ratePerUnit()));
                }
            }

            // Dynamic Sections 3..N
            for (OfferDocumentModels.SectionItem sec : sections) {
                if (!sec.enabled()) continue;
                if ("EMPLOYMENT_DETAILS".equalsIgnoreCase(sec.sectionKey())
                        || "COMPENSATION".equalsIgnoreCase(sec.sectionKey())) {
                    continue;
                }
                XWPFParagraph secH = doc.createParagraph();
                if (sec.pageBreakBefore()) {
                    secH.setPageBreak(true);
                }
                secH.setSpacingBefore(140);
                secH.setSpacingAfter(50);
                XWPFRun sh = secH.createRun();
                sh.setBold(true);
                sh.setFontSize(11);
                sh.setText(sec.sectionTitle());

                boolean hasRespToken = sec.content().contains("{{responsibilitiesList}}");
                String resolved = renderer.applyVars(sec.content().replace("{{responsibilitiesList}}", ""), vars).trim();
                if (!resolved.isBlank()) {
                    XWPFParagraph p = doc.createParagraph();
                    p.setSpacingAfter(60);
                    XWPFRun pr = p.createRun();
                    pr.setFontSize(10.5);
                    pr.setText(resolved);
                }
                if ((hasRespToken || "ROLES_RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()) || "RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()))
                        && responsibilities != null && !responsibilities.isEmpty()) {
                    for (OfferDocumentModels.ResponsibilityItem item : responsibilities) {
                        addBullet(doc, item.title(), item.description());
                    }
                }
            }

            // Candidate Acceptance & Signatory
            addHeading(doc, "CANDIDATE ACCEPTANCE");
            XWPFParagraph accP = doc.createParagraph();
            accP.setSpacingAfter(140);
            XWPFRun accR = accP.createRun();
            accR.setFontSize(10.5);
            accR.setText("I, " + offer.getCandidate().getFullName() + ", hereby accept the employment offer from "
                    + settings.getCompanyName() + " and agree to the applicable terms and conditions stated in this letter.");

            XWPFTable sigTbl = doc.createTable(1, 2);
            sigTbl.setWidth("100%");
            XWPFParagraph leftSig = sigTbl.getRow(0).getCell(0).getParagraphs().get(0);
            XWPFRun lsr = leftSig.createRun();
            lsr.setBold(true);
            lsr.setText("For " + settings.getCompanyName().toUpperCase());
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
            lsr2.setText(ns(settings.getAuthorizedSignatoryName()) + "\n" + ns(settings.getAuthorizedSignatoryDesignation()));

            XWPFParagraph rightSig = sigTbl.getRow(0).getCell(1).getParagraphs().get(0);
            XWPFRun rsr2 = rightSig.createRun();
            rsr2.setFontSize(10);
            rsr2.setText("\n\nSignature: ____________________\n" + offer.getCandidate().getFullName() + " | Date: __________");

            String hrContacts = styling != null && styling.hrContactsText() != null && !styling.hrContactsText().isBlank()
                    ? styling.hrContactsText() : DEFAULT_HR_CONTACTS;
            addHeading(doc, "For any queries or clarification, please contact:");
            XWPFParagraph qp = doc.createParagraph();
            XWPFRun qr = qp.createRun();
            qr.setBold(true);
            qr.setFontSize(10);
            qr.setText(hrContacts);

            doc.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Offer Letter DOCX", e);
        }
    }

    private void addHeading(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(140);
        p.setSpacingAfter(50);
        XWPFRun r = p.createRun();
        r.setBold(true);
        r.setFontSize(11);
        r.setColor("0F172A");
        r.setText(text);
    }

    private void addBullet(XWPFDocument doc, String label, String val) {
        XWPFParagraph bp = doc.createParagraph();
        bp.setIndentationLeft(280);
        bp.setSpacingAfter(30);
        XWPFRun br = bp.createRun();
        br.setBold(true);
        br.setFontSize(10.5);
        br.setText("• " + label + ": ");
        XWPFRun br2 = bp.createRun();
        br2.setFontSize(10.5);
        br2.setText(val != null && !val.isBlank() ? val : "—");
    }

    private String fmt(BigDecimal v) { return v == null ? "0.00" : String.format("%,.2f", v); }
    private String ns(String s) { return s == null ? "" : s; }
}
