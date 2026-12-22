package com.cs7.hcm.identity.account;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface AccountRepository extends JpaRepository<Account, Integer> {

    Optional<Account> findByLogin(String login);

    boolean existsByLogin(String login);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, int id);

    @Query("select a from Account a where a.login ilike :pattern or a.name ilike :pattern or a.surname ilike :pattern")
    Page<Account> search(String pattern, Pageable pageable);
}
