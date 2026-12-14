package com.nexacraft.hr.department;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DesignationRepository extends JpaRepository<Designation, Long> {
    List<Designation> findByDepartmentIdAndActiveTrueOrderByIdAsc(Long departmentId);
    List<Designation> findByDepartmentIdOrderByIdAsc(Long departmentId);
    Optional<Designation> findByCode(String code);
    boolean existsByDepartmentIdAndNameIgnoreCase(Long departmentId, String name);
}
