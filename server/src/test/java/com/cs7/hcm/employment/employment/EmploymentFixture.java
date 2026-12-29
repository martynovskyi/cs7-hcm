package com.cs7.hcm.employment.employment;

import com.cs7.hcm.employment.department.Department;
import com.cs7.hcm.employment.position.Position;
import com.cs7.hcm.people.person.Person;
import java.time.LocalDate;

/** Builds employments for the tests of other packages, which cannot change one directly. */
public final class EmploymentFixture {

    private EmploymentFixture() {}

    public static Employment employment(Person person) {
        return new Employment(person, 1);
    }

    /** The department and a side of the period are null when not known. */
    public static void addPosition(
            Employment employment, Position position, Department department, LocalDate start, LocalDate end) {
        employment.getPositions()
                .add(new EmploymentPosition(
                        employment, new Assignment(position, department, 100, new Period(start, end)), 1));
    }
}
