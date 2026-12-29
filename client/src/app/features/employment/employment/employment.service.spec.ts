import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EmploymentService } from './employment.service';

const body = { positions: [{ position_id: 3, department_id: null, fte: 100, start_date: '2026-01-01', end_date: null }] };

function setup() {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
  return { service: TestBed.inject(EmploymentService), http: TestBed.inject(HttpTestingController) };
}

describe('EmploymentService', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('lists employments with filters, and those of one person', () => {
    const { service, http } = setup();
    const query = { page: 2, limit: 20, status: 'ended', sort: 'position', order: 'desc' } as const;
    service.list({ ...query, search: '' }).subscribe();
    service.list({ ...query, search: 'iv' }).subscribe();
    service.listByPerson(5).subscribe();
    const url = '/api/v1/employments?page=2&limit=20&status=ended&sort=position&order=desc';
    http.expectOne(url);
    http.expectOne(`${url}&search=iv`);
    http.expectOne('/api/v1/people/5/employments');
  });

  it('bumps `changed` only after a change succeeds', () => {
    const { service, http } = setup();
    service.create(5, body).subscribe();
    const create = http.expectOne({ method: 'POST', url: '/api/v1/people/5/employments' });
    expect(create.request.body).toEqual(body);
    create.flush({});
    service.update(10, body).subscribe();
    http.expectOne({ method: 'PATCH', url: '/api/v1/employments/10' }).flush({});
    service.delete(10).subscribe();
    http.expectOne({ method: 'DELETE', url: '/api/v1/employments/10' }).flush(null);
    expect(service.changed()).toBe(3);

    service.delete(10).subscribe({ error: () => undefined });
    http.expectOne('/api/v1/employments/10').flush(null, { status: 404, statusText: 'Error' });
    expect(service.changed()).toBe(3);
  });
});
