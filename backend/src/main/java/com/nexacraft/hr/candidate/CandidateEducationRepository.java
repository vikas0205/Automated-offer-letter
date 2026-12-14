package com.nexacraft.hr.candidate;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CandidateEducationRepository extends JpaRepository<CandidateEducation, Long> {
    List<CandidateEducation> findByCandidateIdOrderByGraduationYearDesc(Long candidateId);
    void deleteByCandidateId(Long candidateId);
}
