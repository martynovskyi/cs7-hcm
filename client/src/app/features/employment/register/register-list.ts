import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatButtonToggle, MatButtonToggleGroup } from '@angular/material/button-toggle';
import { MatFormField, MatPrefix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatMenu, MatMenuContent, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { groupByLetter, matchesSearch, type RegisterEntry } from './register';

// Texts that depend on what is listed.
export interface RegisterWords {
  searchPlaceholder: string;
  inactive: string;
  activate: string;
  deactivate: string;
  empty: string;
  noneWithStatus: string;
}

type Filter = RegisterEntry['status'] | 'all';

// Alphabetical index of names, used by the positions and departments pages. Starts with the active ones.
@Component({
  selector: 'app-register-list',
  imports: [
    MatButton,
    MatIconButton,
    MatButtonToggle,
    MatButtonToggleGroup,
    MatFormField,
    MatPrefix,
    MatIcon,
    MatInput,
    MatMenu,
    MatMenuContent,
    MatMenuItem,
    MatMenuTrigger,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './register-list.html',
  styleUrl: './register-list.scss',
})
export class RegisterList<T extends RegisterEntry> {
  readonly entries = input.required<T[]>();
  readonly words = input.required<RegisterWords>();
  // What to do when there are no entries at all.
  readonly emptyHint = input('');
  readonly canUpdate = input(false);
  readonly canDelete = input(false);
  // While a status is being saved.
  readonly busy = input(false);

  readonly edited = output<T>();
  readonly statusToggled = output<T>();
  readonly deleted = output<T>();

  protected readonly search = signal('');
  protected readonly filter = signal<Filter>('active');

  private readonly found = computed(() => this.entries().filter((e) => matchesSearch(e, this.search())));
  // The numbers follow the search, so they also tell when a match has another status.
  protected readonly filters = computed(() => {
    const active = this.found().filter((e) => e.status === 'active').length;
    const total = this.found().length;
    return [
      { value: 'active', label: 'Активні', count: active },
      { value: 'inactive', label: 'Неактивні', count: total - active },
      { value: 'all', label: 'Усі', count: total },
    ];
  });
  protected readonly groups = computed(() =>
    groupByLetter(this.found().filter((e) => this.filter() === 'all' || e.status === this.filter())),
  );
}
