package com.cs7.hcm.people.person;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.PageQuery;
import java.time.LocalDate;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PersonServiceTest {

    private static final int ACTOR = 7;
    private static final LocalDate BORN = LocalDate.of(1990, 5, 1);

    @Mock PersonRepository people;
    @InjectMocks PersonService service;

    private final Person person = new Person("Петренко", "Іван", "Олексійович", BORN, 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(person, "id", 5);
        given(people.findById(5)).willReturn(Optional.of(person));
        given(people.save(any())).willAnswer(call -> {
            ReflectionTestUtils.setField(call.<Person>getArgument(0), "id", 6);
            return call.getArgument(0);
        });
    }

    private static void assertNotFound(ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(AppException.class, e -> {
            assertThat(e.status()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(e.code()).isEqualTo(ErrorCode.PERSON_NOT_FOUND);
        });
    }

    @Test
    void listUsesZeroBasedPagesInTheGivenOrderAndWrapsTheSearchTerm() {
        Sort sort = Sort.by("surname");
        PageRequest second = PageRequest.of(1, 10, sort);
        given(people.findAll(second)).willReturn(new PageImpl<>(List.of(person), second, 11));
        given(people.search("%ів%", second)).willReturn(new PageImpl<>(List.of(), second, 0));

        assertThat(service.list(new PageQuery(2, 10, null), sort)).isEqualTo(new PersonResponses.PageOf(
                List.of(new PersonResponses.Summary(5, "Петренко", "Іван", "Олексійович", BORN)), 11, 2, 10));
        assertThat(service.list(new PageQuery(2, 10, "ів"), sort).data()).isEmpty();
    }

    @Test
    void createStoresThePersonAndItsAuthor() {
        var created = service.create(new PersonRequests.Save("Шевчук", "Олена", null, null), ACTOR);

        assertThat(created.id()).isEqualTo(6);
        assertThat(created.surname()).isEqualTo("Шевчук");
        assertThat(created.name()).isEqualTo("Олена");
        assertThat(created.patronymic()).isNull();
        assertThat(created.birthDate()).isNull();
        assertThat(created.createdBy()).isEqualTo(ACTOR);
        assertThat(created.updatedBy()).isEqualTo(ACTOR);
        assertThat(created.updatedAt()).isEqualTo(created.createdAt());
    }

    @Test
    void updateReplacesEverythingIncludingClearedFields() {
        var updated = service.update(5, new PersonRequests.Save("Шевчук", "Олена", null, null), ACTOR);

        assertThat(updated).isEqualTo(service.findById(5));
        assertThat(updated.surname()).isEqualTo("Шевчук");
        assertThat(updated.name()).isEqualTo("Олена");
        assertThat(updated.patronymic()).isNull();
        assertThat(updated.birthDate()).isNull();
        assertThat(updated.createdBy()).isEqualTo(1);
        assertThat(updated.updatedBy()).isEqualTo(ACTOR);
    }

    @Test
    void deletesThePerson() {
        service.delete(5, ACTOR);
        verify(people).delete(person);
    }

    @Test
    void aPersonWithRelatedRecordsCannotBeDeleted() {
        willThrow(new DataIntegrityViolationException("fk")).given(people).flush();
        assertThatThrownBy(() -> service.delete(5, ACTOR)).isInstanceOfSatisfying(AppException.class, e -> {
            assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(e.code()).isEqualTo(ErrorCode.PERSON_IN_USE);
        });
    }

    @Test
    void unknownPeopleAre404() {
        assertNotFound(() -> service.findById(9));
        assertNotFound(() -> service.get(9));
        assertNotFound(() -> service.update(9, new PersonRequests.Save("x", "y", null, null), ACTOR));
        assertNotFound(() -> service.delete(9, ACTOR));
        verify(people, never()).delete(any());
    }
}
