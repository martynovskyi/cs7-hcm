package com.cs7.hcm.employment.absence;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VacationBalanceRepository extends JpaRepository<VacationBalance, Integer> {

    List<VacationBalance> findAllByEmploymentIdOrderByStartDateDesc(int employmentId);

    /**
     * Balances with days left, of employments that are current on the given day (the rules of EmploymentStatus
     * are repeated here), by the name of the person.
     */
    @Query("""
            select b from VacationBalance b
            join fetch b.employment e
            join fetch e.person p
            where b.days > 0
              and exists (select 1 from EmploymentPosition s where s.employment = e
                and (s.startDate is null or s.startDate <= :today)
                and (s.endDate is null or s.endDate >= :today))
            order by p.surname, p.name, p.patronymic, e.id, b.id
            """)
    List<VacationBalance> listUnusedOfCurrent(LocalDate today);
}
