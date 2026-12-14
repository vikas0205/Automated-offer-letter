package com.nexacraft.hr.employee;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {
    boolean existsByOfferLetterId(Long offerLetterId);

    long countByEmploymentStatus(String employmentStatus);
    long countByDepartmentId(Long departmentId);
    long countByDepartmentIdAndEmploymentStatus(Long departmentId, String employmentStatus);
    List<Employee> findTop10ByOrderByJoiningDateAsc();
}
