import { vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { HttpTestingController, type TestRequest } from '@angular/common/http/testing';
import type { HttpRequest } from '@angular/common/http';
import { waitFor } from '@testing-library/angular';
import { AuthService } from '@/shared/auth.service';

export function makeToken(payload: object): string {
  const encode = (v: object) => btoa(JSON.stringify(v)).replace(/=+$/, '').replace(/\+/g, '-').replace(/\//g, '_');
  return `${encode({ alg: 'none' })}.${encode(payload)}.sig`;
}

// Like the server's tokens, carries the account id as the `sub` string.
export function signIn({ id, ...claims }: { id?: number; login?: string; mustChangePassword?: boolean }) {
  const payload = id === undefined ? claims : { sub: String(id), ...claims };
  window.localStorage.setItem('accessToken', makeToken(payload));
  window.localStorage.setItem('refreshToken', 'refresh-1');
}

// For render()'s `configureTestBed`: gives the signed-in user these permissions, as authGuard would.
export function withPermissions(permissions: string[]) {
  return () => TestBed.inject(AuthService).permissions.set(permissions);
}

// userEvent.setup() installs its own Clipboard API, so call this after setup() or the stub gets overwritten.
export function stubClipboard() {
  const writeText = vi.fn().mockResolvedValue(undefined);
  Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
  return { writeText };
}


type RequestMatch = string | { method?: string; url?: string } | ((req: HttpRequest<unknown>) => boolean);

// Waits for exactly one matching HTTP request (resources issue theirs after a change-detection pass).
export async function expectRequest(match: RequestMatch): Promise<TestRequest> {
  const http = TestBed.inject(HttpTestingController);
  return waitFor(() => http.expectOne(match));
}

export function errorResponse(status: number, error?: string) {
  return [error === undefined ? null : { error }, { status, statusText: 'Error' }] as const;
}
