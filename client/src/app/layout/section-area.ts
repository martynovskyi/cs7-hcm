import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { MatListItem, MatListItemIcon, MatListSubheaderCssMatStyler, MatNavList } from '@angular/material/list';
import { MatTooltip } from '@angular/material/tooltip';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '@/shared/auth.service';
import type { SectionGroup } from './sections';

const COLLAPSED_KEY = 'sideMenuCollapsed';

// An area with a side menu, such as settings: its sections in groups and the chosen one. The menu stands at
// the edge of the screen and can be collapsed to icons. The inputs come from the route data, which also needs
// `fullWidth: true` for the shell to give the area the whole width.
@Component({
  selector: 'app-section-area',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatNavList,
    MatListItem,
    MatListItemIcon,
    MatListSubheaderCssMatStyler,
    MatIcon,
    MatIconButton,
    MatTooltip,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './section-area.html',
  styleUrl: './section-area.scss',
})
export class SectionArea {
  readonly heading = input.required<string>();
  readonly groups = input.required<SectionGroup[]>();

  private readonly auth = inject(AuthService);
  // Remembered in this browser.
  protected readonly collapsed = signal(localStorage.getItem(COLLAPSED_KEY) === 'true');
  protected readonly visibleGroups = computed(() =>
    this.groups()
      .map((group) => ({ ...group, sections: group.sections.filter((s) => this.auth.hasPermission(s.permission)) }))
      .filter((group) => group.sections.length > 0),
  );

  protected toggleMenu(): void {
    this.collapsed.update((collapsed) => !collapsed);
    localStorage.setItem(COLLAPSED_KEY, String(this.collapsed()));
  }
}
