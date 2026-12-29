package com.cs7.hcm.people.contact;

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
@RequestMapping("/api/v1")
class ContactController {

    private final ContactService contactService;

    ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping("/people/{personId}/contacts")
    List<ContactResponses.Summary> list(@PathVariable int personId) {
        return contactService.list(personId);
    }

    @PostMapping("/people/{personId}/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    ContactResponses.Summary create(
            @PathVariable int personId, @Valid @RequestBody ContactRequests.Save body, @CurrentUserId int userId) {
        return contactService.create(personId, body, userId);
    }

    @PatchMapping("/contacts/{id}")
    ContactResponses.Summary update(
            @PathVariable int id, @Valid @RequestBody ContactRequests.Save body, @CurrentUserId int userId) {
        return contactService.update(id, body, userId);
    }

    @DeleteMapping("/contacts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable int id, @CurrentUserId int userId) {
        contactService.delete(id, userId);
    }
}
