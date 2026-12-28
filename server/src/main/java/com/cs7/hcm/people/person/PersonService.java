package com.cs7.hcm.people.person;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.PageQuery;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PersonService {

    private static final Logger log = LoggerFactory.getLogger(PersonService.class);

    private final PersonRepository people;

    PersonService(PersonRepository people) {
        this.people = people;
    }

    @Transactional(readOnly = true)
    PersonResponses.PageOf list(PageQuery query, Sort sort) {
        PageRequest pageable = PageRequest.of(query.page() - 1, query.limit(), sort);
        Page<Person> found = query.search() == null
                ? people.findAll(pageable)
                : people.search("%" + query.search() + "%", pageable);
        return new PersonResponses.PageOf(
                found.map(PersonResponses.Summary::of).getContent(),
                found.getTotalElements(),
                query.page(),
                query.limit());
    }

    /** Everyone, for comparing with imported data. */
    @Transactional(readOnly = true)
    List<PersonResponses.Summary> listAll() {
        return people.findAll(Sort.by("id")).stream().map(PersonResponses.Summary::of).toList();
    }

    @Transactional(readOnly = true)
    PersonResponses.Detail findById(int id) {
        return PersonResponses.Detail.of(require(id));
    }

    /** For other domains, whose records refer to a person. */
    @Transactional(readOnly = true)
    public Person get(int id) {
        return require(id);
    }

    /** Namesakes are allowed, even with the same birth date: only a human can tell a duplicate. */
    PersonResponses.Detail create(PersonRequests.Save input, int createdBy) {
        Person person = people.save(
                new Person(input.surname(), input.name(), input.patronymic(), input.birthDate(), createdBy));
        logChange("Person created", person.getId(), createdBy);
        return PersonResponses.Detail.of(person);
    }

    PersonResponses.Detail update(int id, PersonRequests.Save input, int updatedBy) {
        Person person = require(id);
        person.change(input.surname(), input.name(), input.patronymic(), input.birthDate(), updatedBy);
        logChange("Person updated", id, updatedBy);
        return PersonResponses.Detail.of(person);
    }

    void delete(int id, int deletedBy) {
        people.delete(require(id));
        try {
            people.flush();
        } catch (DataIntegrityViolationException e) {
            // Another domain, such as employment, still has records about the person.
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.PERSON_IN_USE);
        }
        logChange("Person deleted", id, deletedBy);
    }

    // Only ids: names and birth dates are personal data and stay out of the log.
    private static void logChange(String message, int personId, int changedBy) {
        log.atInfo().addKeyValue("personId", personId).addKeyValue("changedBy", changedBy).log(message);
    }

    private Person require(int id) {
        return people.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.PERSON_NOT_FOUND));
    }
}
