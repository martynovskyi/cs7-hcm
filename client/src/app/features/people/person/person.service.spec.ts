import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PersonService } from './person.service';
import { fullName } from './person.types';

const body = { surname: 'Петренко', name: 'Іван', patronymic: null, birth_date: null };

function setup() {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
  return { service: TestBed.inject(PersonService), http: TestBed.inject(HttpTestingController) };
}

describe('PersonService', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('lists people with paging and optional search, and fetches one', () => {
    const { service, http } = setup();
    service.list({ page: 2, limit: 20, search: '', sort: 'full_name', order: 'asc' }).subscribe();
    service.list({ page: 1, limit: 10, search: 'iv', sort: 'birth_date', order: 'desc' }).subscribe();
    service.get(5).subscribe();
    http.expectOne('/api/v1/people?page=2&limit=20&sort=full_name&order=asc');
    http.expectOne('/api/v1/people?page=1&limit=10&sort=birth_date&order=desc&search=iv');
    http.expectOne({ method: 'GET', url: '/api/v1/people/5' });
  });

  it('bumps `changed` after create, update and delete succeed', () => {
    const { service, http } = setup();
    service.create(body).subscribe();
    const create = http.expectOne({ method: 'POST', url: '/api/v1/people' });
    expect(create.request.body).toEqual(body);
    expect(service.changed()).toBe(0);
    create.flush({});
    expect(service.changed()).toBe(1);

    service.update(5, body).subscribe();
    http.expectOne({ method: 'PATCH', url: '/api/v1/people/5' }).flush({});
    service.delete(5).subscribe();
    http.expectOne({ method: 'DELETE', url: '/api/v1/people/5' }).flush(null);
    expect(service.changed()).toBe(3);
  });

  it('does not bump `changed` when a save fails', () => {
    const { service, http } = setup();
    service.update(5, body).subscribe({ error: () => undefined });
    http.expectOne('/api/v1/people/5').flush(null, { status: 400, statusText: 'Bad' });
    expect(service.changed()).toBe(0);
  });
});

describe('fullName', () => {
  it('puts the surname first and skips a missing patronymic', () => {
    expect(fullName(body)).toBe('Петренко Іван');
    expect(fullName({ ...body, patronymic: 'Олексійович' })).toBe('Петренко Іван Олексійович');
  });
});
