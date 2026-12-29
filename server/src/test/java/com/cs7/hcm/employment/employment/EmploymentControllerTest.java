package com.cs7.hcm.employment.employment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import com.cs7.hcm.employment.department.DepartmentResponses;
import com.cs7.hcm.employment.position.PositionResponses;
import com.cs7.hcm.shared.ActiveStatus;
import com.cs7.hcm.shared.PageQuery;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(EmploymentController.class)
class EmploymentControllerTest extends ApiTest {

    private static final String LIST = "/api/v1/employments";
    private static final String OF_PERSON = "/api/v1/people/5/employments";
    private static final LocalDate START = LocalDate.of(2020, 1, 1);
    private static final String BODY = """
            {"positions":[{"position_id":3,"fte":50,"start_date":"2020-01-01"},{"position_id":4,"department_id":6,"fte":50,"end_date":"2020-01-01"}]}""";
    private static final EmploymentRequests.Save INPUT = new EmploymentRequests.Save(
            List.of(new EmploymentRequests.PositionInput(3, null, 50, START, null),
                    new EmploymentRequests.PositionInput(4, 6, 50, null, START)));
    private static final EmploymentResponses.Summary ROW = new EmploymentResponses.Summary(
            10, new EmploymentResponses.PersonName(5, "Петренко", "Іван", null),
            List.of(new EmploymentResponses.PositionInfo(
                    new PositionResponses.Summary(3, "Бухгалтер", ActiveStatus.ACTIVE), new DepartmentResponses.Summary(6, "Бухгалтерія", null, ActiveStatus.ACTIVE), 50,
                    START, null, EmploymentStatus.CURRENT)),
            START, null, EmploymentStatus.CURRENT);
    private static final String JSON = """
            {"id":10,"person":{"id":5,"surname":"Петренко","name":"Іван","patronymic":null},
             "positions":[{"position":{"id":3,"name":"Бухгалтер","status":"active"},"department":{"id":6,"name":"Бухгалтерія","short_name":null,"status":"active"},"fte":50,"start_date":"2020-01-01","end_date":null,"status":"current"}],"start_date":"2020-01-01","end_date":null,"status":"current"}""";

    @MockitoBean
    EmploymentService service;

    @ParameterizedTest
    @CsvSource({
        "GET,    /api/v1/employments,          read",
        "GET,    /api/v1/employments/10,       read",
        "GET,    /api/v1/people/5/employments, read",
        "POST,   /api/v1/people/5/employments, create",
        "PATCH,  /api/v1/employments/10,       update",
        "DELETE, /api/v1/employments/10,       delete",
    })
    void everyRouteNeedsASignedInUserWithItsPermission(String method, String path, String operation) {
        HttpMethod verb = HttpMethod.valueOf(method);
        // Access to people gives no access to their employments.
        String[] others = List.of("read", "create", "update", "delete").stream()
                .flatMap(o -> o.equals(operation)
                        ? List.of("person:" + o).stream()
                        : List.of("person:" + o, "employment:" + o).stream())
                .toArray(String[]::new);

        assertThat(send(verb, path, null, "{}")).hasStatus(401);
        assertThat(send(verb, path, token(others), "{}")).hasStatus(403);
        assertThat(send(verb, path, token("employment:" + operation + ":own"), "{}")).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void lists() {
        given(service.list(any())).willReturn(new EmploymentResponses.PageOf(List.of(ROW), 1, 1, 20));
        given(service.listByPerson(5)).willReturn(List.of(ROW));
        given(service.get(10)).willReturn(ROW);
        String token = token(Permissions.EMPLOYMENT_READ);

        assertThat(send(GET, LIST + "?page=3&limit=50&search=%20ann%20&status=ended&sort=start_date&order=desc", token, null))
                .hasStatusOk().bodyJson()
                .isStrictlyEqualTo("{\"data\":[" + JSON + "],\"total\":1,\"page\":1,\"limit\":20}");
        verify(service).list(EmploymentListQuery.of(new PageQuery(3, 50, "ann"), "ended", "start_date", "desc"));
        assertThat(send(GET, OF_PERSON, token, null)).hasStatusOk().bodyJson().isStrictlyEqualTo("[" + JSON + "]");
        assertThat(send(GET, LIST + "/10", token, null)).hasStatusOk().bodyJson().isStrictlyEqualTo(JSON);
    }

    @Test
    void createsUpdatesAndDeletes() {
        given(service.create(5, INPUT, USER_ID)).willReturn(ROW);
        given(service.update(10, INPUT, USER_ID)).willReturn(ROW);

        assertThat(send(POST, OF_PERSON, token(Permissions.EMPLOYMENT_CREATE), BODY))
                .hasStatus(201).bodyJson().isStrictlyEqualTo(JSON);
        assertThat(send(PATCH, LIST + "/10", token(Permissions.EMPLOYMENT_UPDATE), BODY))
                .hasStatusOk().bodyJson().isStrictlyEqualTo(JSON);
        assertThat(send(DELETE, LIST + "/10", token(Permissions.EMPLOYMENT_DELETE), null)).hasStatus(204);
        verify(service).delete(10, USER_ID);
    }

    @Test
    void theDatesAreOptionalAndTheFteLimitsAreIncluded() {
        for (int fte : new int[] {1, 200}) {
            String body = "{\"positions\":[{\"position_id\":3,\"fte\":" + fte + "}]}";
            assertThat(send(POST, OF_PERSON, token(Permissions.EMPLOYMENT_CREATE), body)).hasStatus(201);
            verify(service).create(5, new EmploymentRequests.Save(
                    List.of(new EmploymentRequests.PositionInput(3, null, fte, null, null))), USER_ID);
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "{} | Вкажіть від 1 до 10 посад",
        "{\"positions\":[]} | Вкажіть від 1 до 10 посад",
        "{\"positions\":[{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50},{\"position_id\":3,\"fte\":50}]} | Вкажіть від 1 до 10 посад",
        "{\"positions\":[null]} | Некоректний запит",
        "{\"positions\":[{\"fte\":50}]} | Оберіть посаду",
        "{\"positions\":[{\"position_id\":3}]} | Ставка має бути цілим числом від 1 до 200 %",
        "{\"positions\":[{\"position_id\":3,\"fte\":50},{\"position_id\":4,\"fte\":0}]} | Ставка має бути цілим числом від 1 до 200 %",
        "{\"positions\":[{\"position_id\":3,\"fte\":201}]} | Ставка має бути цілим числом від 1 до 200 %",
        "{\"positions\":[{\"position_id\":3,\"fte\":50.5}]} | Некоректний запит",
        "{\"positions\":[{\"position_id\":3,\"department_id\":\"6\",\"fte\":50}]} | Некоректний запит",
        "{\"positions\":[{\"position_id\":\"3\",\"fte\":50}]} | Некоректний запит",
        "{\"positions\":[{\"position_id\":3,\"fte\":50,\"start_date\":\"2020-02-30\"}]} | Некоректний запит",
    })
    void rejectsInvalidBodies(String body, String message) {
        assertThat(send(POST, OF_PERSON, token(Permissions.EMPLOYMENT_CREATE), body))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
        verifyNoInteractions(service);
    }
}
