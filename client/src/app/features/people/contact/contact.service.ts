import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { type Observable, tap } from 'rxjs';
import type { Contact, SaveContactBody } from './contact.types';

// HTTP access to contacts of people. `changed` ticks after any change so the page can reload.
@Injectable({ providedIn: 'root' })
export class ContactService {
  private readonly http = inject(HttpClient);
  private readonly changedCounter = signal(0);
  readonly changed = this.changedCounter.asReadonly();

  list(personId: number): Observable<Contact[]> {
    return this.http.get<Contact[]>(`/api/v1/people/${personId}/contacts`);
  }

  create(personId: number, body: SaveContactBody): Observable<unknown> {
    return this.notify(this.http.post(`/api/v1/people/${personId}/contacts`, body));
  }

  update(id: number, body: SaveContactBody): Observable<unknown> {
    return this.notify(this.http.patch(`/api/v1/contacts/${id}`, body));
  }

  delete(id: number): Observable<unknown> {
    return this.notify(this.http.delete(`/api/v1/contacts/${id}`));
  }

  private notify(request: Observable<unknown>): Observable<unknown> {
    return request.pipe(tap(() => this.changedCounter.update((n) => n + 1)));
  }
}
