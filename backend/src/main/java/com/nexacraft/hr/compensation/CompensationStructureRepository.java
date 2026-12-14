package com.nexacraft.hr.compensation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CompensationStructureRepository extends JpaRepository<CompensationStructure, Long> {
    List<CompensationStructure> findByDepartmentIdAndActiveTrueOrderByIdAsc(Long departmentId);
    List<CompensationStructure> findAllByOrderByDepartmentIdAscIdAsc();
    Optional<CompensationStructure> findByCode(String code);
}
