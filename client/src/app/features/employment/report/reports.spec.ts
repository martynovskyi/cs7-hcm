import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { vi } from 'vitest';
import { expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { Reports } from './reports';

const URL_PATH = '/api/v1/reports/vacation-balances';

async function renderReports(permissions = ['employment:read', 'absence:read']) {
  signIn({ id: 1, login: 'test-user' });
  await render(Reports, {
    providers: [provideHttpClient(), provideHttpClientTesting()],
    configureTestBed: withPermissions(permissions),
  });
}

describe('Reports', () => {
  afterEach(() => vi.restoreAllMocks());

  it('downloads the vacation balances as a PDF file', async () => {
    // jsdom has no object URLs.
    const createObjectURL = vi.fn().mockReturnValue('blob:report');
    const revokeObjectURL = vi.fn();
    Object.assign(URL, { createObjectURL, revokeObjectURL });
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockReturnValue();
    await renderReports();

    await userEvent.click(screen.getByRole('button', { name: 'Завантажити PDF' }));
    expect(await screen.findByRole('button', { name: 'Формування…' })).toBeDisabled();
    const file = new Blob(['%PDF'], { type: 'application/pdf' });
    (await expectRequest(URL_PATH)).flush(file);

    expect(await screen.findByRole('button', { name: 'Завантажити PDF' })).toBeEnabled();
    expect(createObjectURL).toHaveBeenCalledWith(file);
    const link = click.mock.contexts[0] as HTMLAnchorElement;
    expect(link.href).toBe('blob:report');
    expect(link.download).toMatch(/^Залишки відпусток \d{2}\.\d{2}\.\d{4}\.pdf$/);
    await vi.waitFor(() => expect(revokeObjectURL).toHaveBeenCalledWith('blob:report'));
  });

  it('shows an error and allows another try', async () => {
    await renderReports();
    await userEvent.click(screen.getByRole('button', { name: 'Завантажити PDF' }));
    (await expectRequest(URL_PATH)).flush(new Blob(['{}']), { status: 500, statusText: 'Error' });

    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося сформувати звіт');
    expect(screen.getByRole('button', { name: 'Завантажити PDF' })).toBeEnabled();
  });

  it.each([['employment:read'], ['absence:read']])('needs more than %s', async (permission) => {
    await renderReports([permission]);
    expect(screen.getByRole('button', { name: 'Завантажити PDF' })).toBeDisabled();
  });
});
