package com.nexacraft.hr.offer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ApprovalWorkflowRepository extends JpaRepository<ApprovalWorkflow, Long> {
    Optional<ApprovalWorkflow> findByOfferLetterId(Long offerLetterId);
}
