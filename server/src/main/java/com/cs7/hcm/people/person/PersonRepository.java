package com.cs7.hcm.people.person;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface PersonRepository extends JpaRepository<Person, Integer> {

    /** Matches the full name, starting with either the surname or the name. */
    @Query("""
            select p from Person p
            where concat(p.surname, ' ', p.name, ' ', coalesce(p.patronymic, '')) ilike :pattern
               or concat(p.name, ' ', p.surname) ilike :pattern
            """)
    Page<Person> search(String pattern, Pageable pageable);
}
