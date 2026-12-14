package com.nexacraft.hr.candidate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface CandidateRepository extends JpaRepository<Candidate, Long>, JpaSpecificationExecutor<Candidate> {
    Optional<Candidate> findByEmailIgnoreCase(String email);
    Optional<Candidate> findByPhone(String phone);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByPhoneAndIdNot(String phone, Long id);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);

    long countByArchivedFalse();
    long countByDepartmentIdAndArchivedFalse(Long departmentId);
    long countByStatusAndArchivedFalse(String status);
    List<Candidate> findTop8ByArchivedFalseOrderByCreatedAtDesc();
    List<Candidate> findByArchivedFalseOrderByCreatedAtDesc();
}
