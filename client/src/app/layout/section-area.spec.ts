import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { signIn, withPermissions } from '../../test/helpers';
import { SectionArea } from './section-area';
import { HR_GROUPS, SETTINGS_GROUPS, type SectionGroup } from './sections';

async function renderArea(permissions: string[], inputs: { heading: string; groups: SectionGroup[]; fullWidth?: boolean } = {
  heading: 'Налаштування',
  groups: SETTINGS_GROUPS,
}) {
  signIn({ id: 1, login: 'test-user' });
  return render(SectionArea, {
    inputs,
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    configureTestBed: withPermissions(permissions),
  });
}

describe('SectionArea', () => {
  it('links to the sections in their group', async () => {
    await renderArea(['account:read', 'role:read']);
    expect(screen.getByRole('heading', { name: 'Налаштування' })).toBeInTheDocument();
    const group = screen.getByRole('navigation', { name: 'Керування доступом' });
    expect(within(group).getByRole('link', { name: 'Користувачі' })).toHaveAttribute('href', '/settings/iam/accounts');
    expect(within(group).getByRole('link', { name: 'Ролі' })).toHaveAttribute('href', '/settings/iam/roles');
  });

  it('names a group without a label after the area', async () => {
    await renderArea(['employment:read', 'position:read'], { heading: 'Відділ кадрів', groups: HR_GROUPS });
    const menu = screen.getByRole('navigation', { name: 'Відділ кадрів' });
    expect(within(menu).getByRole('link', { name: 'Працівники' })).toHaveAttribute('href', '/hr/employees');
    expect(within(menu).getByRole('link', { name: 'Посади' })).toHaveAttribute('href', '/hr/positions');
    expect(screen.getAllByRole('heading')).toHaveLength(1);
  });

  it('collapses a full-width menu to icons and remembers it', async () => {
    const inputs = { heading: 'Відділ кадрів', groups: HR_GROUPS, fullWidth: true };
    const { fixture } = await renderArea(['employment:read'], inputs);
    await userEvent.click(screen.getByRole('button', { name: 'Згорнути меню', expanded: true }));
    expect(screen.getByRole('button', { name: 'Розгорнути меню', expanded: false })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Працівники' })).toBeInTheDocument();

    fixture.destroy();
    TestBed.resetTestingModule();
    await renderArea(['employment:read'], inputs);
    await userEvent.click(screen.getByRole('button', { name: 'Розгорнути меню' }));
    expect(screen.getByRole('button', { name: 'Згорнути меню' })).toBeInTheDocument();
  });

  it('cannot collapse the menu of an ordinary page', async () => {
    localStorage.setItem('sideMenuCollapsed', 'true');
    await renderArea(['role:read']);
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
  });

  it('hides sections the user may not open, and groups left empty', async () => {
    await renderArea(['role:read']);
    expect(screen.getAllByRole('link')).toHaveLength(1);
  });

  it('shows no groups without permissions', async () => {
    await renderArea([]);
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument();
  });
});
