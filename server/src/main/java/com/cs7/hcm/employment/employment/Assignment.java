package com.cs7.hcm.employment.employment;

import com.cs7.hcm.employment.department.Department;
import com.cs7.hcm.employment.position.Position;
import java.util.Objects;

/**
 * What a person is wanted to do during an employment. A job is a position in a department: the same position
 * in another department is another job.
 *
 * @param department null when it is not known
 * @param fte percent of a full-time job
 * @param period when the person holds the position
 */
record Assignment(Position position, Department department, int fte, Period period) {

    boolean isSameJob(EmploymentPosition other) {
        return isSamePosition(other) && isSameDepartment(other);
    }

    boolean isSameJob(Assignment other) {
        return position.getId().equals(other.position.getId())
                && Objects.equals(id(department), id(other.department));
    }

    boolean isSamePosition(EmploymentPosition other) {
        return position.getId().equals(other.getPosition().getId());
    }

    boolean isSameDepartment(EmploymentPosition other) {
        return Objects.equals(id(department), id(other.getDepartment()));
    }

    private static Integer id(Department department) {
        return department == null ? null : department.getId();
    }
}
