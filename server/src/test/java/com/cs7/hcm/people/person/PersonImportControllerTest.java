package com.cs7.hcm.people.person;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.people.person.PersonImportResponses.Status;
import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@WebMvcTest(PersonImportController.class)
class PersonImportControllerTest extends ApiTest {

    private static final String BASE = "/api/v1/people/import";
    private static final byte[] FILE = {1, 2, 3};

    @MockitoBean
    PersonImportService service;

    private String allowed() {
        return token(Permissions.PERSON_READ, Permissions.PERSON_CREATE, Permissions.PERSON_UPDATE);
    }

    private MvcTestResult upload(String token) {
        return mvc.post().uri(BASE + "/preview").multipart()
                .file(new MockMultipartFile("file", "people.csv", "text/csv", FILE))
                .header("Authorization", "Bearer " + token)
                .exchange();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/preview"})
    void needsAllThreePermissions(String path) {
        assertThat(send(POST, BASE + path, null, "{}")).hasStatus(401);
        for (String[] some : new String[][] {
            {Permissions.PERSON_READ, Permissions.PERSON_CREATE},
            {Permissions.PERSON_READ, Permissions.PERSON_UPDATE},
            {Permissions.PERSON_CREATE, Permissions.PERSON_UPDATE},
        }) {
            assertThat(send(POST, BASE + path, token(some), "{}")).hasStatus(403);
        }
        verifyNoInteractions(service);
    }

    @Test
    void previewsTheUploadedFile() {
        var match = new PersonResponses.Summary(5, "Петренко", "Іван", null, LocalDate.of(1990, 5, 1));
        given(service.preview(FILE)).willReturn(new PersonImportResponses.Preview(
                List.of(new PersonImportResponses.Row(
                        2, Status.CONFLICT, "Петренко", "Ян", null, "1990-05-01", null, List.of(match), null))));

        assertThat(upload(allowed())).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"rows":[{"line":2,"status":"conflict","surname":"Петренко","name":"Ян","patronymic":null,
                          "birth_date":"1990-05-01","error":null,"duplicate_of":null,
                          "matches":[{"id":5,"surname":"Петренко","name":"Іван","patronymic":null,"birth_date":"1990-05-01"}]}]}""");
    }

    @Test
    void reportsAMissingOrTooLargeFile() {
        assertThat(send(POST, BASE + "/preview", allowed(), null)).hasStatus(400);
        given(service.preview(any())).willThrow(new MaxUploadSizeExceededException(1));
        assertThat(upload(allowed()))
                .hasStatus(413).bodyJson().isStrictlyEqualTo("{\"error\":\"Файл завеликий: не більше 2 МБ\"}");
    }

    @Test
    void confirmsTheRows() {
        given(service.confirm(new PersonImportRequests.Confirm(List.of(
                new PersonImportRequests.Row(null, new PersonRequests.Save("Шевчук", "Олена", null, null)),
                new PersonImportRequests.Row(5, new PersonRequests.Save("Петренко", "Іван", null, LocalDate.of(1990, 5, 1))))),
                USER_ID)).willReturn(new PersonImportResponses.Result(1, 1));

        assertThat(send(POST, BASE, allowed(), """
                {"rows":[{"person_id":null,"person":{"surname":"Шевчук","name":"Олена"}},
                         {"person_id":5,"person":{"surname":"Петренко","name":"Іван","birth_date":"1990-05-01"}}]}"""))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"created\":1,\"updated\":1}");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "{}                                                       | Некоректний запит",
        "{\"rows\":[]}                                            | Некоректний запит",
        "{\"rows\":[null]}                                        | Некоректний запит",
        "{\"rows\":[{\"person_id\":5}]}                           | Некоректний запит",
        "{\"rows\":[{\"person\":{\"surname\":\"\",\"name\":\"x\"}}]} | Прізвище має містити від 1 до 255 символів",
    })
    void rejectsInvalidBodies(String body, String message) {
        assertThat(send(POST, BASE, allowed(), body))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
        verifyNoInteractions(service);
    }
}
