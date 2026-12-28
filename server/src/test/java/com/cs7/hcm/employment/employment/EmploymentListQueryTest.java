package com.cs7.hcm.employment.employment;

import static org.assertj.core.api.Assertions.assertThat;

import com.cs7.hcm.shared.PageQuery;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

class EmploymentListQueryTest {

    private static final PageQuery PAGE = new PageQuery(1, 20, null);

    private static Sort sort(String field, String order) {
        return EmploymentListQuery.of(PAGE, null, field, order).sort();
    }

    @Test
    void unknownValuesFallBackToEveryoneByName() {
        var expected = new EmploymentListQuery(PAGE, "all", Sort.by("person.surname", "person.name", "id"));
        assertThat(EmploymentListQuery.of(PAGE, null, null, null)).isEqualTo(expected);
        assertThat(EmploymentListQuery.of(PAGE, "x", "password", "x")).isEqualTo(expected);
        assertThat(EmploymentListQuery.of(PAGE, "ended", null, null).status()).isEqualTo("ended");
    }

    @Test
    void sortsByEachColumnThenByName() {
        assertThat(sort("position", "desc").toString())
                .isEqualTo("mainPosition: DESC,person.surname: ASC,person.name: ASC,id: ASC");
        assertThat(sort("start_date", "asc").iterator().next()).isEqualTo(Sort.Order.asc("startDate").nullsLast());
        assertThat(sort("end_date", "desc").iterator().next()).isEqualTo(Sort.Order.desc("endDate").nullsLast());
    }
}
