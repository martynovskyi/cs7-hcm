package com.cs7.hcm.employment.employment;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface EmploymentRepository extends JpaRepository<Employment, Integer> {

    /**
     * Matches the full name, starting with either the surname or the name, or any of the positions or departments.
     *
     * @param status a value of EmploymentStatus, whose rules are repeated here, or {@code all}
     */
    @Query("""
            select e from Employment e
            join fetch e.person p
            where (concat(p.surname, ' ', p.name, ' ', coalesce(p.patronymic, '')) ilike :pattern
                or concat(p.name, ' ', p.surname) ilike :pattern
                or exists (select 1 from EmploymentPosition s left join s.department d
                    where s.employment = e and (s.position.name ilike :pattern or d.name ilike :pattern
                        or d.shortName ilike :pattern)))
              and (:status = 'all'
                or :status = 'upcoming' and e.startDate > :today
                or :status = 'current' and (e.startDate is null or e.startDate <= :today)
                    and (e.endDate is null or e.endDate >= :today)
                or :status = 'ended' and e.endDate < :today)
            """)
    Page<Employment> search(String pattern, String status, LocalDate today, Pageable pageable);

    /** Latest first; those with an unknown start date come last. */
    @Query("""
            select e from Employment e
            join fetch e.person p
            where p.id = :personId
            order by e.startDate desc nulls last, e.id desc
            """)
    List<Employment> listByPerson(int personId);
}
