package com.cs7.hcm.employment.employment;

import com.cs7.hcm.shared.CurrentUserId;
import jakarta.validation.Valid;
import java.io.IOException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Permissions for these routes are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/positions/import")
class PositionImportController {

    private final PositionImportService importService;

    PositionImportController(PositionImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/preview")
    PositionImportResponses.Preview preview(@RequestParam MultipartFile file) throws IOException {
        return importService.preview(file.getBytes());
    }

    @PostMapping
    PositionImportResponses.Result confirm(
            @Valid @RequestBody PositionImportRequests.Confirm body, @CurrentUserId int userId) {
        return importService.confirm(body, userId);
    }
}
