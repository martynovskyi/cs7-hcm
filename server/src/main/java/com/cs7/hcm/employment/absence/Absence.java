package com.cs7.hcm.employment.absence;

import com.cs7.hcm.employment.employment.Employment;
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

/** Days off taken during an employment. The number of days may be smaller than the period: holidays do not count. */
@Entity
@Table(schema = "employment", name = "absence")
class Absence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Employment employment;
    private AbsenceType type;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer days;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected Absence() {}

    Absence(Employment employment, int createdBy) {
        this.employment = employment;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
    }

    void change(AbsenceType type, LocalDate startDate, LocalDate endDate, int days, int updatedBy) {
        this.type = type;
        this.startDate = startDate;
        this.endDate = endDate;
        this.days = days;
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    /** Whether it shares at least one day with the given period. */
    boolean overlaps(LocalDate start, LocalDate end) {
        return !startDate.isAfter(end) && !endDate.isBefore(start);
    }

    Integer getId() {
        return id;
    }

    Employment getEmployment() {
        return employment;
    }

    AbsenceType getType() {
        return type;
    }

    LocalDate getStartDate() {
        return startDate;
    }

    LocalDate getEndDate() {
        return endDate;
    }

    Integer getDays() {
        return days;
    }

    Integer getCreatedBy() {
        return createdBy;
    }

    Integer getUpdatedBy() {
        return updatedBy;
    }
}
