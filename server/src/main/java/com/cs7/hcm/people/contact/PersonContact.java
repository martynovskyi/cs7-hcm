package com.cs7.hcm.people.contact;

import com.cs7.hcm.people.person.Person;
import com.cs7.hcm.shared.UtcTime;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** One way to reach a person: their own contact or, as a backup, a contact of their relative. */
@Entity
@Table(schema = "people", name = "person_contact")
class PersonContact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Person person;
    private String relativeName;
    private String kinship;
    private ContactType type;
    private String value;
    private String note;
    private boolean isPrimary;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected PersonContact() {}

    PersonContact(Person person, int createdBy) {
        this.person = person;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
    }

    void change(
            String relativeName, String kinship, ContactType type, String value, String note, boolean isPrimary,
            int updatedBy) {
        this.relativeName = relativeName;
        this.kinship = kinship;
        this.type = type;
        this.value = value;
        this.note = note;
        this.isPrimary = isPrimary;
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    void unsetPrimary(int updatedBy) {
        this.isPrimary = false;
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    Integer getId() {
        return id;
    }

    Person getPerson() {
        return person;
    }

    boolean isOfRelative() {
        return relativeName != null;
    }

    String getRelativeName() {
        return relativeName;
    }

    String getKinship() {
        return kinship;
    }

    ContactType getType() {
        return type;
    }

    String getValue() {
        return value;
    }

    String getNote() {
        return note;
    }

    boolean isPrimary() {
        return isPrimary;
    }

    Integer getCreatedBy() {
        return createdBy;
    }

    Integer getUpdatedBy() {
        return updatedBy;
    }
}
