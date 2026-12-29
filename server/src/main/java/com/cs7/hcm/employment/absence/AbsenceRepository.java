package com.cs7.hcm.employment.absence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface AbsenceRepository extends JpaRepository<Absence, Integer> {

    List<Absence> findAllByEmploymentIdOrderByStartDateDesc(int employmentId);
}
