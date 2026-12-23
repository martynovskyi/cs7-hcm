package com.cs7.hcm.people.person;

import com.cs7.hcm.shared.CurrentUserId;
import com.cs7.hcm.shared.PageQuery;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Permissions for these routes are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/people")
class PersonController {

    private final PersonService personService;

    PersonController(PersonService personService) {
        this.personService = personService;
    }

    @GetMapping
    PersonResponses.PageOf list(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String limit,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String order) {
        return personService.list(PageQuery.of(page, limit, search), PersonSort.of(sort, order));
    }

    @GetMapping("/{id}")
    PersonResponses.Detail getById(@PathVariable int id) {
        return personService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PersonResponses.Detail create(@Valid @RequestBody PersonRequests.Save body, @CurrentUserId int userId) {
        return personService.create(body, userId);
    }

    @PatchMapping("/{id}")
    PersonResponses.Detail update(
            @PathVariable int id, @Valid @RequestBody PersonRequests.Save body, @CurrentUserId int userId) {
        return personService.update(id, body, userId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable int id, @CurrentUserId int userId) {
        personService.delete(id, userId);
    }
}
