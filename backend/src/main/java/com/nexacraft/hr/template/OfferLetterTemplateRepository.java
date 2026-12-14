package com.nexacraft.hr.template;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OfferLetterTemplateRepository extends JpaRepository<OfferLetterTemplate, Long> {
    List<OfferLetterTemplate> findByArchivedFalseOrderByDepartmentIdAscIdAsc();
    List<OfferLetterTemplate> findByDepartmentIdAndArchivedFalseOrderByIdAsc(Long departmentId);
    Optional<OfferLetterTemplate> findByCode(String code);
}
