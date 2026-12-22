import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AccountService } from './account.service';

function setup() {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
  return { service: TestBed.inject(AccountService), http: TestBed.inject(HttpTestingController) };
}

describe('AccountService', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('lists accounts with paging and optional search', () => {
    const { service, http } = setup();
    service.list({ page: 2, limit: 20, search: '' }).subscribe();
    service.list({ page: 1, limit: 10, search: 'iv' }).subscribe();
    http.expectOne('/api/v1/accounts?page=2&limit=20');
    http.expectOne('/api/v1/accounts?page=1&limit=10&search=iv');
  });

  it('fetches one account or the current user', () => {
    const { service, http } = setup();
    service.get(5).subscribe();
    service.getMe().subscribe();
    http.expectOne({ method: 'GET', url: '/api/v1/accounts/5' });
    http.expectOne({ method: 'GET', url: '/api/v1/accounts/me' });
  });

  it('bumps `changed` after create and update succeed', () => {
    const { service, http } = setup();
    expect(service.changed()).toBe(0);

    service.create({ login: 'new-user', password: 'pass1234' }).subscribe();
    const create = http.expectOne({ method: 'POST', url: '/api/v1/accounts' });
    expect(create.request.body).toEqual({ login: 'new-user', password: 'pass1234' });
    expect(service.changed()).toBe(0);
    create.flush({});
    expect(service.changed()).toBe(1);

    service.update(5, { name: 'Іван' }).subscribe();
    http.expectOne({ method: 'PATCH', url: '/api/v1/accounts/5' }).flush({});
    service.updateMe({ surname: 'Петренко' }).subscribe();
    http.expectOne({ method: 'PATCH', url: '/api/v1/accounts/me' }).flush({});
    expect(service.changed()).toBe(3);
  });

  it('does not bump `changed` when a save fails', () => {
    const { service, http } = setup();
    service.update(5, {}).subscribe({ error: () => undefined });
    http.expectOne('/api/v1/accounts/5').flush(null, { status: 400, statusText: 'Bad' });
    expect(service.changed()).toBe(0);
  });

  it('sends status, password, roles requests', () => {
    const { service, http } = setup();
    service.setStatus(5, 'disabled').subscribe();
    service.resetPassword(5, 'newpass1').subscribe();
    service.changeMyPassword('old', 'newpass1').subscribe();
    service.setRoles(5, [1, 2]).subscribe();
    service.listRoles().subscribe();

    expect(http.expectOne('/api/v1/accounts/5/status').request.body).toEqual({ status: 'disabled' });
    expect(http.expectOne('/api/v1/accounts/5/password').request.body).toEqual({ password: 'newpass1' });
    expect(http.expectOne('/api/v1/accounts/me/password').request.body).toEqual({ currentPassword: 'old', password: 'newpass1' });
    expect(http.expectOne('/api/v1/accounts/5/roles').request.body).toEqual({ roleIds: [1, 2] });
    http.expectOne({ method: 'GET', url: '/api/v1/roles' });
  });
});
