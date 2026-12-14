package com.nexacraft.hr.offer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OfferLetterRepository extends JpaRepository<OfferLetter, Long> {
    @Query("""
        SELECT o FROM OfferLetter o
        WHERE (:departmentId IS NULL OR o.department.id = :departmentId)
          AND (:status IS NULL OR o.status = :status)
          AND (:candidateId IS NULL OR o.candidate.id = :candidateId)
          AND (:search IS NULL OR LOWER(o.offerNumber) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(o.candidate.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(o.candidate.email) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY o.createdAt DESC
    """)
    Page<OfferLetter> search(
            @Param("departmentId") Long departmentId,
            @Param("status") String status,
            @Param("candidateId") Long candidateId,
            @Param("search") String search,
            Pageable pageable
    );

    long countByStatus(String status);
    long countByAcceptanceStatus(String acceptanceStatus);
    long countByDepartmentIdAndStatus(Long departmentId, String status);
    List<OfferLetter> findByCandidateIdOrderByCreatedAtDesc(Long candidateId);
    List<OfferLetter> findTop8ByOrderByCreatedAtDesc();
    List<OfferLetter> findTop8ByStatusOrderByCreatedAtDesc(String status);
    List<OfferLetter> findTop8ByAcceptanceStatusOrderByAcceptedAtDesc(String acceptanceStatus);
}
