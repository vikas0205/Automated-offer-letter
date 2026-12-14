package com.nexacraft.hr.offer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface OfferLetterRepository extends JpaRepository<OfferLetter, Long>, JpaSpecificationExecutor<OfferLetter> {
    long countByStatus(String status);
    long countByAcceptanceStatus(String acceptanceStatus);
    long countByDepartmentIdAndStatus(Long departmentId, String status);
    List<OfferLetter> findByCandidateIdOrderByCreatedAtDesc(Long candidateId);
    List<OfferLetter> findTop8ByOrderByCreatedAtDesc();
    List<OfferLetter> findTop8ByStatusOrderByCreatedAtDesc(String status);
    List<OfferLetter> findTop8ByAcceptanceStatusOrderByAcceptedAtDesc(String acceptanceStatus);
}
