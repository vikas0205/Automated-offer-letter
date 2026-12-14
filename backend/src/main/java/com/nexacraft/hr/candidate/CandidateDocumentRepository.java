package com.nexacraft.hr.candidate;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CandidateDocumentRepository extends JpaRepository<CandidateDocument, Long> {
    List<CandidateDocument> findByCandidateIdOrderByCreatedAtDesc(Long candidateId);
}
