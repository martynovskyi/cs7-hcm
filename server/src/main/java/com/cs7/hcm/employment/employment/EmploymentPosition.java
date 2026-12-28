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

/** A position held during an employment and how much of a full-time job it takes. */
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
    private Integer fte;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected EmploymentPosition() {}

    EmploymentPosition(Employment employment, Position position, int fte, int createdBy) {
        this.employment = employment;
        this.position = position;
        this.fte = fte;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
        this.updatedBy = createdBy;
        this.updatedAt = createdAt;
    }

    void changeFte(int fte, int updatedBy) {
        if (this.fte == fte) return;
        this.fte = fte;
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    Position getPosition() {
        return position;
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
