package com.cs7.hcm.employment.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import com.cs7.hcm.employment.department.DepartmentImportResponses.Status;
import com.cs7.hcm.shared.ActiveStatus;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(DepartmentImportController.class)
class DepartmentImportControllerTest extends ApiTest {

    private static final String BASE = "/api/v1/departments/import";
    private static final byte[] FILE = {1, 2, 3};

    @MockitoBean
    DepartmentImportService service;

    private String allowed() {
        return token(Permissions.DEPARTMENT_READ, Permissions.DEPARTMENT_CREATE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/preview"})
    void needsBothPermissions(String path) {
        assertThat(send(POST, BASE + path, null, "{}")).hasStatus(401);
        for (String one : List.of(Permissions.DEPARTMENT_READ, Permissions.DEPARTMENT_CREATE)) {
            assertThat(send(POST, BASE + path, token(one, Permissions.DEPARTMENT_UPDATE), "{}")).hasStatus(403);
        }
        verifyNoInteractions(service);
    }

    @Test
    void previewsTheUploadedFile() {
        given(service.preview(FILE)).willReturn(new DepartmentImportResponses.Preview(List.of(
                new DepartmentImportResponses.Row(
                        2, Status.EXISTING, "канцелярія", null, null, new DepartmentResponses.Summary(4, "Канцелярія", null, ActiveStatus.ACTIVE), null),
                new DepartmentImportResponses.Row(4, Status.DUPLICATE, "Бібліотека", "БІБ", null, null, 3))));

        assertThat(mvc.post().uri(BASE + "/preview").multipart()
                        .file(new MockMultipartFile("file", "departments.csv", "text/csv", FILE))
                        .header("Authorization", "Bearer " + allowed())
                        .exchange())
                .hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"rows":[{"line":2,"status":"existing","name":"канцелярія","short_name":null,"error":null,
                          "existing":{"id":4,"name":"Канцелярія","short_name":null,"status":"active"},"duplicate_of":null},
                         {"line":4,"status":"duplicate","name":"Бібліотека","short_name":"БІБ","error":null,"existing":null,"duplicate_of":3}]}""");
    }

    @Test
    void confirmsTheRows() {
        given(service.confirm(
                        new DepartmentImportRequests.Confirm(List.of(new DepartmentRequests.Save("Канцелярія", "КАНЦ"))), USER_ID))
                .willReturn(new DepartmentImportResponses.Result(1));

        assertThat(send(POST, BASE, allowed(), "{\"rows\":[{\"name\":\" Канцелярія \",\"short_name\":\"КАНЦ\"}]}"))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"created\":1}");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "{}                          | Некоректний запит",
        "{\"rows\":[]}               | Некоректний запит",
        "{\"rows\":[null]}           | Некоректний запит",
        "{\"rows\":[{\"name\":\" \"}]} | Назва має містити від 1 до 255 символів",
    })
    void rejectsInvalidBodies(String body, String message) {
        assertThat(send(POST, BASE, allowed(), body))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
        verifyNoInteractions(service);
    }
}
