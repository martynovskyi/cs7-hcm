package com.cs7.hcm.people.contact;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.people.person.PersonService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contacts of a person and, as a backup, of their relatives. */
@Service
@Transactional
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);

    private final ContactRepository contacts;
    private final PersonService people;

    ContactService(ContactRepository contacts, PersonService people) {
        this.contacts = contacts;
        this.people = people;
    }

    @Transactional(readOnly = true)
    List<ContactResponses.Summary> list(int personId) {
        people.get(personId);
        return contacts.findAllByPersonIdOrderByIsPrimaryDescIdAsc(personId).stream()
                .map(ContactResponses.Summary::of)
                .toList();
    }

    ContactResponses.Summary create(int personId, ContactRequests.Save input, int createdBy) {
        PersonContact contact = new PersonContact(people.get(personId), createdBy);
        change(contact, input, createdBy);
        contacts.save(contact);
        logChange("Contact created", contact.getId(), createdBy);
        return ContactResponses.Summary.of(contact);
    }

    ContactResponses.Summary update(int id, ContactRequests.Save input, int updatedBy) {
        PersonContact contact = require(id);
        change(contact, input, updatedBy);
        logChange("Contact updated", id, updatedBy);
        return ContactResponses.Summary.of(contact);
    }

    void delete(int id, int deletedBy) {
        contacts.delete(require(id));
        logChange("Contact deleted", id, deletedBy);
    }

    private void change(PersonContact contact, ContactRequests.Save input, int changedBy) {
        ContactType type = ContactType.of(input.type());
        if (input.kinship() != null && input.relativeName() == null) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.CONTACT_RELATIVE_NAME_REQUIRED);
        }
        String value = ContactValue.normalize(type, input.value());
        if (input.isPrimary()) unsetOtherPrimary(contact, type, input.relativeName() != null, changedBy);
        contact.change(
                input.relativeName(), input.kinship(), type, value, input.note(), input.isPrimary(), changedBy);
    }

    // Own contacts and those of relatives each have one primary contact per type.
    private void unsetOtherPrimary(PersonContact contact, ContactType type, boolean ofRelative, int changedBy) {
        contacts.findAllByPersonIdOrderByIsPrimaryDescIdAsc(contact.getPerson().getId()).stream()
                .filter(other -> other.isPrimary() && !other.getId().equals(contact.getId()))
                .filter(other -> other.getType() == type && other.isOfRelative() == ofRelative)
                .forEach(other -> other.unsetPrimary(changedBy));
        // Before the new one is saved: the database never allows two.
        contacts.flush();
    }

    private PersonContact require(int id) {
        return contacts.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.CONTACT_NOT_FOUND));
    }

    // Only ids: contacts are personal data and stay out of the log.
    private static void logChange(String message, int contactId, int changedBy) {
        log.atInfo().addKeyValue("contactId", contactId).addKeyValue("changedBy", changedBy).log(message);
    }
}
