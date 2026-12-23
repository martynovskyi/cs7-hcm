package com.cs7.hcm.people.person;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.PageQuery;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(PersonController.class)
class PersonControllerTest extends ApiTest {

    private static final String BASE = "/api/v1/people";
    private static final LocalDate BORN = LocalDate.of(1990, 5, 1);
    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 1, 1, 0, 0);
    private static final String BODY = """
            {"surname":" Петренко ","name":" Іван ","patronymic":" Олексійович ","birth_date":"1990-05-01"}""";
    private static final PersonRequests.Save INPUT =
            new PersonRequests.Save("Петренко", "Іван", "Олексійович", BORN);
    private static final PersonResponses.Detail DETAIL = new PersonResponses.Detail(
            5, "Петренко", "Іван", "Олексійович", BORN, CREATED, 7, CREATED, 8);
    private static final String DETAIL_JSON = """
            {"id":5,"surname":"Петренко","name":"Іван","patronymic":"Олексійович","birth_date":"1990-05-01",
             "created_at":"2026-01-01T00:00:00.000Z","created_by":7,
             "updated_at":"2026-01-01T00:00:00.000Z","updated_by":8}""";
    private static final Map<HttpMethod, String> NEEDED = Map.of(
            GET, Permissions.PERSON_READ, POST, Permissions.PERSON_CREATE,
            PATCH, Permissions.PERSON_UPDATE, DELETE, Permissions.PERSON_DELETE);

    @MockitoBean
    PersonService service;

    private String allowed(HttpMethod method) {
        return token(NEEDED.get(method));
    }

    @ParameterizedTest
    @CsvSource({"GET,''", "GET,/5", "POST,''", "PATCH,/5", "DELETE,/5"})
    void everyRouteNeedsASignedInUserWithItsPermission(String method, String path) {
        HttpMethod verb = HttpMethod.valueOf(method);
        String[] others = NEEDED.values().stream().filter(p -> !p.equals(NEEDED.get(verb))).toArray(String[]::new);

        assertThat(send(verb, BASE + path, null, "{}")).hasStatus(401);
        assertThat(send(verb, BASE + path, token(others), "{}")).hasStatus(403);
        // The routes do not filter by scope yet, so a narrow one must not open them.
        assertThat(send(verb, BASE + path, token(NEEDED.get(verb) + ":own"), "{}")).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void listReturnsThePage() {
        var row = new PersonResponses.Summary(5, "Петренко", "Іван", null, null);
        given(service.list(any(), any())).willReturn(new PersonResponses.PageOf(List.of(row), 1, 1, 20));

        assertThat(send(GET, BASE, allowed(GET), null)).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"data":[{"id":5,"surname":"Петренко","name":"Іван","patronymic":null,"birth_date":null}],
                 "total":1,"page":1,"limit":20}""");
        verify(service).list(new PageQuery(1, 20, null), PersonSort.of("full_name", "asc"));

        send(GET, BASE + "?page=3&limit=50&search=%20ann%20&sort=birth_date&order=desc", allowed(GET), null);
        verify(service).list(new PageQuery(3, 50, "ann"), PersonSort.of("birth_date", "desc"));
    }

    @Test
    void readsCreatesUpdatesAndDeletes() {
        given(service.findById(5)).willReturn(DETAIL);
        given(service.create(INPUT, USER_ID)).willReturn(DETAIL);
        given(service.update(5, INPUT, USER_ID)).willReturn(DETAIL);

        assertThat(send(GET, BASE + "/5", allowed(GET), null)).hasStatusOk().bodyJson().isStrictlyEqualTo(DETAIL_JSON);
        assertThat(send(POST, BASE, allowed(POST), BODY)).hasStatus(201).bodyJson().isStrictlyEqualTo(DETAIL_JSON);
        assertThat(send(PATCH, BASE + "/5", allowed(PATCH), BODY)).hasStatusOk().bodyJson().isStrictlyEqualTo(DETAIL_JSON);
        assertThat(send(DELETE, BASE + "/5", allowed(DELETE), null)).hasStatus(204).body().isEmpty();
        verify(service).delete(5, USER_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{\"surname\":\"Петренко\",\"name\":\"Іван\"}",
        "{\"surname\":\"Петренко\",\"name\":\"Іван\",\"patronymic\":\" \",\"birth_date\":null}",
    })
    void patronymicAndBirthDateAreOptional(String body) {
        assertThat(send(POST, BASE, allowed(POST), body)).hasStatus(201);
        verify(service).create(new PersonRequests.Save("Петренко", "Іван", null, null), USER_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{}                                                              | Прізвище має містити від 1 до 255 символів",
        "{\"surname\":\" \",\"name\":\"x\"}                              | Прізвище має містити від 1 до 255 символів",
        "{\"surname\":\"x\"}                                             | Ім'я має містити від 1 до 255 символів",
        "{\"surname\":\"x\",\"name\":\" \"}                              | Ім'я має містити від 1 до 255 символів",
        "{\"surname\":\"x\",\"name\":\"y\",\"birth_date\":\"1899-12-31\"} | Дата народження має бути не раніше 01.01.1900 і не в майбутньому",
        "{\"surname\":\"x\",\"name\":\"y\",\"birth_date\":\"2990-05-01\"} | Дата народження має бути не раніше 01.01.1900 і не в майбутньому",
        "{\"surname\":\"x\",\"name\":\"y\",\"birth_date\":\"1990-02-30\"} | Некоректний запит",
        "{\"surname\":\"x\",\"name\":\"y\",\"birth_date\":\"01.05.1990\"} | Некоректний запит",
        "{\"surname\":5,\"name\":\"y\"}                                  | Некоректний запит",
    }, quoteCharacter = '`')
    void rejectsInvalidBodies(String body, String message) {
        assertThat(send(POST, BASE, allowed(POST), body))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "surname    | Прізвище має містити від 1 до 255 символів",
        "name       | Ім'я має містити від 1 до 255 символів",
        "patronymic | По батькові має бути не довшим за 255 символів",
    })
    void limitsTheLengthOfNames(String field, String message) {
        String body = "{\"surname\":\"x\",\"name\":\"y\",\"patronymic\":\"z\"}"
                .replaceFirst("(\"" + field + "\":\")", "$1" + "a".repeat(255));
        assertThat(send(PATCH, BASE + "/5", allowed(PATCH), body))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
    }

    @Test
    void acceptsTodayAndTheEarliestBirthDate() {
        for (Object date : List.of(LocalDate.now(), "1900-01-01")) {
            String body = "{\"surname\":\"x\",\"name\":\"y\",\"birth_date\":\"" + date + "\"}";
            assertThat(send(POST, BASE, allowed(POST), body)).hasStatus(201);
        }
    }

    @Test
    void reportsUnknownAndNonNumericIds() {
        willThrow(new AppException(HttpStatus.NOT_FOUND, ErrorCode.PERSON_NOT_FOUND)).given(service).findById(anyInt());

        assertThat(send(GET, BASE + "/9", allowed(GET), null))
                .hasStatus(404).bodyJson().isStrictlyEqualTo("{\"error\":\"Людину не знайдено\"}");
        assertThat(send(GET, BASE + "/abc", allowed(GET), null)).hasStatus(400);
    }
}
