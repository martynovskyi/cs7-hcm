package com.cs7.hcm.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class DatabaseUrlTest {

    @Test
    void splitsAndDecodesTheUrl() {
        DatabaseUrl url = DatabaseUrl.parse("postgresql://us%40er:p%25w+1:x@db.local:5432/docs?sslmode=require");

        assertThat(url.jdbcUrl()).isEqualTo("jdbc:postgresql://db.local:5432/docs?sslmode=require");
        assertThat(url.username()).isEqualTo("us@er");
        assertThat(url.password()).isEqualTo("p%w+1:x");
        assertThat(url.toString()).doesNotContain("p%w");
    }

    @Test
    void rejectsOtherFormatsWithoutEchoingThem() {
        assertThatThrownBy(() -> DatabaseUrl.parse("mysql://u:secret@h/db"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageNotContaining("secret");
    }
}
