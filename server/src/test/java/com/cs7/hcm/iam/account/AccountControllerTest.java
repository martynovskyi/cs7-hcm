package com.cs7.hcm.iam.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AccountController.class)
class AccountControllerTest extends ApiTest {

    private static final String BASE = "/api/v1/accounts";
    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 1, 1, 0, 0);
    private static final AccountResponses.Saved SAVED =
            new AccountResponses.Saved(1000, "new-user", "New", null, "new@example.com", CREATED);

    @MockitoBean
    AccountService service;

    private String read() {
        return token(Permissions.ACCOUNT_READ);
    }

    private String create() {
        return token(Permissions.ACCOUNT_CREATE);
    }

    private String update() {
        return token(Permissions.ACCOUNT_UPDATE);
    }

    @ParameterizedTest
    @CsvSource({
        "GET,''", "GET,/me", "GET,/me/permissions", "GET,/1", "POST,''", "PATCH,/me", "PATCH,/me/password", "PATCH,/1", "PATCH,/1/password",
        "PATCH,/1/roles", "PATCH,/1/status"
    })
    void everyRouteNeedsASignedInUser(String method, String path) {
        assertThat(send(HttpMethod.valueOf(method), BASE + path, null, "{}"))
                .hasStatus(401)
                .bodyJson().isStrictlyEqualTo("{\"error\":\"Необхідна автентифікація\"}");
        assertThat(send(HttpMethod.valueOf(method), BASE + path, "garbage", "{}")).hasStatus(401);
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @CsvSource({"POST,''", "PATCH,/1", "PATCH,/1/password", "PATCH,/1/roles", "PATCH,/1/status"})
    void changingAccountsNeedsTheWritePermissionEvenWithAnInvalidBody(String method, String path) {
        assertThat(send(HttpMethod.valueOf(method), BASE + path, read(), "{\"bad\":1}"))
                .hasStatus(403)
                .bodyJson().isStrictlyEqualTo("{\"error\":\"Доступ заборонено\"}");
    }

    @Test
    void creatingAndUpdatingAreSeparatePermissions() {
        assertThat(send(POST, BASE, update(), "{}")).hasStatus(403);
        assertThat(send(PATCH, BASE + "/1", create(), "{}")).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void operationsWithoutARouteStayClosed() {
        String everything =
                token(Permissions.ACCOUNT_READ, Permissions.ACCOUNT_CREATE, Permissions.ACCOUNT_UPDATE);
        assertThat(send(HttpMethod.DELETE, BASE + "/1", everything, null)).hasStatus(403);
    }

    @ParameterizedTest
    @CsvSource({"''", "/1"})
    void readingAccountsNeedsTheReadPermission(String path) {
        assertThat(send(GET, BASE + path, update(), null)).hasStatus(403);
    }

    @ParameterizedTest
    @CsvSource({
        "'',1,20,", "?page=3&limit=50,3,50,", "?page=0&limit=0,1,20,", "?page=-5&limit=-5,1,1,",
        "?page=x&limit=999,1,100,", "?search=%20ann%20,1,20,ann", "?search=%20,1,20,"
    })
    void listNormalisesItsParameters(String query, int page, int limit, String search) {
        given(service.list(anyInt(), anyInt(), any())).willReturn(new AccountResponses.PageOf(List.of(), 0, page, limit));

        assertThat(send(GET, BASE + query, read(), null)).hasStatusOk();

        verify(service).list(page, limit, search);
    }

    @Test
    void listReturnsThePage() {
        var row = new AccountResponses.Summary(1, "user1", null, "S", null, AccountStatus.ACTIVE);
        given(service.list(1, 20, null)).willReturn(new AccountResponses.PageOf(List.of(row), 1, 1, 20));

        assertThat(send(GET, BASE, read(), null)).bodyJson().isStrictlyEqualTo("""
                {"data":[{"id":1,"login":"user1","name":null,"surname":"S","email":null,"status":"active"}],
                 "total":1,"page":1,"limit":20}""");
    }

    @Test
    void getByIdAndMeReturnTheDetail() {
        given(service.findById(anyInt())).willReturn(new AccountResponses.Detail(
                1000, "user1", null, null, null, AccountStatus.NEW, CREATED, 7, CREATED, 8, List.of("Admin")));
        String json = """
                {"id":1000,"login":"user1","name":null,"surname":null,"email":null,"status":"new",
                 "created_at":"2026-01-01T00:00:00.000Z","created_by":7,
                 "updated_at":"2026-01-01T00:00:00.000Z","updated_by":8,"roles":["Admin"]}""";

        assertThat(send(GET, BASE + "/1000", read(), null)).bodyJson().isStrictlyEqualTo(json);
        assertThat(send(GET, BASE + "/me", token(), null)).bodyJson().isStrictlyEqualTo(json);

        verify(service).findById(1000);
        verify(service).findById(USER_ID);
    }

    @Test
    void anyoneSignedInCanReadTheirOwnPermissions() {
        assertThat(send(GET, BASE + "/me/permissions", token("account:read", "person:read:own"), null))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"permissions\":[\"account:read\",\"person:read:own\"]}");
        assertThat(send(GET, BASE + "/me/permissions", token(), null))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"permissions\":[]}");
    }

    @ParameterizedTest
    @CsvSource({"GET,/abc", "PATCH,/abc", "PATCH,/abc/password", "PATCH,/abc/roles", "PATCH,/abc/status"})
    void rejectsANonNumericId(String method, String path) {
        String body = path.endsWith("password") ? "{\"password\":\"newpass1\"}"
                : path.endsWith("roles") ? "{\"roleIds\":[1]}"
                : path.endsWith("status") ? "{\"status\":\"active\"}" : "{}";
        assertThat(send(HttpMethod.valueOf(method), BASE + path,
                        token(Permissions.ACCOUNT_READ, Permissions.ACCOUNT_UPDATE), body))
                .hasStatus(400)
                .bodyJson().isStrictlyEqualTo("{\"error\":\"Ідентифікатор має бути числом\"}");
        verifyNoInteractions(service);
    }

    @Test
    void createTrimsInputTreatsEmptyAsAbsentAndReturns201() {
        given(service.create(any(), anyInt())).willReturn(SAVED);

        assertThat(send(POST, BASE, create(), """
                {"login":" new-user ","password":"letmein1","email":" new@example.com ","name":"New","surname":""}"""))
                .hasStatus(201)
                .bodyJson().isStrictlyEqualTo("""
                {"id":1000,"login":"new-user","name":"New","surname":null,"email":"new@example.com",
                 "created_at":"2026-01-01T00:00:00.000Z"}""");

        verify(service).create(
                new AccountRequests.Create("new-user", "letmein1", "new@example.com", "New", null), USER_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{\"login\":\"ab\",\"password\":\"short\"}                                 | Логін має містити від 5 до 32 символів",
        "{\"password\":\"letmein1\"}                                               | Логін має містити від 5 до 32 символів",
        "{\"login\":\"abcde\",\"password\":\"short\",\"email\":\"x\"}              | Пароль має містити від 8 до 64 символів",
        "{\"login\":\"abcde\",\"password\":\"12345678\"}                           | Пароль має містити хоча б одну літеру",
        "{\"login\":\"abcde\",\"password\":\"abcdefgh\"}                           | Пароль має містити хоча б одну цифру",
        "{\"login\":\"abcde\",\"password\":\"letmein1\",\"email\":\"a..b@c.com\"}  | Некоректний email",
        "{\"login\":12345,\"password\":\"letmein1\"}                               | Некоректний запит",
        "{\"login\":                                                               | Некоректний запит",
    })
    void createReportsTheFirstInvalidField(String body, String message) {
        assertThat(send(POST, BASE, create(), body))
                .hasStatus(400)
                .bodyJson().extractingPath("$.error").isEqualTo(message);
        verifyNoInteractions(service);
    }

    @Test
    void rejectsOverlongNames() {
        String longName = "я".repeat(256);
        assertThat(send(PATCH, BASE + "/me", token(), "{\"name\":\"" + longName + "\"}"))
                .hasStatus(400).bodyJson().extractingPath("$.error").asString().startsWith("Ім'я");
        assertThat(send(PATCH, BASE + "/me", token(), "{\"surname\":\"" + longName + "\"}"))
                .hasStatus(400).bodyJson().extractingPath("$.error").asString().startsWith("Прізвище");
    }

    @Test
    void updateTargetsTheGivenAccountAndUpdateMeTheCaller() {
        given(service.update(anyInt(), any(), anyInt())).willReturn(SAVED);
        var edit = new AccountRequests.Edit("new@example.com", null, null);

        assertThat(send(PATCH, BASE + "/1000", update(), "{\"email\":\"new@example.com\"}")).hasStatusOk();
        assertThat(send(PATCH, BASE + "/me", token(), "{\"email\":\"new@example.com\"}")).hasStatusOk();

        verify(service).update(1000, edit, USER_ID);
        verify(service).update(USER_ID, edit, USER_ID);
    }

    @Test
    void passwordChangesReturn204() {
        assertThat(send(PATCH, BASE + "/1000/password", update(), "{\"password\":\"newpass1\"}"))
                .hasStatus(204).body().isEmpty();
        assertThat(send(PATCH, BASE + "/me/password", token(),
                "{\"currentPassword\":\"oldpass1\",\"password\":\"newpass1\"}")).hasStatus(204);

        verify(service).changePassword(1000, "newpass1", USER_ID);
        verify(service).changeMyPassword(USER_ID, "oldpass1", "newpass1");
    }

    @Test
    void changeMyPasswordRequiresTheCurrentPassword() {
        assertThat(send(PATCH, BASE + "/me/password", token(), "{\"currentPassword\":\"\",\"password\":\"newpass1\"}"))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo("Поточний пароль обов'язковий");
    }

    @Test
    void updateStatusAcceptsOnlyActiveAndDisabled() {
        given(service.updateStatus(1000, AccountStatus.DISABLED, USER_ID))
                .willReturn(new AccountResponses.Status(AccountStatus.DISABLED));

        assertThat(send(PATCH, BASE + "/1000/status", update(), "{\"status\":\"disabled\"}"))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"status\":\"disabled\"}");
        assertThat(send(PATCH, BASE + "/1000/status", update(), "{\"status\":\"new\"}")).hasStatus(400);
    }

    @Test
    void updateRolesAcceptsOnlyWholeNumbers() {
        given(service.updateRoles(1000, List.of(1, 3), USER_ID)).willReturn(List.of("Admin", "Editor"));

        assertThat(send(PATCH, BASE + "/1000/roles", update(), "{\"roleIds\":[1,3]}"))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"roles\":[\"Admin\",\"Editor\"]}");
        for (String bad : List.of("{}", "{\"roleIds\":\"x\"}", "{\"roleIds\":[\"1\"]}", "{\"roleIds\":[1.5]}",
                "{\"roleIds\":[null]}")) {
            assertThat(send(PATCH, BASE + "/1000/roles", update(), bad)).as(bad).hasStatus(400);
        }
    }

    @Test
    void serviceErrorsKeepTheirStatusAndMessageAndUnexpectedOnesAreHidden() {
        given(service.findById(1)).willThrow(new AppException(HttpStatus.NOT_FOUND, ErrorCode.ACCOUNT_NOT_FOUND));
        given(service.findById(2)).willThrow(new IllegalStateException("secret detail"));

        assertThat(send(GET, BASE + "/1", read(), null))
                .hasStatus(404).bodyJson().isStrictlyEqualTo("{\"error\":\"Обліковий запис не знайдено\"}");
        assertThat(send(GET, BASE + "/2", read(), null))
                .hasStatus(500).bodyJson().isStrictlyEqualTo("{\"error\":\"Внутрішня помилка сервера\"}");
    }

    @Test
    void disabledAccountIs401EvenWithALiveToken() {
        String token = token("account:read", "account:update");
        given(access.permissions(USER_ID)).willReturn(Optional.empty());

        assertThat(send(GET, "/api/v1/accounts", token, null)).hasStatus(401);
        assertThat(send(GET, "/api/v1/accounts/me", token, null)).hasStatus(401);
    }

    @Test
    void permissionsComeFromTheAccountNotTheToken() {
        String token = token("account:read", "account:update");
        given(access.permissions(USER_ID)).willReturn(Optional.of(List.of()));

        assertThat(send(GET, "/api/v1/accounts", token, null)).hasStatus(403);
    }
}
