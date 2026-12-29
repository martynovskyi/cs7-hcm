package com.cs7.hcm.employment.position;

import com.cs7.hcm.shared.ActiveStatus;
import com.cs7.hcm.shared.UtcTime;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.BatchSize;

/** What people are hired as, managed on its own page. Employments refer to it, so a rename shows in past ones too. */
@Entity
@Table(schema = "employment", name = "position")
@BatchSize(size = 100)
public class Position {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String name;
    private ActiveStatus status;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected Position() {}

    public Position(String name, int createdBy) {
        this.name = name;
        this.status = ActiveStatus.ACTIVE;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
        this.updatedBy = createdBy;
        this.updatedAt = createdAt;
    }

    void rename(String name, int updatedBy) {
        this.name = name;
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    void changeStatus(ActiveStatus status, int updatedBy) {
        this.status = status;
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ActiveStatus getStatus() {
        return status;
    }

    Integer getUpdatedBy() {
        return updatedBy;
    }
}
