package com.cs7.hcm.employment.employment;

import com.cs7.hcm.people.person.Person;
import com.cs7.hcm.shared.UtcTime;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Formula;

/** One period of work. A person has one for each time they were hired, see docs/glossary.md. */
@Entity
@Table(schema = "employment", name = "employment")
class Employment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Person person;
    // In the order they were added: the first one is taken as the main one.
    @OneToMany(mappedBy = "employment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @BatchSize(size = 100)
    private List<EmploymentPosition> positions = new ArrayList<>();
    // Only for sorting the list.
    @Formula("""
            (select s.name from employment.employment_position p join employment.position s on s.id = p.position_id
             where p.id = (select min(q.id) from employment.employment_position q where q.employment_id = id))""")
    private String mainPosition;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected Employment() {}

    Employment(Person person, LocalDate startDate, LocalDate endDate, int createdBy) {
        this.person = person;
        this.startDate = startDate;
        this.endDate = endDate;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
        this.updatedBy = createdBy;
        this.updatedAt = createdAt;
    }

    void change(LocalDate startDate, LocalDate endDate, int updatedBy) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.updatedBy = updatedBy;
        this.updatedAt = UtcTime.now();
    }

    /**
     * Sets the positions with their FTE, in the given order for new ones. Those that stay are
     * changed in place, so that they keep their author.
     */
    void setPositions(Map<Position, Integer> wanted, int changedBy) {
        positions.removeIf(p -> !wanted.containsKey(p.getPosition()));
        wanted.forEach((position, fte) -> positions.stream()
                .filter(p -> p.getPosition().equals(position))
                .findFirst()
                .ifPresentOrElse(
                        p -> p.changeFte(fte, changedBy),
                        () -> positions.add(new EmploymentPosition(this, position, fte, changedBy))));
    }

    /** Whether it shares at least one day with the given period; a null date leaves that side open. */
    boolean overlaps(LocalDate start, LocalDate end) {
        return (startDate == null || end == null || !startDate.isAfter(end))
                && (endDate == null || start == null || !endDate.isBefore(start));
    }

    Integer getId() {
        return id;
    }

    Person getPerson() {
        return person;
    }

    List<EmploymentPosition> getPositions() {
        return positions;
    }

    LocalDate getStartDate() {
        return startDate;
    }

    LocalDate getEndDate() {
        return endDate;
    }

    Integer getCreatedBy() {
        return createdBy;
    }

    Integer getUpdatedBy() {
        return updatedBy;
    }
}
