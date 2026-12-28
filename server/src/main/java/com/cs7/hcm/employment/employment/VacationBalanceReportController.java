package com.cs7.hcm.employment.employment;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Permissions for this route are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/reports/vacation-balances")
class VacationBalanceReportController {

    private final VacationBalanceReportService reportService;

    VacationBalanceReportController(VacationBalanceReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping(produces = MediaType.APPLICATION_PDF_VALUE)
    byte[] create() {
        return reportService.create();
    }
}
