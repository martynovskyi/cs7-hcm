import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { MatListItem, MatListItemIcon, MatListSubheaderCssMatStyler, MatNavList } from '@angular/material/list';
import { MatTooltip } from '@angular/material/tooltip';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '@/shared/auth.service';
import type { SectionGroup } from './sections';

const COLLAPSED_KEY = 'sideMenuCollapsed';

// An area with a side menu, such as settings: its sections in groups and the chosen one. The inputs come
// from the route data.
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
  // Puts the menu at the edge of the screen, where it can be collapsed to icons. The shell reads the same
  // route data to give the area the whole width.
  readonly fullWidth = input(false);

  private readonly auth = inject(AuthService);
  // Remembered in this browser.
  private readonly menuCollapsed = signal(localStorage.getItem(COLLAPSED_KEY) === 'true');
  protected readonly collapsed = computed(() => this.fullWidth() && this.menuCollapsed());
  protected readonly visibleGroups = computed(() =>
    this.groups()
      .map((group) => ({ ...group, sections: group.sections.filter((s) => this.auth.hasPermission(s.permission)) }))
      .filter((group) => group.sections.length > 0),
  );

  protected toggleMenu(): void {
    this.menuCollapsed.update((collapsed) => !collapsed);
    localStorage.setItem(COLLAPSED_KEY, String(this.menuCollapsed()));
  }
}
