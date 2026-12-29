package com.cs7.hcm.people.contact;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ContactRepository extends JpaRepository<PersonContact, Integer> {

    /** Primary contacts first. */
    List<PersonContact> findAllByPersonIdOrderByIsPrimaryDescIdAsc(int personId);
}
