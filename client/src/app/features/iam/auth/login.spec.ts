import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, makeToken } from '../../../../test/helpers';
import { AuthService } from '@/shared/auth.service';
import { Login } from './login';

async function renderLogin(returnUrl?: string) {
  await render(Login, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    inputs: returnUrl ? { returnUrl } : {},
  });
  const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  return { navigate, user: userEvent.setup() };
}

async function submit(user: ReturnType<typeof userEvent.setup>) {
  await user.type(screen.getByLabelText(/Логін/), 'admin');
  await user.type(screen.getByLabelText(/Пароль/), 'secret');
  await user.click(screen.getByRole('button', { name: 'Увійти' }));
}

describe('Login', () => {
  it('signs in and goes home', async () => {
    const { navigate, user } = await renderLogin();
    await submit(user);

    const req = await expectRequest('/api/v1/auth/login');
    expect(req.request.body).toEqual({ login: 'admin', password: 'secret' });
    req.flush({ accessToken: makeToken({ login: 'admin' }), refreshToken: 'r' });

    expect(TestBed.inject(AuthService).user()?.login).toBe('admin');
    expect(navigate).toHaveBeenCalledWith('/');
  });

  it('returns to the page the guard bounced from', async () => {
    const { navigate, user } = await renderLogin('/accounts/5');
    await submit(user);
    (await expectRequest('/api/v1/auth/login')).flush({ accessToken: makeToken({}), refreshToken: 'r' });
    expect(navigate).toHaveBeenCalledWith('/accounts/5');
  });

  it('ignores an off-site returnUrl', async () => {
    const { navigate, user } = await renderLogin('//evil.example');
    await submit(user);
    (await expectRequest('/api/v1/auth/login')).flush({ accessToken: makeToken({}), refreshToken: 'r' });
    expect(navigate).toHaveBeenCalledWith('/');
  });

  it("shows the server's error", async () => {
    const { navigate, user } = await renderLogin();
    await submit(user);
    expect(screen.getByRole('button', { name: 'Вхід…' })).toBeDisabled();
    (await expectRequest('/api/v1/auth/login')).flush(...errorResponse(401, 'Невірний логін або пароль'));

    expect(await screen.findByRole('alert')).toHaveTextContent('Невірний логін або пароль');
    expect(navigate).not.toHaveBeenCalled();
  });

  it('reports a network error', async () => {
    const { user } = await renderLogin();
    await submit(user);
    (await expectRequest('/api/v1/auth/login')).error(new ProgressEvent('error'), { status: 0 });
    expect(await screen.findByRole('alert')).toHaveTextContent('Помилка мережі — чи запущений сервер?');
  });
});
