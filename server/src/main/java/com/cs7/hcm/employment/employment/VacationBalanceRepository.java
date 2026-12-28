package com.cs7.hcm.employment.employment;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface VacationBalanceRepository extends JpaRepository<VacationBalance, Integer> {

    List<VacationBalance> findAllByEmploymentIdOrderByStartDateDesc(int employmentId);
}
