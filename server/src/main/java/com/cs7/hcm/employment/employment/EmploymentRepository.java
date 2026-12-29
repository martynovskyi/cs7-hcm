package com.cs7.hcm.employment.employment;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface EmploymentRepository extends JpaRepository<Employment, Integer> {

    /**
     * Matches the full name, starting with either the surname or the name, or any of the positions or departments;
     * among current employments, only those held now.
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
                        or d.shortName ilike :pattern)
                      and (:status <> 'current' or (s.startDate is null or s.startDate <= :today)
                        and (s.endDate is null or s.endDate >= :today))))
              and (:status = 'all'
                or :status = 'current' and exists (select 1 from EmploymentPosition s where s.employment = e
                    and (s.startDate is null or s.startDate <= :today) and (s.endDate is null or s.endDate >= :today))
                or :status = 'upcoming' and exists (select 1 from EmploymentPosition s where s.employment = e
                    and s.startDate > :today)
                  and not exists (select 1 from EmploymentPosition s where s.employment = e
                    and (s.startDate is null or s.startDate <= :today) and (s.endDate is null or s.endDate >= :today))
                or :status = 'ended' and not exists (select 1 from EmploymentPosition s where s.employment = e
                    and (s.endDate is null or s.endDate >= :today)))
            """)
    Page<Employment> search(String pattern, String status, LocalDate today, Pageable pageable);

    /** Latest first; those with an unknown start date come last. */
    @Query("""
            select e from Employment e
            join fetch e.person p
            where p.id = :personId
            order by e.firstDay desc nulls last, e.id desc
            """)
    List<Employment> listByPerson(int personId);
}
