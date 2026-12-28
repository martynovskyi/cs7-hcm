package com.cs7.hcm.employment.employment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.GET;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(VacationBalanceReportController.class)
class VacationBalanceReportControllerTest extends ApiTest {

    private static final String PATH = "/api/v1/reports/vacation-balances";

    @MockitoBean
    VacationBalanceReportService service;

    @Test
    void needsAccessToBothEmployeesAndTheirDaysOff() {
        assertThat(send(GET, PATH, null, null)).hasStatus(401);
        assertThat(send(GET, PATH, token(Permissions.EMPLOYMENT_READ), null)).hasStatus(403);
        assertThat(send(GET, PATH, token(Permissions.ABSENCE_READ), null)).hasStatus(403);
        assertThat(send(GET, PATH, token("employment:read:own", "absence:read:own"), null)).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void returnsThePdf() {
        byte[] pdf = {'%', 'P', 'D', 'F'};
        given(service.create()).willReturn(pdf);

        assertThat(send(GET, PATH, token(Permissions.EMPLOYMENT_READ, Permissions.ABSENCE_READ), null))
                .hasStatusOk().hasContentType(MediaType.APPLICATION_PDF)
                .body().isEqualTo(pdf);
    }

    @Test
    void answersAFailureWithJson() {
        given(service.create()).willThrow(new IllegalStateException("broken"));

        assertThat(send(GET, PATH, token(Permissions.EMPLOYMENT_READ, Permissions.ABSENCE_READ), null))
                .hasStatus(500).bodyJson().hasPath("$.error");
    }
}
