package com.nexacraft.hr.template;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface JobResponsibilityRepository extends JpaRepository<JobResponsibility, Long> {
    List<JobResponsibility> findByDepartmentIdAndActiveTrueOrderBySortOrderAscIdAsc(Long departmentId);
    List<JobResponsibility> findByDepartmentIdAndDesignationIdAndActiveTrueOrderBySortOrderAscIdAsc(Long departmentId, Long designationId);
    List<JobResponsibility> findByDepartmentIdAndDesignationIsNullAndActiveTrueOrderBySortOrderAscIdAsc(Long departmentId);
}
