package com.nexacraft.hr.offer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ApprovalHistoryRepository extends JpaRepository<ApprovalHistory, Long> {
    List<ApprovalHistory> findByOfferLetterIdOrderByCreatedAtDesc(Long offerLetterId);
}
