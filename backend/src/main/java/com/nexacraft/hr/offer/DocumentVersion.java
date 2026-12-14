package com.nexacraft.hr.offer;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "document_versions")
public class DocumentVersion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "offer_letter_id", nullable = false)
    private Long offerLetterId;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "status_at_version", nullable = false, length = 50)
    private String statusAtVersion;

    @Column(name = "snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String snapshotJson;

    @Column(name = "rendered_html", columnDefinition = "TEXT")
    private String renderedHtml;

    @Column(name = "pdf_path", length = 500)
    private String pdfPath;

    @Column(name = "docx_path", length = 500)
    private String docxPath;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "change_notes", length = 500)
    private String changeNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getOfferLetterId() { return offerLetterId; }
    public void setOfferLetterId(Long offerLetterId) { this.offerLetterId = offerLetterId; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
    public String getStatusAtVersion() { return statusAtVersion; }
    public void setStatusAtVersion(String statusAtVersion) { this.statusAtVersion = statusAtVersion; }
    public String getSnapshotJson() { return snapshotJson; }
    public void setSnapshotJson(String snapshotJson) { this.snapshotJson = snapshotJson; }
    public String getRenderedHtml() { return renderedHtml; }
    public void setRenderedHtml(String renderedHtml) { this.renderedHtml = renderedHtml; }
    public String getPdfPath() { return pdfPath; }
    public void setPdfPath(String pdfPath) { this.pdfPath = pdfPath; }
    public String getDocxPath() { return docxPath; }
    public void setDocxPath(String docxPath) { this.docxPath = docxPath; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public String getChangeNotes() { return changeNotes; }
    public void setChangeNotes(String changeNotes) { this.changeNotes = changeNotes; }
    public Instant getCreatedAt() { return createdAt; }
}
