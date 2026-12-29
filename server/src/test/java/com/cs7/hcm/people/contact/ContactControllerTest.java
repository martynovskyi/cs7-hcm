package com.cs7.hcm.people.contact;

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
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(ContactController.class)
class ContactControllerTest extends ApiTest {

    private static final String LIST = "/api/v1/people/5/contacts";
    private static final String ONE = "/api/v1/contacts/3";
    private static final ContactRequests.Save INPUT =
            new ContactRequests.Save("Петренко Марія", "мати", "phone", "+380 44 000 00 00", "після 18:00", true);
    private static final ContactResponses.Summary CONTACT = new ContactResponses.Summary(
            3, "Петренко Марія", "мати", ContactType.PHONE, "+380 44 000 00 00", "після 18:00", true);
    private static final String BODY = """
            {"relative_name":" Петренко Марія ","kinship":" мати ","type":"phone","value":" +380 44 000 00 00 ",
             "note":" після 18:00 ","is_primary":true}""";
    private static final String JSON = """
            {"id":3,"relative_name":"Петренко Марія","kinship":"мати","type":"phone","value":"+380 44 000 00 00",
             "note":"після 18:00","is_primary":true}""";

    @MockitoBean
    ContactService service;

    @ParameterizedTest
    @CsvSource({
        "GET,    /api/v1/people/5/contacts, person:read",
        "POST,   /api/v1/people/5/contacts, person:update",
        "PATCH,  /api/v1/contacts/3,        person:update",
        "DELETE, /api/v1/contacts/3,        person:update",
    })
    void everyRouteNeedsASignedInUserWithItsPermission(String method, String path, String permission) {
        HttpMethod verb = HttpMethod.valueOf(method);
        String[] others = Stream.of("person:read", "person:create", "person:update", "person:delete")
                .filter(p -> !p.equals(permission)).toArray(String[]::new);

        assertThat(send(verb, path, null, "{}")).hasStatus(401);
        assertThat(send(verb, path, token(others), "{}")).hasStatus(403);
        assertThat(send(verb, path, token(permission + ":own"), "{}")).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void listsCreatesUpdatesAndDeletes() {
        given(service.list(5)).willReturn(List.of(CONTACT));
        given(service.create(5, INPUT, USER_ID)).willReturn(CONTACT);
        given(service.update(3, INPUT, USER_ID)).willReturn(CONTACT);

        assertThat(send(GET, LIST, token(Permissions.PERSON_READ), null))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("[" + JSON + "]");
        assertThat(send(POST, LIST, token(Permissions.PERSON_UPDATE), BODY)).hasStatus(201).bodyJson().isStrictlyEqualTo(JSON);
        assertThat(send(PATCH, ONE, token(Permissions.PERSON_UPDATE), BODY)).hasStatusOk().bodyJson().isStrictlyEqualTo(JSON);
        assertThat(send(DELETE, ONE, token(Permissions.PERSON_UPDATE), null)).hasStatus(204);
        verify(service).delete(3, USER_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{\"type\":\"other\",\"value\":\"x\"}",
        "{\"relative_name\":\" \",\"kinship\":\"\",\"type\":\"other\",\"value\":\"x\",\"note\":\" \",\"is_primary\":null}",
    })
    void onlyTypeAndValueAreMandatory(String body) {
        assertThat(send(POST, LIST, token(Permissions.PERSON_UPDATE), body)).hasStatus(201);
        verify(service).create(5, new ContactRequests.Save(null, null, "other", "x", null, false), USER_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "{}                                   | Оберіть вид контакту",
        "{\"type\":\"fax\",\"value\":\"x\"}   | Оберіть вид контакту",
        "{\"type\":\"phone\"}                 | Контакт має містити від 1 до 255 символів",
        "{\"type\":\"phone\",\"value\":\" \"} | Контакт має містити від 1 до 255 символів",
    })
    void rejectsInvalidBodies(String body, String message) {
        assertThat(send(POST, LIST, token(Permissions.PERSON_UPDATE), body))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "relative_name | 255 | Ім'я родича має бути не довшим за 255 символів",
        "kinship       | 100 | Спорідненість має бути не довшою за 100 символів",
        "value         | 255 | Контакт має містити від 1 до 255 символів",
        "note          | 500 | Примітка має бути не довшою за 500 символів",
    })
    void limitsTheLengthOfText(String field, int max, String message) {
        String body = "{\"relative_name\":\"r\",\"kinship\":\"k\",\"type\":\"other\",\"value\":\"v\",\"note\":\"n\"}";
        String tooLong = body.replaceFirst("(\"" + field + "\":\")", "$1" + "a".repeat(max));
        assertThat(send(PATCH, ONE, token(Permissions.PERSON_UPDATE), tooLong))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
    }
}
