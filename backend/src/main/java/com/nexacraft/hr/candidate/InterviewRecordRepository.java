package com.nexacraft.hr.candidate;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InterviewRecordRepository extends JpaRepository<InterviewRecord, Long> {
    List<InterviewRecord> findByCandidateIdOrderByCreatedAtDesc(Long candidateId);
}
