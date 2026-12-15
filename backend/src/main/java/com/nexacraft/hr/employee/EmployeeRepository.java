package com.nexacraft.hr.employee;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {
    boolean existsByOfferLetterId(Long offerLetterId);
    boolean existsByEmployeeCode(String employeeCode);
    Optional<Employee> findByOfferLetterId(Long offerLetterId);
    Optional<Employee> findFirstByCandidateIdOrderByCreatedAtDesc(Long candidateId);

    long countByEmploymentStatus(String employmentStatus);
    long countByDepartmentId(Long departmentId);
    long countByDepartmentIdAndEmploymentStatus(Long departmentId, String employmentStatus);
    List<Employee> findTop10ByOrderByJoiningDateAsc();
}
