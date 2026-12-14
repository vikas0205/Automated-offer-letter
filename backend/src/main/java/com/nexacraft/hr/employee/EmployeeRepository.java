package com.nexacraft.hr.employee;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByOfferLetterId(Long offerLetterId);

    @Query("""
        SELECT e FROM Employee e
        WHERE (:departmentId IS NULL OR e.department.id = :departmentId)
          AND (:status IS NULL OR e.employmentStatus = :status)
          AND (:search IS NULL OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(e.email) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY e.createdAt DESC
    """)
    Page<Employee> search(
            @Param("departmentId") Long departmentId,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable
    );

    long countByEmploymentStatus(String employmentStatus);
    long countByDepartmentId(Long departmentId);
    long countByDepartmentIdAndEmploymentStatus(Long departmentId, String employmentStatus);
    List<Employee> findTop10ByOrderByJoiningDateAsc();
}
