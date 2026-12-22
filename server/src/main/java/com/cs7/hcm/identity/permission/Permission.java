package com.cs7.hcm.identity.permission;

import com.cs7.hcm.shared.UtcTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(schema = "identity", name = "permission")
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String name;
    private LocalDateTime createdAt;
    private Integer createdBy;

    protected Permission() {}

    public Permission(String name, int createdBy) {
        this.name = name;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
    }

    void rename(String name) {
        this.name = name;
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @JsonProperty("created_at")
    @JsonFormat(pattern = UtcTime.JSON_PATTERN)
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @JsonProperty("created_by")
    public Integer getCreatedBy() {
        return createdBy;
    }
}
