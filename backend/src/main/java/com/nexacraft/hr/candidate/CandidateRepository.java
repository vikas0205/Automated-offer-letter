package com.nexacraft.hr.candidate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    Optional<Candidate> findByEmailIgnoreCase(String email);
    Optional<Candidate> findByPhone(String phone);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByPhoneAndIdNot(String phone, Long id);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);

    @Query("""
        SELECT c FROM Candidate c
        WHERE c.archived = :archived
          AND (:departmentId IS NULL OR c.department.id = :departmentId)
          AND (:designationId IS NULL OR c.designation.id = :designationId)
          AND (:status IS NULL OR c.status = :status)
          AND (:fromDate IS NULL OR c.registrationDate >= :fromDate)
          AND (:toDate IS NULL OR c.registrationDate <= :toDate)
          AND (:search IS NULL OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.phone) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(c.candidateCode) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY c.createdAt DESC
    """)
    Page<Candidate> search(
            @Param("archived") boolean archived,
            @Param("departmentId") Long departmentId,
            @Param("designationId") Long designationId,
            @Param("status") String status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("search") String search,
            Pageable pageable
    );

    long countByArchivedFalse();
    long countByDepartmentIdAndArchivedFalse(Long departmentId);
    long countByStatusAndArchivedFalse(String status);
    List<Candidate> findTop8ByArchivedFalseOrderByCreatedAtDesc();
    List<Candidate> findByArchivedFalseOrderByCreatedAtDesc();
}
