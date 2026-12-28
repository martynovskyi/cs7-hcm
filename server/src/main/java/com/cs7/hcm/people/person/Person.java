package com.cs7.hcm.people.person;

import com.cs7.hcm.shared.UtcTime;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * General data about a human. What connects them to the organization (employment, enrollment) are
 * separate relations, see docs/glossary.md.
 */
@Entity
@Table(schema = "people", name = "person")
public class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String surname;
    private String name;
    private String patronymic;
    private LocalDate birthDate;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected Person() {}

    Person(String surname, String name, String patronymic, LocalDate birthDate, int createdBy) {
        this.surname = surname;
        this.name = name;
        this.patronymic = patronymic;
        this.birthDate = birthDate;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
        this.updatedBy = createdBy;
        this.updatedAt = createdAt;
    }

    void change(String surname, String name, String patronymic, LocalDate birthDate, int updatedBy) {
        this.surname = surname;
        this.name = name;
        this.patronymic = patronymic;
        this.birthDate = birthDate;
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    public Integer getId() {
        return id;
    }

    public String getSurname() {
        return surname;
    }

    public String getName() {
        return name;
    }

    public String getPatronymic() {
        return patronymic;
    }

    LocalDate getBirthDate() {
        return birthDate;
    }

    LocalDateTime getCreatedAt() {
        return createdAt;
    }

    Integer getCreatedBy() {
        return createdBy;
    }

    LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    Integer getUpdatedBy() {
        return updatedBy;
    }
}
