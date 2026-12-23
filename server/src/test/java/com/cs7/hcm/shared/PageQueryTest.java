package com.cs7.hcm.shared;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PageQueryTest {

    @ParameterizedTest
    @CsvSource({
        ",,,1,20,", "3,50,ann,3,50,ann", "0,0,,1,20,", "-5,-5,,1,1,", "x,999,,1,100,", "1,20,' ann ',1,20,ann", "1,20,' ',1,20,"
    })
    void normalisesItsParameters(String page, String limit, String search, int wantedPage, int wantedLimit, String wantedSearch) {
        assertThat(PageQuery.of(page, limit, search)).isEqualTo(new PageQuery(wantedPage, wantedLimit, wantedSearch));
    }
}
