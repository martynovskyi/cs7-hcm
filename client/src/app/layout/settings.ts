import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { MatIcon } from '@angular/material/icon';
import { MatListItem, MatListItemIcon, MatListSubheaderCssMatStyler, MatNavList } from '@angular/material/list';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '@/shared/auth.service';
import { SETTINGS_GROUPS } from './settings-sections';

// Settings screen: the sections in groups and the chosen one.
@Component({
  selector: 'app-settings',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatNavList,
    MatListItem,
    MatListItemIcon,
    MatListSubheaderCssMatStyler,
    MatIcon,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './settings.html',
  styleUrl: './settings.scss',
})
export class Settings {
  private readonly auth = inject(AuthService);
  protected readonly groups = computed(() =>
    SETTINGS_GROUPS.map((group) => ({
      ...group,
      sections: group.sections.filter((s) => this.auth.hasPermission(s.permission)),
    })).filter((group) => group.sections.length > 0),
  );
}
