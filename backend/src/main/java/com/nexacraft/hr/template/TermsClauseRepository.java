package com.nexacraft.hr.template;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TermsClauseRepository extends JpaRepository<TermsClause, Long> {
    List<TermsClause> findByDepartmentIdOrderBySortOrderAscIdAsc(Long departmentId);
    List<TermsClause> findAllByOrderByDepartmentIdAscSortOrderAsc();
}
