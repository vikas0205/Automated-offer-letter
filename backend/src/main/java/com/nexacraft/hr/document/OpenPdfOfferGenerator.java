package com.nexacraft.hr.document;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.nexacraft.hr.company.CompanySettings;
import com.nexacraft.hr.company.FileStorageService;
import com.nexacraft.hr.offer.OfferLetter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
public class OpenPdfOfferGenerator {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Color NAVY = new Color(30, 58, 138);
    private static final Color ROYAL = new Color(37, 99, 235);
    private static final Color PURPLE = new Color(126, 34, 206);
    private static final Color SLATE_DARK = new Color(15, 23, 42);
    private static final Color SLATE_MUTED = new Color(71, 85, 105);
    private static final Color BORDER = new Color(203, 213, 225);
    private static final String DEFAULT_HR_CONTACTS =
            "SRIDHAR - Founder's Office Associated\n" +
            "JEEVANPRASATH M - Assistant HR Manager\n" +
            "CONTACT NUMBER: 7871797667\n" +
            "CONTACT NUMBER: 7339346465";

    private final FileStorageService fileStorageService;
    private final OfferDocumentRenderer renderer;

    public OpenPdfOfferGenerator(FileStorageService fileStorageService, OfferDocumentRenderer renderer) {
        this.fileStorageService = fileStorageService;
        this.renderer = renderer;
    }

    public byte[] generatePdf(
            OfferLetter offer,
            CompanySettings settings,
            OfferDocumentModels.CompensationSnapshot comp,
            List<OfferDocumentModels.ResponsibilityItem> responsibilities,
            List<OfferDocumentModels.SectionItem> sections,
            OfferDocumentModels.StylingConfig styling
    ) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // Generous top & bottom margins so content never overlaps the repeating NexaCraft letterhead or bottom wave banner
            Document doc = new Document(PageSize.A4, 44, 44, 112, 76);
            PdfWriter writer = PdfWriter.getInstance(doc, out);

            byte[] logoBytes = (styling == null || !Boolean.FALSE.equals(styling.showLogo()))
                    ? fileStorageService.readLogoBytesOrDefault(settings.getLogoPath()) : null;

            writer.setPageEvent(new NexacraftLetterheadEvent(settings, logoBytes, styling));
            doc.open();

            Font fTitle = FontFactory.getFont(FontFactory.TIMES_BOLD, 13, SLATE_DARK);
            Font fSection = FontFactory.getFont(FontFactory.TIMES_BOLD, 11, SLATE_DARK);
            Font fBody = FontFactory.getFont(FontFactory.TIMES_ROMAN, 10.5f, SLATE_DARK);
            Font fBodyBold = FontFactory.getFont(FontFactory.TIMES_BOLD, 10.5f, SLATE_DARK);
            Font fEmail = FontFactory.getFont(FontFactory.TIMES_ROMAN, 10.5f, ROYAL);
            Font fSmall = FontFactory.getFont(FontFactory.TIMES_ROMAN, 9.5f, SLATE_MUTED);
            Font fTableHead = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

            String headerTitle = styling != null && styling.headerTitle() != null && !styling.headerTitle().isBlank()
                    ? styling.headerTitle()
                    : ("FREELANCE_HR".equals(offer.getDepartment().getCode()) ? "FREELANCE APPOINTMENT AND OFFER LETTER" : "OFFER LETTER");

            Paragraph titleP = new Paragraph(headerTitle.toUpperCase(), fTitle);
            titleP.setAlignment(Element.ALIGN_CENTER);
            titleP.setSpacingAfter(10);
            doc.add(titleP);

            // Offer Number & Date
            Paragraph meta = new Paragraph();
            meta.setSpacingAfter(8);
            meta.add(new Chunk("Offer Number: ", fBodyBold));
            meta.add(new Chunk(offer.getOfferNumber() + "\n", fBody));
            meta.add(new Chunk("Date: ", fBodyBold));
            meta.add(new Chunk(offer.getOfferIssueDate() != null ? DATE_FMT.format(offer.getOfferIssueDate()) : DATE_FMT.format(LocalDate.now()), fBody));
            doc.add(meta);

            // To Candidate
            Paragraph toP = new Paragraph();
            toP.setSpacingAfter(8);
            toP.add(new Chunk("To,\n\n", fBodyBold));
            toP.add(new Chunk(offer.getCandidate().getFullName() + "\n", fBodyBold));
            toP.add(new Chunk(offer.getCandidate().getEmail() + "\n", fEmail));
            toP.add(new Chunk(offer.getCandidate().getPhone() + "\n", fBody));
            if (offer.getCandidate().getAddress() != null && !offer.getCandidate().getAddress().isBlank()) {
                toP.add(new Chunk(offer.getCandidate().getAddress(), fBody));
            }
            doc.add(toP);

            Map<String, String> vars = renderer.buildVariables(offer, settings, comp, responsibilities);
            String subject = renderer.applyVars(offer.getSubjectLine() != null ? offer.getSubjectLine()
                    : "Offer of Employment for the Position of " + offer.getEffectiveDesignation() + ".", vars);
            Paragraph subjP = new Paragraph("Subject: " + subject, fBodyBold);
            subjP.setSpacingAfter(8);
            doc.add(subjP);

            Paragraph dearP = new Paragraph();
            dearP.setSpacingAfter(6);
            dearP.add(new Chunk("Dear ", fBody));
            dearP.add(new Chunk(offer.getCandidate().getFullName() + ",", fBodyBold));
            doc.add(dearP);

            String intro = renderer.applyVars(offer.getIntroText() != null ? offer.getIntroText() : "", vars);
            if (!intro.isBlank()) {
                Paragraph introP = new Paragraph(intro, fBody);
                introP.setSpacingAfter(8);
                doc.add(introP);
            }

            // 1. Employment Details
            Paragraph h1 = new Paragraph("1. Employment Details", fSection);
            h1.setSpacingBefore(4);
            h1.setSpacingAfter(4);
            doc.add(h1);

            com.lowagie.text.List empList = new com.lowagie.text.List(com.lowagie.text.List.UNORDERED);
            empList.setIndentationLeft(16);
            addBullet(empList, "Candidate Name", offer.getCandidate().getFullName(), fBodyBold, fBody);
            addBullet(empList, "Candidate ID", offer.getCandidate().getCandidateCode(), fBodyBold, fBody);
            if (offer.getEmployeeCode() != null && !offer.getEmployeeCode().isBlank()) {
                addBullet(empList, "Employee ID", offer.getEmployeeCode(), fBodyBold, fBody);
            }
            addBullet(empList, "Designation", offer.getEffectiveDesignation(), fBodyBold, fBody);
            addBullet(empList, "Department", offer.getDepartment().getName(), fBodyBold, fBody);
            addBullet(empList, "Employment Type", offer.getEmploymentType(), fBodyBold, fBody);
            addBullet(empList, "Work Mode", ns(offer.getWorkMode()), fBodyBold, fBody);
            addBullet(empList, "Reporting To", ns(offer.getReportingManager() != null ? offer.getReportingManager() : offer.getReportingAuthority()), fBodyBold, fBody);
            addBullet(empList, "Date of Joining", offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "To be confirmed", fBodyBold, fBody);
            addBullet(empList, "Work Location", ns(offer.getWorkLocation()), fBodyBold, fBody);
            doc.add(empList);

            // 2. Salary and Compensation
            Paragraph h2 = new Paragraph("2. Salary and Compensation", fSection);
            h2.setSpacingBefore(8);
            h2.setSpacingAfter(4);
            doc.add(h2);

            Paragraph salIntro = new Paragraph("Your salary or stipend will be as follows:", fBody);
            salIntro.setSpacingAfter(4);
            doc.add(salIntro);

            String cur = comp.currency() != null ? comp.currency() : "INR";
            String sym = "INR".equalsIgnoreCase(cur) ? "INR " : cur + " ";
            com.lowagie.text.List compList = new com.lowagie.text.List(com.lowagie.text.List.UNORDERED);
            compList.setIndentationLeft(16);
            if (comp.salaryRange() != null && !comp.salaryRange().isBlank()) {
                addBullet(compList, "Monthly Salary/Stipend", comp.salaryRange(), fBodyBold, fBody);
            } else if (comp.monthlySalary() != null) {
                addBullet(compList, "Monthly Salary/Stipend", sym + fmt(comp.monthlySalary()), fBodyBold, fBody);
            } else if (comp.monthlyStipend() != null) {
                addBullet(compList, "Monthly Stipend", sym + fmt(comp.monthlyStipend()), fBodyBold, fBody);
            }
            if (comp.annualCtc() != null) {
                addBullet(compList, "Annual CTC (if applicable)", sym + fmt(comp.annualCtc()), fBodyBold, fBody);
            }
            if (comp.hourlyRate() != null) {
                addBullet(compList, "Hourly Rate", sym + fmt(comp.hourlyRate()), fBodyBold, fBody);
            }
            if (comp.commissionPercentage() != null) {
                addBullet(compList, "Commission Rate", comp.commissionPercentage() + "% of Eligible Verified Team Sales", fBodyBold, fBody);
                addBullet(compList, "Fixed Monthly Salary", "Not Applicable (unless agreed)", fBodyBold, fBody);
            }
            if (comp.conversionCalculationMethod() != null) {
                String methodLabel = "PROGRESSIVE_SLAB".equals(comp.conversionCalculationMethod())
                        ? "Progressive Slab-Wise" : "Final Slab Rate Applied to All Eligible Conversions";
                addBullet(compList, "Slab Calculation Method", methodLabel, fBodyBold, fBody);
            }
            doc.add(compList);

            if (comp.slabs() != null && !comp.slabs().isEmpty()) {
                PdfPTable slabTbl = new PdfPTable(new float[]{3f, 2f});
                slabTbl.setWidthPercentage(100);
                slabTbl.setSpacingBefore(6);
                slabTbl.setSpacingAfter(6);
                PdfPCell cH1 = new PdfPCell(new Phrase("Monthly Successful Verified Conversions", fTableHead));
                cH1.setBackgroundColor(NAVY);
                cH1.setPadding(5);
                PdfPCell cH2 = new PdfPCell(new Phrase("Pay Per Conversion", fTableHead));
                cH2.setBackgroundColor(NAVY);
                cH2.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cH2.setPadding(5);
                slabTbl.addCell(cH1);
                slabTbl.addCell(cH2);
                for (OfferDocumentModels.SlabSnapshot sl : comp.slabs()) {
                    String range = sl.maxUnits() != null ? sl.minUnits() + " – " + sl.maxUnits() : sl.minUnits() + " and above";
                    PdfPCell c1 = new PdfPCell(new Phrase(range, fBody));
                    c1.setPadding(5);
                    c1.setBorderColor(BORDER);
                    PdfPCell c2 = new PdfPCell(new Phrase(sym + fmt(sl.ratePerUnit()), fBodyBold));
                    c2.setPadding(5);
                    c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    c2.setBorderColor(BORDER);
                    slabTbl.addCell(c1);
                    slabTbl.addCell(c2);
                }
                doc.add(slabTbl);
            }

            Paragraph salNote = new Paragraph(
                    "The detailed salary structure, payment schedule, and applicable benefits will be communicated separately or provided in the compensation annexure.",
                    fBody);
            salNote.setSpacingBefore(4);
            salNote.setSpacingAfter(6);
            doc.add(salNote);

            // Dynamic Sections 3..N
            for (OfferDocumentModels.SectionItem sec : sections) {
                if (!sec.enabled()) continue;
                if ("EMPLOYMENT_DETAILS".equalsIgnoreCase(sec.sectionKey())
                        || "COMPENSATION".equalsIgnoreCase(sec.sectionKey())) {
                    continue;
                }
                if (sec.pageBreakBefore()) {
                    doc.newPage();
                }
                Paragraph secTitle = new Paragraph(sec.sectionTitle(), fSection);
                secTitle.setSpacingBefore(6);
                secTitle.setSpacingAfter(3);
                doc.add(secTitle);

                boolean hasRespToken = sec.content().contains("{{responsibilitiesList}}");
                String resolved = renderer.applyVars(sec.content().replace("{{responsibilitiesList}}", ""), vars).trim();
                if (!resolved.isBlank()) {
                    Paragraph p = new Paragraph(resolved, fBody);
                    p.setSpacingAfter(4);
                    doc.add(p);
                }
                if ((hasRespToken || "ROLES_RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()) || "RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()))
                        && responsibilities != null && !responsibilities.isEmpty()) {
                    com.lowagie.text.List list = new com.lowagie.text.List(com.lowagie.text.List.UNORDERED);
                    list.setIndentationLeft(16);
                    for (OfferDocumentModels.ResponsibilityItem item : responsibilities) {
                        ListItem li = new ListItem();
                        li.add(new Chunk(item.title() + ": ", fBodyBold));
                        li.add(new Chunk(item.description(), fBody));
                        list.add(li);
                    }
                    doc.add(list);
                }
            }

            // Acceptance, Signature & HR Contacts Block
            Paragraph accHeading = new Paragraph("CANDIDATE ACCEPTANCE", fSection);
            accHeading.setSpacingBefore(14);
            accHeading.setSpacingAfter(4);
            doc.add(accHeading);

            Paragraph accBody = new Paragraph(
                    "I, " + offer.getCandidate().getFullName() + ", hereby accept the employment offer from " + settings.getCompanyName()
                            + " and agree to the applicable terms and conditions stated in this letter.",
                    fBody);
            accBody.setSpacingAfter(12);
            doc.add(accBody);

            PdfPTable sigTable = new PdfPTable(2);
            sigTable.setWidthPercentage(100);
            sigTable.setKeepTogether(true);

            PdfPCell companySig = new PdfPCell();
            companySig.setBorder(Rectangle.NO_BORDER);
            companySig.addElement(new Paragraph("For " + settings.getCompanyName().toUpperCase(), fBodyBold));
            byte[] sigBytes = fileStorageService.readBytes(settings.getSignatureImagePath());
            if (sigBytes != null && (styling == null || !Boolean.FALSE.equals(styling.showSignature()))) {
                Image sigImg = Image.getInstance(sigBytes);
                sigImg.scaleToFit(105, 42);
                companySig.addElement(sigImg);
            } else {
                companySig.addElement(new Paragraph("\n\n", fBody));
            }
            byte[] sealBytes = fileStorageService.readBytes(settings.getCompanySealPath());
            if (sealBytes != null && (styling == null || !Boolean.FALSE.equals(styling.showSeal()))) {
                Image sealImg = Image.getInstance(sealBytes);
                sealImg.scaleToFit(50, 50);
                companySig.addElement(sealImg);
            }
            companySig.addElement(new Paragraph(ns(settings.getAuthorizedSignatoryName()), fBody));
            companySig.addElement(new Paragraph(ns(settings.getAuthorizedSignatoryDesignation()), fBody));

            PdfPCell candSig = new PdfPCell();
            candSig.setBorder(Rectangle.NO_BORDER);
            candSig.setVerticalAlignment(Element.ALIGN_BOTTOM);
            candSig.addElement(new Paragraph("\n\n\n___________________________", fBody));
            candSig.addElement(new Paragraph(offer.getCandidate().getFullName(), fBodyBold));
            candSig.addElement(new Paragraph("Candidate Signature & Date", fSmall));

            sigTable.addCell(companySig);
            sigTable.addCell(candSig);
            doc.add(sigTable);

            String hrContacts = styling != null && styling.hrContactsText() != null && !styling.hrContactsText().isBlank()
                    ? styling.hrContactsText() : DEFAULT_HR_CONTACTS;
            Paragraph queriesH = new Paragraph("For any queries or clarification, please contact:", fBodyBold);
            queriesH.setSpacingBefore(14);
            queriesH.setSpacingAfter(4);
            doc.add(queriesH);
            Paragraph queriesB = new Paragraph(hrContacts, fBodyBold);
            doc.add(queriesB);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Offer Letter PDF", e);
        }
    }

    private void addBullet(com.lowagie.text.List list, String label, String val, Font fk, Font fv) {
        ListItem li = new ListItem();
        li.add(new Chunk(label + ": ", fk));
        li.add(new Chunk(val != null && !val.isBlank() ? val : "—", fv));
        list.add(li);
    }

    private String fmt(BigDecimal v) { return v == null ? "0.00" : String.format("%,.2f", v); }
    private String ns(String s) { return s == null ? "" : s; }

    private static class NexacraftLetterheadEvent extends PdfPageEventHelper {
        private final CompanySettings settings;
        private final byte[] logoBytes;
        private final OfferDocumentModels.StylingConfig styling;
        private PdfTemplate totalPages;
        private BaseFont bfBold;
        private BaseFont bfReg;

        NexacraftLetterheadEvent(CompanySettings settings, byte[] logoBytes, OfferDocumentModels.StylingConfig styling) {
            this.settings = settings;
            this.logoBytes = logoBytes;
            this.styling = styling;
        }

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            totalPages = writer.getDirectContent().createTemplate(28, 12);
            try {
                bfBold = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
                bfReg = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            float w = document.getPageSize().getWidth();
            float h = document.getPageSize().getHeight();

            // Top decorative navy/purple wave strip
            cb.saveState();
            cb.setColorFill(NAVY);
            cb.moveTo(0, h);
            cb.lineTo(w * 0.62f, h);
            cb.curveTo(w * 0.40f, h - 18, w * 0.20f, h - 22, 0, h - 12);
            cb.closePathFillStroke();

            cb.setColorFill(PURPLE);
            cb.moveTo(w * 0.55f, h);
            cb.lineTo(w, h);
            cb.lineTo(w, h - 18);
            cb.curveTo(w * 0.80f, h - 10, w * 0.65f, h - 6, w * 0.55f, h);
            cb.closePathFillStroke();
            cb.restoreState();

            // Header Brand Name & Contact Info
            try {
                if (logoBytes != null) {
                    Image logo = Image.getInstance(logoBytes);
                    logo.scaleToFit(50, 48);
                    logo.setAbsolutePosition(44, h - 85);
                    cb.addImage(logo);
                }
            } catch (Exception ignored) {}

            float brandX = logoBytes != null ? 102 : 44;
            cb.beginText();
            cb.setFontAndSize(bfBold, 17);
            cb.setColorFill(SLATE_DARK);
            String title = settings.getLetterheadTitle() != null && !settings.getLetterheadTitle().isBlank()
                    ? settings.getLetterheadTitle() : settings.getCompanyName();
            cb.showTextAligned(Element.ALIGN_LEFT, title, brandX, h - 55, 0);
            cb.setFontAndSize(bfReg, 8.5f);
            cb.setColorFill(SLATE_MUTED);
            if (settings.getLetterheadSubtitle() != null) {
                cb.showTextAligned(Element.ALIGN_LEFT, settings.getLetterheadSubtitle(), brandX, h - 68, 0);
            }
            cb.endText();

            // Vertical separator + right contact details
            float sepX = w - 215;
            cb.setColorStroke(SLATE_DARK);
            cb.setLineWidth(0.9f);
            cb.moveTo(sepX, h - 36);
            cb.lineTo(sepX, h - 84);
            cb.stroke();

            cb.beginText();
            cb.setFontAndSize(bfReg, 7.8f);
            cb.setColorFill(SLATE_DARK);
            float cx = sepX + 10;
            if (settings.getContactNumber() != null) {
                cb.showTextAligned(Element.ALIGN_LEFT, settings.getContactNumber(), cx, h - 42, 0);
            }
            cb.showTextAligned(Element.ALIGN_LEFT, settings.getOfficialEmail(), cx, h - 53, 0);
            if (settings.getWebsite() != null) {
                cb.showTextAligned(Element.ALIGN_LEFT, settings.getWebsite().replace("https://", ""), cx, h - 64, 0);
            }
            if (settings.getAddress() != null) {
                String addr = settings.getAddress();
                String line1 = addr.length() > 42 ? addr.substring(0, 42) : addr;
                String line2 = addr.length() > 42 ? addr.substring(42).trim() : "";
                cb.showTextAligned(Element.ALIGN_LEFT, line1, cx, h - 75, 0);
                if (!line2.isBlank()) cb.showTextAligned(Element.ALIGN_LEFT, line2, cx, h - 84, 0);
            }
            cb.endText();

            // Crisp blue horizontal divider under letterhead
            cb.setColorStroke(ROYAL);
            cb.setLineWidth(1.5f);
            cb.moveTo(44, h - 94);
            cb.lineTo(w - 44, h - 94);
            cb.stroke();

            // Bottom Wave Banner + Tagline + Page X of Y
            cb.saveState();
            cb.setColorFill(NAVY);
            cb.moveTo(0, 0);
            cb.lineTo(w * 0.65f, 0);
            cb.lineTo(w * 0.65f, 36);
            cb.curveTo(w * 0.38f, 44, w * 0.16f, 52, 0, 56);
            cb.closePathFillStroke();

            cb.setColorFill(PURPLE);
            cb.moveTo(w * 0.60f, 0);
            cb.lineTo(w, 0);
            cb.lineTo(w, 42);
            cb.curveTo(w * 0.85f, 34, w * 0.72f, 34, w * 0.60f, 36);
            cb.closePathFillStroke();
            cb.restoreState();

            String footerTxt = styling != null && styling.footerText() != null && !styling.footerText().isBlank()
                    ? styling.footerText() : "IDEAS  /  WEBSITES  /  BRANDS  /  GROWTH";

            cb.beginText();
            cb.setFontAndSize(bfBold, 7.8f);
            cb.setColorFill(Color.WHITE);
            cb.showTextAligned(Element.ALIGN_LEFT,
                    footerTxt.length() > 55 ? footerTxt.substring(0, 55) : footerTxt, 44, 15, 0);
            cb.showTextAligned(Element.ALIGN_RIGHT, "LET'S BUILD SOMETHING GREAT", w - 44, 15, 0);

            cb.setFontAndSize(bfReg, 7.5f);
            cb.setColorFill(SLATE_MUTED);
            String pgStr = "Page " + writer.getPageNumber() + " of ";
            cb.showTextAligned(Element.ALIGN_RIGHT, pgStr, w - 58, 52, 0);
            cb.endText();
            cb.addTemplate(totalPages, w - 56, 52);
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            totalPages.beginText();
            totalPages.setFontAndSize(bfReg, 7.5f);
            totalPages.setColorFill(SLATE_MUTED);
            totalPages.showText(String.valueOf(writer.getPageNumber() - 1));
            totalPages.endText();
        }
    }
}
