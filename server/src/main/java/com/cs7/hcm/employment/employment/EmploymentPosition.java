package com.cs7.hcm.employment.employment;

import com.cs7.hcm.employment.department.Department;
import com.cs7.hcm.employment.position.Position;
import com.cs7.hcm.shared.UtcTime;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A position held during an employment: when, in which department and how much of a full-time job it takes. */
@Entity
@Table(schema = "employment", name = "employment_position")
public class EmploymentPosition {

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
    private LocalDate startDate;
    private LocalDate endDate;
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
        this.startDate = assignment.period().start();
        this.endDate = assignment.period().end();
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
        this.updatedBy = createdBy;
        this.updatedAt = createdAt;
    }

    /** The position itself stays the same. */
    void change(Assignment assignment, int updatedBy) {
        if (assignment.isSameJob(this) && fte == assignment.fte() && assignment.period().equals(getPeriod())) return;
        this.department = assignment.department();
        this.fte = assignment.fte();
        this.startDate = assignment.period().start();
        this.endDate = assignment.period().end();
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    public Position getPosition() {
        return position;
    }

    /** Null when it is not known. */
    public Department getDepartment() {
        return department;
    }

    /** Percent of a full-time job. */
    int getFte() {
        return fte;
    }

    Period getPeriod() {
        return new Period(startDate, endDate);
    }

    public EmploymentStatus getStatus(LocalDate today) {
        return EmploymentStatus.of(getPeriod(), today);
    }

    Integer getCreatedBy() {
        return createdBy;
    }

    Integer getUpdatedBy() {
        return updatedBy;
    }
}
