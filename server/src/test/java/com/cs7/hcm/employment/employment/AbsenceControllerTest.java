package com.cs7.hcm.employment.employment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AbsenceController.class)
class AbsenceControllerTest extends ApiTest {

    private static final String EMPLOYMENT = "/api/v1/employments/10";
    private static final LocalDate START = LocalDate.of(2026, 8, 1);
    private static final LocalDate END = LocalDate.of(2026, 8, 14);
    private static final AbsenceRequests.SaveAbsence ABSENCE_INPUT = new AbsenceRequests.SaveAbsence("sick", START, END, 13);
    private static final AbsenceRequests.SaveBalance BALANCE_INPUT = new AbsenceRequests.SaveBalance(START, END, 0);
    private static final AbsenceResponses.Summary ABSENCE = new AbsenceResponses.Summary(3, AbsenceType.SICK, START, END, 13);
    private static final AbsenceResponses.Balance BALANCE = new AbsenceResponses.Balance(4, START, END, 0);
    private static final String DATES = "\"start_date\":\"2026-08-01\",\"end_date\":\"2026-08-14\"";
    private static final String ABSENCE_BODY = "{\"type\":\"sick\"," + DATES + ",\"days\":13}";
    private static final String BALANCE_BODY = "{" + DATES + ",\"days\":0}";
    private static final String ABSENCE_JSON = "{\"id\":3,\"type\":\"sick\"," + DATES + ",\"days\":13}";
    private static final String BALANCE_JSON = "{\"id\":4," + DATES + ",\"days\":0}";

    @MockitoBean
    AbsenceService service;

    @ParameterizedTest
    @CsvSource({
        "GET,    /api/v1/employments/10/absences,               read",
        "POST,   /api/v1/employments/10/absences,       create",
        "PATCH,  /api/v1/absences/3,                    update",
        "DELETE, /api/v1/absences/3,                    delete",
        "POST,   /api/v1/employments/10/vacation-balances, create",
        "PATCH,  /api/v1/vacation-balances/4,              update",
        "DELETE, /api/v1/vacation-balances/4,              delete",
    })
    void everyRouteNeedsASignedInUserWithItsPermission(String method, String path, String operation) {
        HttpMethod verb = HttpMethod.valueOf(method);
        // Access to employments gives no access to their days off.
        String[] others = List.of("read", "create", "update", "delete").stream()
                .flatMap(o -> o.equals(operation)
                        ? List.of("employment:" + o).stream()
                        : List.of("employment:" + o, "absence:" + o).stream())
                .toArray(String[]::new);

        assertThat(send(verb, path, null, "{}")).hasStatus(401);
        assertThat(send(verb, path, token(others), "{}")).hasStatus(403);
        assertThat(send(verb, path, token("absence:" + operation + ":own"), "{}")).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void showsAbsencesAndBalances() {
        given(service.overview(10)).willReturn(new AbsenceResponses.Overview(List.of(BALANCE), List.of(ABSENCE)));

        assertThat(send(GET, EMPLOYMENT + "/absences", token(Permissions.ABSENCE_READ), null))
                .hasStatusOk().bodyJson()
                .isStrictlyEqualTo("{\"balances\":[" + BALANCE_JSON + "],\"absences\":[" + ABSENCE_JSON + "]}");
    }

    @Test
    void createsUpdatesAndDeletesAbsences() {
        given(service.createAbsence(10, ABSENCE_INPUT, USER_ID)).willReturn(ABSENCE);
        given(service.updateAbsence(3, ABSENCE_INPUT, USER_ID)).willReturn(ABSENCE);

        assertThat(send(POST, EMPLOYMENT + "/absences", token(Permissions.ABSENCE_CREATE), ABSENCE_BODY))
                .hasStatus(201).bodyJson().isStrictlyEqualTo(ABSENCE_JSON);
        assertThat(send(PATCH, "/api/v1/absences/3", token(Permissions.ABSENCE_UPDATE), ABSENCE_BODY))
                .hasStatusOk().bodyJson().isStrictlyEqualTo(ABSENCE_JSON);
        assertThat(send(DELETE, "/api/v1/absences/3", token(Permissions.ABSENCE_DELETE), null)).hasStatus(204);
        verify(service).deleteAbsence(3, USER_ID);
    }

    @Test
    void createsUpdatesAndDeletesBalances() {
        given(service.createBalance(10, BALANCE_INPUT, USER_ID)).willReturn(BALANCE);
        given(service.updateBalance(4, BALANCE_INPUT, USER_ID)).willReturn(BALANCE);

        assertThat(send(POST, EMPLOYMENT + "/vacation-balances", token(Permissions.ABSENCE_CREATE), BALANCE_BODY))
                .hasStatus(201).bodyJson().isStrictlyEqualTo(BALANCE_JSON);
        assertThat(send(PATCH, "/api/v1/vacation-balances/4", token(Permissions.ABSENCE_UPDATE), BALANCE_BODY))
                .hasStatusOk().bodyJson().isStrictlyEqualTo(BALANCE_JSON);
        assertThat(send(DELETE, "/api/v1/vacation-balances/4", token(Permissions.ABSENCE_DELETE), null)).hasStatus(204);
        verify(service).deleteBalance(4, USER_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "absences | {} | Оберіть вид відсутності",
        "absences | {\"type\":\"party\"} | Оберіть вид відсутності",
        "absences | {\"type\":\"sick\"} | Вкажіть дату початку",
        "absences | {\"type\":\"sick\",\"start_date\":\"2026-08-01\"} | Вкажіть дату завершення",
        "absences | {\"type\":\"sick\",\"start_date\":\"2026-08-01\",\"end_date\":\"2026-08-02\",\"days\":0} | Кількість днів має бути цілим числом від 1",
        "absences | {\"type\":\"sick\",\"start_date\":\"2026-02-30\"} | Некоректний запит",
        "vacation-balances | {} | Вкажіть дату початку",
        "vacation-balances | {\"start_date\":\"2026-08-01\",\"end_date\":\"2026-08-02\"} | Кількість днів має бути цілим числом від 0 до 366",
        "vacation-balances | {\"start_date\":\"2026-08-01\",\"end_date\":\"2026-08-02\",\"days\":-1} | Кількість днів має бути цілим числом від 0 до 366",
        "vacation-balances | {\"start_date\":\"2026-08-01\",\"end_date\":\"2026-08-02\",\"days\":367} | Кількість днів має бути цілим числом від 0 до 366",
    })
    void rejectsInvalidBodies(String path, String body, String message) {
        assertThat(send(POST, EMPLOYMENT + "/" + path, token(Permissions.ABSENCE_CREATE), body))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
        verifyNoInteractions(service);
    }
}
