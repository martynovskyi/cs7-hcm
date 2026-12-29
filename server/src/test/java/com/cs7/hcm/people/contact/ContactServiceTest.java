package com.cs7.hcm.people.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.people.person.Person;
import com.cs7.hcm.people.person.PersonService;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ContactServiceTest {

    private static final int ACTOR = 7;

    @Mock ContactRepository contacts;
    @Mock PersonService people;
    @InjectMocks ContactService service;

    private final Person person = mock(Person.class);
    private PersonContact phone;
    private PersonContact email;
    private PersonContact motherPhone;

    @BeforeEach
    void setUp() {
        given(person.getId()).willReturn(5);
        given(people.get(5)).willReturn(person);
        given(people.get(9)).willThrow(new AppException(HttpStatus.NOT_FOUND, ErrorCode.PERSON_NOT_FOUND));
        phone = existing(1, null, ContactType.PHONE, "+380440000001");
        email = existing(2, null, ContactType.EMAIL, "ivan@example.com");
        motherPhone = existing(3, "Марія", ContactType.PHONE, "+380440000003");
        given(contacts.findAllByPersonIdOrderByIsPrimaryDescIdAsc(5)).willReturn(List.of(phone, email, motherPhone));
        given(contacts.save(any())).willAnswer(call -> {
            ReflectionTestUtils.setField(call.<PersonContact>getArgument(0), "id", 4);
            return call.getArgument(0);
        });
    }

    private PersonContact existing(int id, String relative, ContactType type, String value) {
        PersonContact contact = new PersonContact(person, 1);
        contact.change(relative, null, type, value, null, true, 1);
        ReflectionTestUtils.setField(contact, "id", id);
        given(contacts.findById(id)).willReturn(Optional.of(contact));
        return contact;
    }

    private static ContactRequests.Save input(String relative, String type, String value, boolean primary) {
        return new ContactRequests.Save(relative, null, type, value, null, primary);
    }

    private static void assertFails(ThrowingCallable call, HttpStatus status, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOfSatisfying(AppException.class, e -> {
            assertThat(e.status()).isEqualTo(status);
            assertThat(e.code()).isEqualTo(code);
        });
    }

    @Test
    void listsContactsOfThePerson() {
        assertThat(service.list(5)).extracting(ContactResponses.Summary::id).containsExactly(1, 2, 3);
    }

    @Test
    void createStoresEverythingAndTheAuthor() {
        var created = service.create(
                5, new ContactRequests.Save("Олена", "сестра", "messenger", "@olena", "Telegram", false), ACTOR);

        assertThat(created).isEqualTo(new ContactResponses.Summary(
                4, "Олена", "сестра", ContactType.MESSENGER, "@olena", "Telegram", false));
        verify(contacts).save(argThat(c ->
                c.getPerson() == person && c.getCreatedBy() == ACTOR && c.getUpdatedBy() == ACTOR));
    }

    @Test
    void aNewPrimaryContactReplacesOnlyTheOneOfItsTypeAndOwner() {
        service.create(5, input(null, "phone", "+380440000004", true), ACTOR);

        assertThat(phone.isPrimary()).isFalse();
        assertThat(phone.getUpdatedBy()).isEqualTo(ACTOR);
        assertThat(email.isPrimary()).isTrue();
        assertThat(motherPhone.isPrimary()).isTrue();
        // The unique index would reject the new one if the old one were still primary in the database.
        var order = inOrder(contacts);
        order.verify(contacts).flush();
        order.verify(contacts).save(any());
    }

    @Test
    void relativesShareOnePrimaryContactOfAType() {
        service.create(5, input("Олена", "phone", "+380440000004", true), ACTOR);

        assertThat(motherPhone.isPrimary()).isFalse();
        assertThat(phone.isPrimary()).isTrue();
    }

    @Test
    void aContactThatIsNotPrimaryLeavesOthersAlone() {
        service.create(5, input(null, "phone", "+380440000004", false), ACTOR);
        assertThat(phone.isPrimary()).isTrue();
    }

    @Test
    void updateReplacesEverythingAndKeepsItsOwnMark() {
        var updated = service.update(1, input(null, "phone", "044 000-00-09", true), ACTOR);

        assertThat(updated).isEqualTo(
                new ContactResponses.Summary(1, null, null, ContactType.PHONE, "+380440000009", null, true));
        assertThat(phone.getCreatedBy()).isEqualTo(1);
        assertThat(phone.getUpdatedBy()).isEqualTo(ACTOR);
    }

    @Test
    void deletesTheContact() {
        service.delete(1, ACTOR);
        verify(contacts).delete(phone);
    }

    @Test
    void storesTheValueInOneForm() {
        assertThat(service.create(5, input(null, "phone", "(044) 000-00-04", false), ACTOR).value())
                .isEqualTo("+380440000004");
    }

    @Test
    void aWrongValueChangesNothing() {
        assertFails(() -> service.create(5, input(null, "phone", "abc", true), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.CONTACT_PHONE_INVALID);
        assertFails(() -> service.update(2, input(null, "email", "ivan", false), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.CONTACT_EMAIL_INVALID);
        assertThat(phone.isPrimary()).isTrue();
        assertThat(email.getValue()).isEqualTo("ivan@example.com");
        verify(contacts, never()).save(any());
    }

    @Test
    void kinshipNeedsTheNameOfTheRelative() {
        assertFails(
                () -> service.create(5, new ContactRequests.Save(null, "мати", "other", "x", null, false), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.CONTACT_RELATIVE_NAME_REQUIRED);
    }

    @Test
    void unknownPeopleAndContactsAre404() {
        var input = input(null, "other", "x", false);
        assertFails(() -> service.list(9), HttpStatus.NOT_FOUND, ErrorCode.PERSON_NOT_FOUND);
        assertFails(() -> service.create(9, input, ACTOR), HttpStatus.NOT_FOUND, ErrorCode.PERSON_NOT_FOUND);
        assertFails(() -> service.update(8, input, ACTOR), HttpStatus.NOT_FOUND, ErrorCode.CONTACT_NOT_FOUND);
        assertFails(() -> service.delete(8, ACTOR), HttpStatus.NOT_FOUND, ErrorCode.CONTACT_NOT_FOUND);
    }
}
