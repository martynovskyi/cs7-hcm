package com.cs7.hcm.employment.department;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface DepartmentRepository extends JpaRepository<Department, Integer> {

    List<Department> findAllByOrderByName();

    Optional<Department> findByNameIgnoreCase(String name);
}
