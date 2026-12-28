package com.cs7.hcm.employment.employment;

import com.cs7.hcm.shared.UtcTime;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** A position held during an employment, the department it is in and how much of a full-time job it takes. */
@Entity
@Table(schema = "employment", name = "employment_position")
class EmploymentPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Employment employment;
    @ManyToOne(fetch = FetchType.LAZY)
    private Position position;
    @ManyToOne(fetch = FetchType.LAZY)
    private Department department;
    private Integer fte;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected EmploymentPosition() {}

    EmploymentPosition(Employment employment, Assignment assignment, int createdBy) {
        this.employment = employment;
        this.position = assignment.position();
        this.department = assignment.department();
        this.fte = assignment.fte();
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
        this.updatedBy = createdBy;
        this.updatedAt = createdAt;
    }

    /** The position itself stays the same. */
    void change(Assignment assignment, int updatedBy) {
        if (assignment.isSameJob(this) && fte == assignment.fte()) return;
        this.department = assignment.department();
        this.fte = assignment.fte();
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    Position getPosition() {
        return position;
    }

    /** Null when it is not known. */
    Department getDepartment() {
        return department;
    }

    /** Percent of a full-time job. */
    int getFte() {
        return fte;
    }

    Integer getCreatedBy() {
        return createdBy;
    }

    Integer getUpdatedBy() {
        return updatedBy;
    }
}
