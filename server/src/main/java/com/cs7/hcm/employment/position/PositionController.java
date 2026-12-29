package com.cs7.hcm.employment.position;

import com.cs7.hcm.shared.ActiveStatus;
import com.cs7.hcm.shared.CurrentUserId;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Permissions for these routes are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/positions")
class PositionController {

    private final PositionService positionService;

    PositionController(PositionService positionService) {
        this.positionService = positionService;
    }

    @GetMapping
    List<PositionResponses.Summary> list() {
        return positionService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PositionResponses.Summary create(@Valid @RequestBody PositionRequests.Save body, @CurrentUserId int userId) {
        return positionService.create(body, userId);
    }

    @PatchMapping("/{id}")
    PositionResponses.Summary update(
            @PathVariable int id, @Valid @RequestBody PositionRequests.Save body, @CurrentUserId int userId) {
        return positionService.update(id, body, userId);
    }

    @PatchMapping("/{id}/status")
    PositionResponses.Summary updateStatus(
            @PathVariable int id,
            @Valid @RequestBody PositionRequests.UpdateStatus body,
            @CurrentUserId int userId) {
        return positionService.updateStatus(id, ActiveStatus.of(body.status()), userId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable int id, @CurrentUserId int userId) {
        positionService.delete(id, userId);
    }
}
