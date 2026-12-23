package com.cs7.hcm.identity.account;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface AccountRepository extends JpaRepository<Account, Integer> {

    Optional<Account> findByLogin(String login);

    List<Account> findByPasswordHash(String passwordHash);

    /** Returns 0 when another server instance has already replaced the hash. */
    @Modifying
    @Query("""
            update Account a set a.passwordHash = :newHash, a.mustChangePassword = true, a.updatedAt = :now
            where a.id = :id and a.passwordHash = :oldHash
            """)
    int replacePasswordHash(int id, String oldHash, String newHash, LocalDateTime now);

    boolean existsByLogin(String login);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, int id);

    @Query("select a from Account a where a.login ilike :pattern or a.name ilike :pattern or a.surname ilike :pattern")
    Page<Account> search(String pattern, Pageable pageable);
}
