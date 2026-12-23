package com.cs7.hcm.identity.account;

import com.cs7.hcm.shared.UtcTime;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.DynamicUpdate;

// @DynamicUpdate: write only changed columns, so a profile edit cannot undo a concurrent password
// or status change.
@Entity
@DynamicUpdate
@Table(schema = "identity", name = "account")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String login;
    private String passwordHash;
    private boolean mustChangePassword;
    private String name;
    private String surname;
    private String email;
    private AccountStatus status;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected Account() {}

    public Account(String login, String passwordHash, String email, String name, String surname, int createdBy) {
        this.login = login;
        this.passwordHash = passwordHash;
        this.email = email;
        this.name = name;
        this.surname = surname;
        this.status = AccountStatus.NEW;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
        this.updatedBy = createdBy;
        this.updatedAt = createdAt;
    }

    void changeStatus(AccountStatus status, int updatedBy) {
        this.status = status;
        touch(updatedBy);
    }

    void changePasswordHash(String passwordHash, int updatedBy) {
        this.passwordHash = passwordHash;
        this.mustChangePassword = false;
        touch(updatedBy);
    }

    void changeProfile(String email, String name, String surname, int updatedBy) {
        this.email = email;
        this.name = name;
        this.surname = surname;
        touch(updatedBy);
    }

    private void touch(int updatedBy) {
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    public Integer getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public String getName() {
        return name;
    }

    public String getSurname() {
        return surname;
    }

    public String getEmail() {
        return email;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Integer getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public Integer getUpdatedBy() {
        return updatedBy;
    }
}
