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
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
public class OpenPdfOfferGenerator {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final Color NAVY = new Color(30, 58, 138);
    private static final Color SLATE_DARK = new Color(15, 23, 42);
    private static final Color SLATE_MUTED = new Color(71, 85, 105);
    private static final Color BG_LIGHT = new Color(248, 250, 252);
    private static final Color BORDER = new Color(203, 213, 225);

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
            Document doc = new Document(PageSize.A4, 42, 42, 48, 52);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            String footerText = styling != null && styling.footerText() != null && !styling.footerText().isBlank()
                    ? styling.footerText() : settings.getDocumentFooter();
            writer.setPageEvent(new HeaderFooterPageEvent(settings.getCompanyName(), offer.getOfferNumber(), footerText));
            doc.open();

            Font fBrand = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, SLATE_DARK);
            Font fSub = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, NAVY);
            Font fSmall = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, SLATE_MUTED);
            Font fTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, NAVY);
            Font fSection = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, NAVY);
            Font fBody = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, SLATE_DARK);
            Font fBodyBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, SLATE_DARK);
            Font fTableHead = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

            // Letterhead Table
            PdfPTable letterhead = new PdfPTable(new float[]{1.2f, 4.5f, 2.8f});
            letterhead.setWidthPercentage(100);
            letterhead.setSpacingAfter(10);

            PdfPCell logoCell = new PdfPCell();
            logoCell.setBorder(Rectangle.BOTTOM);
            logoCell.setBorderColorBottom(NAVY);
            logoCell.setBorderWidthBottom(2f);
            logoCell.setPaddingBottom(8);
            byte[] logoBytes = fileStorageService.readBytes(settings.getLogoPath());
            if (logoBytes != null && (styling == null || !Boolean.FALSE.equals(styling.showLogo()))) {
                Image img = Image.getInstance(logoBytes);
                img.scaleToFit(55, 45);
                logoCell.addElement(img);
            }
            letterhead.addCell(logoCell);

            PdfPCell orgCell = new PdfPCell();
            orgCell.setBorder(Rectangle.BOTTOM);
            orgCell.setBorderColorBottom(NAVY);
            orgCell.setBorderWidthBottom(2f);
            orgCell.setPaddingBottom(8);
            orgCell.addElement(new Paragraph(
                    settings.getLetterheadTitle() != null && !settings.getLetterheadTitle().isBlank()
                            ? settings.getLetterheadTitle() : settings.getCompanyName(), fBrand));
            if (settings.getLetterheadSubtitle() != null) {
                orgCell.addElement(new Paragraph(settings.getLetterheadSubtitle(), fSub));
            }
            if (settings.getAddress() != null) {
                orgCell.addElement(new Paragraph(settings.getAddress(), fSmall));
            }
            letterhead.addCell(orgCell);

            PdfPCell contactCell = new PdfPCell();
            contactCell.setBorder(Rectangle.BOTTOM);
            contactCell.setBorderColorBottom(NAVY);
            contactCell.setBorderWidthBottom(2f);
            contactCell.setPaddingBottom(8);
            contactCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph contactP = new Paragraph();
            contactP.setAlignment(Element.ALIGN_RIGHT);
            contactP.setFont(fSmall);
            contactP.add("Email: " + settings.getOfficialEmail() + "\n");
            if (settings.getContactNumber() != null) contactP.add("Phone: " + settings.getContactNumber() + "\n");
            if (settings.getWebsite() != null) contactP.add("Web: " + settings.getWebsite());
            contactCell.addElement(contactP);
            letterhead.addCell(contactCell);
            doc.add(letterhead);

            // Header Title
            String headerTitle = styling != null && styling.headerTitle() != null && !styling.headerTitle().isBlank()
                    ? styling.headerTitle() : "OFFER OF EMPLOYMENT";
            Paragraph titleP = new Paragraph(headerTitle.toUpperCase(), fTitle);
            titleP.setAlignment(Element.ALIGN_CENTER);
            titleP.setSpacingBefore(4);
            titleP.setSpacingAfter(10);
            doc.add(titleP);

            // Document metadata box
            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(10);
            meta.addCell(metaCell("Offer Number: " + offer.getOfferNumber() + "\nCandidate ID: " + offer.getCandidate().getCandidateCode(), fBody, Element.ALIGN_LEFT));
            meta.addCell(metaCell("Issue Date: " + (offer.getOfferIssueDate() != null ? DATE_FMT.format(offer.getOfferIssueDate()) : "Draft")
                    + "\nDocument Version: v" + offer.getCurrentVersion(), fBody, Element.ALIGN_RIGHT));
            doc.add(meta);

            // Candidate Details
            Paragraph toP = new Paragraph();
            toP.setSpacingAfter(8);
            toP.add(new Chunk("To,\n", fBodyBold));
            toP.add(new Chunk(offer.getCandidate().getFullName() + "\n", fBodyBold));
            toP.add(new Chunk("Email: " + offer.getCandidate().getEmail() + " | Contact: " + offer.getCandidate().getPhone() + "\n", fBody));
            if (offer.getCandidate().getAddress() != null && !offer.getCandidate().getAddress().isBlank()) {
                toP.add(new Chunk(offer.getCandidate().getAddress(), fBody));
            }
            doc.add(toP);

            Map<String, String> vars = renderer.buildVariables(offer, settings, comp, responsibilities);
            String subject = renderer.applyVars(offer.getSubjectLine() != null ? offer.getSubjectLine()
                    : "Offer of Employment for the Position of " + offer.getEffectiveDesignation(), vars);
            PdfPTable subjBox = new PdfPTable(1);
            subjBox.setWidthPercentage(100);
            subjBox.setSpacingAfter(8);
            PdfPCell subjCell = new PdfPCell(new Phrase("Subject: " + subject, fBodyBold));
            subjCell.setBackgroundColor(new Color(239, 246, 255));
            subjCell.setBorderColor(new Color(29, 78, 216));
            subjCell.setBorderWidthLeft(3f);
            subjCell.setBorderWidthTop(0);
            subjCell.setBorderWidthRight(0);
            subjCell.setBorderWidthBottom(0);
            subjCell.setPadding(7);
            subjBox.addCell(subjCell);
            doc.add(subjBox);

            String intro = renderer.applyVars(offer.getIntroText() != null ? offer.getIntroText() : "", vars);
            if (!intro.isBlank()) {
                Paragraph introP = new Paragraph(intro, fBody);
                introP.setSpacingAfter(8);
                doc.add(introP);
            }

            // Employment Details Table
            Paragraph empHeading = new Paragraph("Employment & Engagement Details", fSection);
            empHeading.setSpacingBefore(4);
            empHeading.setSpacingAfter(5);
            doc.add(empHeading);

            PdfPTable empTbl = new PdfPTable(new float[]{1.4f, 2f, 1.4f, 2f});
            empTbl.setWidthPercentage(100);
            empTbl.setSpacingAfter(10);
            addKvRow(empTbl, "Company", settings.getCompanyName(), "Department", offer.getDepartment().getName(), fBodyBold, fBody);
            addKvRow(empTbl, "Designation", offer.getEffectiveDesignation(), "Employment Type", offer.getEmploymentType(), fBodyBold, fBody);
            addKvRow(empTbl, "Work Mode", ns(offer.getWorkMode()), "Work Location", ns(offer.getWorkLocation()), fBodyBold, fBody);
            addKvRow(empTbl, "Joining Date", offer.getJoiningDate() != null ? DATE_FMT.format(offer.getJoiningDate()) : "TBD",
                    "Working Schedule", ns(offer.getWorkingDays()) + " | " + ns(offer.getWorkingHours()), fBodyBold, fBody);
            addKvRow(empTbl, "Reporting Manager", ns(offer.getReportingManager() != null ? offer.getReportingManager() : offer.getReportingAuthority()),
                    "Notice Period", ns(offer.getNoticePeriod()), fBodyBold, fBody);
            doc.add(empTbl);

            // Compensation Details
            Paragraph compHeading = new Paragraph("Compensation & Payment Terms", fSection);
            compHeading.setSpacingAfter(5);
            doc.add(compHeading);

            String cur = comp.currency() != null ? comp.currency() : "INR";
            PdfPTable compTbl = new PdfPTable(new float[]{1.5f, 2f, 1.5f, 2f});
            compTbl.setWidthPercentage(100);
            compTbl.setSpacingAfter(6);
            addKvRow(compTbl, "Compensation Model", comp.compensationType().replace('_', ' '),
                    "Payment Frequency", ns(comp.paymentFrequency()), fBodyBold, fBody);
            if (comp.monthlySalary() != null || comp.annualCtc() != null) {
                addKvRow(compTbl, "Monthly Salary", comp.monthlySalary() != null ? cur + " " + fmt(comp.monthlySalary()) : "N/A",
                        "Annual CTC", comp.annualCtc() != null ? cur + " " + fmt(comp.annualCtc()) : "N/A", fBodyBold, fBody);
            }
            if (comp.monthlyStipend() != null || comp.hourlyRate() != null) {
                addKvRow(compTbl, "Monthly Stipend", comp.monthlyStipend() != null ? cur + " " + fmt(comp.monthlyStipend()) : "N/A",
                        "Hourly Rate", comp.hourlyRate() != null ? cur + " " + fmt(comp.hourlyRate()) : "N/A", fBodyBold, fBody);
            }
            if (comp.commissionPercentage() != null) {
                addKvRow(compTbl, "Commission Rate", comp.commissionPercentage() + "% of Eligible Verified Team Sales",
                        "Fixed Salary", "Not Applicable (unless agreed)", fBodyBold, fBody);
            }
            if (comp.conversionCalculationMethod() != null) {
                String methodLabel = "PROGRESSIVE_SLAB".equals(comp.conversionCalculationMethod())
                        ? "Progressive Slab-Wise" : "Final Slab Rate Applied to All Eligible Conversions";
                addKvRow(compTbl, "Calculation Method", methodLabel, "Fixed Salary",
                        comp.monthlySalary() != null ? cur + " " + fmt(comp.monthlySalary()) : "Not Applicable", fBodyBold, fBody);
            }
            doc.add(compTbl);

            if (comp.slabs() != null && !comp.slabs().isEmpty()) {
                PdfPTable slabTbl = new PdfPTable(new float[]{3f, 2f});
                slabTbl.setWidthPercentage(100);
                slabTbl.setSpacingAfter(8);
                PdfPCell h1 = new PdfPCell(new Phrase("Monthly Successful Verified Conversions", fTableHead));
                h1.setBackgroundColor(NAVY);
                h1.setPadding(5);
                PdfPCell h2 = new PdfPCell(new Phrase("Pay Per Conversion", fTableHead));
                h2.setBackgroundColor(NAVY);
                h2.setHorizontalAlignment(Element.ALIGN_RIGHT);
                h2.setPadding(5);
                slabTbl.addCell(h1);
                slabTbl.addCell(h2);
                for (OfferDocumentModels.SlabSnapshot sl : comp.slabs()) {
                    String range = sl.maxUnits() != null ? sl.minUnits() + " – " + sl.maxUnits() : sl.minUnits() + " and above";
                    PdfPCell c1 = new PdfPCell(new Phrase(range, fBody));
                    c1.setPadding(5);
                    c1.setBorderColor(BORDER);
                    PdfPCell c2 = new PdfPCell(new Phrase(cur + " " + fmt(sl.ratePerUnit()), fBodyBold));
                    c2.setPadding(5);
                    c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    c2.setBorderColor(BORDER);
                    slabTbl.addCell(c1);
                    slabTbl.addCell(c2);
                }
                doc.add(slabTbl);
            }

            // Dynamic Sections
            for (OfferDocumentModels.SectionItem sec : sections) {
                if (!sec.enabled()) continue;
                if (sec.pageBreakBefore()) {
                    doc.newPage();
                }
                Paragraph secTitle = new Paragraph(sec.sectionTitle(), fSection);
                secTitle.setSpacingBefore(6);
                secTitle.setSpacingAfter(3);
                doc.add(secTitle);

                if ("RESPONSIBILITIES".equalsIgnoreCase(sec.sectionKey()) || sec.content().contains("{{responsibilitiesList}}")) {
                    com.lowagie.text.List list = new com.lowagie.text.List(com.lowagie.text.List.UNORDERED);
                    list.setIndentationLeft(14);
                    for (OfferDocumentModels.ResponsibilityItem item : responsibilities) {
                        ListItem li = new ListItem();
                        li.add(new Chunk(item.title() + ": ", fBodyBold));
                        li.add(new Chunk(item.description(), fBody));
                        list.add(li);
                    }
                    doc.add(list);
                } else {
                    Paragraph p = new Paragraph(renderer.applyVars(sec.content(), vars), fBody);
                    p.setSpacingAfter(4);
                    doc.add(p);
                }
            }

            // Signature & Acceptance
            PdfPTable sigTable = new PdfPTable(2);
            sigTable.setWidthPercentage(100);
            sigTable.setSpacingBefore(18);
            sigTable.setKeepTogether(true);

            PdfPCell companySig = new PdfPCell();
            companySig.setBorder(Rectangle.TOP);
            companySig.setBorderColorTop(BORDER);
            companySig.setPaddingTop(10);
            companySig.addElement(new Paragraph("For " + settings.getCompanyName(), fBodyBold));
            byte[] sigBytes = fileStorageService.readBytes(settings.getSignatureImagePath());
            if (sigBytes != null && (styling == null || !Boolean.FALSE.equals(styling.showSignature()))) {
                Image sigImg = Image.getInstance(sigBytes);
                sigImg.scaleToFit(100, 38);
                companySig.addElement(sigImg);
            } else {
                companySig.addElement(new Paragraph("\n\n", fBody));
            }
            byte[] sealBytes = fileStorageService.readBytes(settings.getCompanySealPath());
            if (sealBytes != null && (styling == null || !Boolean.FALSE.equals(styling.showSeal()))) {
                Image sealImg = Image.getInstance(sealBytes);
                sealImg.scaleToFit(46, 46);
                companySig.addElement(sealImg);
            }
            companySig.addElement(new Paragraph(ns(settings.getAuthorizedSignatoryName()), fBodyBold));
            companySig.addElement(new Paragraph(ns(settings.getAuthorizedSignatoryDesignation()), fSmall));

            PdfPCell candSig = new PdfPCell();
            candSig.setBorder(Rectangle.TOP);
            candSig.setBorderColorTop(BORDER);
            candSig.setPaddingTop(10);
            candSig.addElement(new Paragraph("Candidate Acceptance & Declaration", fBodyBold));
            candSig.addElement(new Paragraph("I accept the terms and conditions of this offer from " + settings.getCompanyName() + ".", fSmall));
            candSig.addElement(new Paragraph("\n\n___________________________", fBody));
            candSig.addElement(new Paragraph(offer.getCandidate().getFullName(), fBodyBold));
            candSig.addElement(new Paragraph("Date: ____________________", fSmall));

            sigTable.addCell(companySig);
            sigTable.addCell(candSig);
            doc.add(sigTable);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Offer Letter PDF", e);
        }
    }

    private PdfPCell metaCell(String text, Font f, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, f));
        c.setBackgroundColor(BG_LIGHT);
        c.setBorderColor(BORDER);
        c.setPadding(6);
        c.setHorizontalAlignment(align);
        return c;
    }

    private void addKvRow(PdfPTable tbl, String k1, String v1, String k2, String v2, Font fk, Font fv) {
        PdfPCell c1 = new PdfPCell(new Phrase(k1, fk));
        c1.setBackgroundColor(BG_LIGHT);
        c1.setBorderColor(BORDER);
        c1.setPadding(5);
        PdfPCell c2 = new PdfPCell(new Phrase(v1, fv));
        c2.setBorderColor(BORDER);
        c2.setPadding(5);
        PdfPCell c3 = new PdfPCell(new Phrase(k2, fk));
        c3.setBackgroundColor(BG_LIGHT);
        c3.setBorderColor(BORDER);
        c3.setPadding(5);
        PdfPCell c4 = new PdfPCell(new Phrase(v2, fv));
        c4.setBorderColor(BORDER);
        c4.setPadding(5);
        tbl.addCell(c1);
        tbl.addCell(c2);
        tbl.addCell(c3);
        tbl.addCell(c4);
    }

    private String fmt(BigDecimal v) { return v == null ? "0.00" : String.format("%,.2f", v); }
    private String ns(String s) { return s == null ? "" : s; }

    private static class HeaderFooterPageEvent extends PdfPageEventHelper {
        private final String companyName;
        private final String offerNumber;
        private final String footerText;
        private PdfTemplate totalPages;
        private BaseFont baseFont;

        HeaderFooterPageEvent(String companyName, String offerNumber, String footerText) {
            this.companyName = companyName;
            this.offerNumber = offerNumber;
            this.footerText = footerText != null ? footerText : "";
        }

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            totalPages = writer.getDirectContent().createTemplate(30, 14);
            try {
                baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            float left = document.left();
            float right = document.right();
            float bottom = document.bottom() - 18;

            if (writer.getPageNumber() > 1) {
                cb.beginText();
                cb.setFontAndSize(baseFont, 8);
                cb.setColorFill(SLATE_MUTED);
                cb.showTextAligned(Element.ALIGN_LEFT, companyName + " | Offer: " + offerNumber, left, document.top() + 14, 0);
                cb.endText();
            }

            cb.setColorStroke(BORDER);
            cb.moveTo(left, bottom + 10);
            cb.lineTo(right, bottom + 10);
            cb.stroke();

            cb.beginText();
            cb.setFontAndSize(baseFont, 8);
            cb.setColorFill(SLATE_MUTED);
            String shortFooter = footerText.length() > 95 ? footerText.substring(0, 95) : footerText;
            cb.showTextAligned(Element.ALIGN_LEFT, shortFooter, left, bottom - 2, 0);
            String pageStr = "Page " + writer.getPageNumber() + " of ";
            float width = baseFont.getWidthPoint(pageStr, 8);
            cb.showTextAligned(Element.ALIGN_RIGHT, pageStr, right - 18, bottom - 2, 0);
            cb.endText();
            cb.addTemplate(totalPages, right - 16, bottom - 2);
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            totalPages.beginText();
            totalPages.setFontAndSize(baseFont, 8);
            totalPages.setColorFill(SLATE_MUTED);
            totalPages.showText(String.valueOf(writer.getPageNumber() - 1));
            totalPages.endText();
        }
    }
}
