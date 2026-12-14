package com.nexacraft.hr.offer;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "approval_workflows")
public class ApprovalWorkflow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "offer_letter_id", nullable = false, unique = true)
    private Long offerLetterId;

    @Column(name = "current_stage", nullable = false, length = 80)
    private String currentStage;

    @Column(name = "assigned_approver_id")
    private Long assignedApproverId;

    @Column(name = "submitted_by")
    private Long submittedBy;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(nullable = false, length = 50)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void preUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getOfferLetterId() { return offerLetterId; }
    public void setOfferLetterId(Long offerLetterId) { this.offerLetterId = offerLetterId; }
    public String getCurrentStage() { return currentStage; }
    public void setCurrentStage(String currentStage) { this.currentStage = currentStage; }
    public Long getAssignedApproverId() { return assignedApproverId; }
    public void setAssignedApproverId(Long assignedApproverId) { this.assignedApproverId = assignedApproverId; }
    public Long getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(Long submittedBy) { this.submittedBy = submittedBy; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
