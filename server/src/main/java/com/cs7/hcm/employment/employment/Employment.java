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
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Function;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Formula;

/**
 * Says that a person has the role of an employee, see docs/glossary.md. It has no dates of its own: when the
 * person works is worked out from the positions.
 */
@Entity
@Table(schema = "employment", name = "employment")
public class Employment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Person person;
    // In the order they were added: the first one of those held now is taken as the main one.
    @OneToMany(mappedBy = "employment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @BatchSize(size = 100)
    private List<EmploymentPosition> positions = new ArrayList<>();
    // The formulas are only for sorting in queries: they are not updated when the positions change.
    // The first position by EmploymentStatus: held now, then upcoming, then ended.
    @Formula("""
            (select (array_agg(s.name order by
                case when p.start_date > current_date then 1 when p.end_date < current_date then 2 else 0 end, p.id))[1]
             from employment.employment_position p join employment.position s on s.id = p.position_id
             where p.employment_id = id)""")
    private String mainPosition;
    @Formula("""
            (select case when count(*) = count(p.start_date) then min(p.start_date) end
             from employment.employment_position p where p.employment_id = id)""")
    private LocalDate firstDay;
    @Formula("""
            (select case when count(*) = count(p.end_date) then max(p.end_date) end
             from employment.employment_position p where p.employment_id = id)""")
    private LocalDate lastDay;
    private LocalDateTime createdAt;
    private Integer createdBy;
    private LocalDateTime updatedAt;
    private Integer updatedBy;

    protected Employment() {}

    Employment(Person person, int createdBy) {
        this.person = person;
        this.createdBy = createdBy;
        this.createdAt = UtcTime.now();
        this.updatedBy = createdBy;
        this.updatedAt = createdAt;
    }

    /**
     * Sets the positions, in the given order for new ones. Those that stay are changed in place, also when
     * only their department or dates change, so that they keep their author and order.
     */
    void setPositions(List<Assignment> wanted, int changedBy) {
        List<EmploymentPosition> unused = new ArrayList<>(positions);
        List<Assignment> unmatched = new ArrayList<>(wanted);
        // The closest match first: the same job may be held several times, one after another.
        reuse(unmatched, unused, (a, p) -> a.isSameJob(p) && a.period().equals(p.getPeriod()), changedBy);
        reuse(unmatched, unused, (a, p) -> a.isSameJob(p) && a.period().isSameStart(p.getPeriod()), changedBy);
        reuse(unmatched, unused, Assignment::isSameJob, changedBy);
        reuse(unmatched, unused, Assignment::isSamePosition, changedBy);
        for (Assignment a : unmatched) positions.add(new EmploymentPosition(this, a, changedBy));
        positions.removeAll(unused);
        this.updatedBy = changedBy;
        this.updatedAt = UtcTime.now();
    }

    // Takes what it matches out of both lists.
    private static void reuse(
            List<Assignment> unmatched,
            List<EmploymentPosition> unused,
            BiPredicate<Assignment, EmploymentPosition> matches,
            int changedBy) {
        unmatched.removeIf(a -> {
            EmploymentPosition found = unused.stream().filter(p -> matches.test(a, p)).findFirst().orElse(null);
            if (found == null) return false;
            unused.remove(found);
            found.change(a, changedBy);
            return true;
        });
    }

    /** From the first day in any position to the last one. A side is unknown if it is for any of the positions. */
    public Period getPeriod() {
        return new Period(
                limit(Period::start, Comparator.naturalOrder()), limit(Period::end, Comparator.reverseOrder()));
    }

    private LocalDate limit(Function<Period, LocalDate> side, Comparator<LocalDate> order) {
        List<LocalDate> dates = new ArrayList<>();
        for (EmploymentPosition p : positions) {
            LocalDate date = side.apply(p.getPeriod());
            if (date == null) return null;
            dates.add(date);
        }
        return dates.stream().min(order).orElse(null);
    }

    /** Between two positions a person does not work, so this is not the status of the whole period. */
    EmploymentStatus getStatus(LocalDate today) {
        return positions.stream().map(p -> p.getStatus(today)).min(Comparator.naturalOrder())
                .orElse(EmploymentStatus.ENDED);
    }

    public Integer getId() {
        return id;
    }

    public Person getPerson() {
        return person;
    }

    public List<EmploymentPosition> getPositions() {
        return positions;
    }

    Integer getCreatedBy() {
        return createdBy;
    }

    Integer getUpdatedBy() {
        return updatedBy;
    }
}
