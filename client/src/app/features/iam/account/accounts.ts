import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormField, MatPrefix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatPaginator, type PageEvent } from '@angular/material/paginator';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { StatusChip } from '@/shared/status-chip';
import { AccountFormDialog, type AccountFormDialogData } from './account-form-dialog';
import { AccountService } from './account.service';
import type { Account } from './account.types';

const SEARCH_DEBOUNCE_MS = 300;

// Settings section with the list of accounts.
@Component({
  selector: 'app-accounts',
  imports: [
    MatTableModule,
    MatPaginator,
    MatFormField,
    MatPrefix,
    MatInput,
    MatIcon,
    MatButton,
    MatIconButton,
    MatProgressSpinner,
    Alert,
    StatusChip,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './accounts.html',
  styleUrl: './accounts.scss',
})
export class Accounts {
  private readonly accounts = inject(AccountService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private searchTimer: ReturnType<typeof setTimeout> | undefined;

  protected readonly columns = ['id', 'login', 'email', 'name', 'surname', 'status', 'actions'];
  protected readonly canCreate = computed(() => this.auth.hasPermission('account:create'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('account:update'));
  protected readonly pageIndex = signal(0);
  protected readonly pageSize = signal(20);
  protected readonly searchInput = signal('');
  private readonly search = signal('');

  // Reloads whenever paging/search changes or any account is created/updated elsewhere.
  protected readonly list = rxResource({
    params: () => ({
      page: this.pageIndex() + 1,
      limit: this.pageSize(),
      search: this.search(),
      version: this.accounts.changed(),
    }),
    stream: ({ params }) => this.accounts.list(params),
  });
  protected readonly rows = computed<Account[]>(() => (this.list.hasValue() ? this.list.value().data : []));
  protected readonly total = computed(() => (this.list.hasValue() ? this.list.value().total : 0));

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.searchTimer));
  }

  protected onSearchInput(value: string): void {
    this.searchInput.set(value);
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.search.set(value);
      this.pageIndex.set(0);
    }, SEARCH_DEBOUNCE_MS);
  }

  protected onPage(event: PageEvent): void {
    if (event.pageSize !== this.pageSize()) {
      this.pageSize.set(event.pageSize);
      this.pageIndex.set(0);
    } else {
      this.pageIndex.set(event.pageIndex);
    }
  }

  protected open(account: Account): void {
    void this.router.navigate(['/settings/iam/accounts', account.id]);
  }

  protected create(): void {
    this.dialog.open<AccountFormDialog, AccountFormDialogData>(AccountFormDialog, { ...FORM_DIALOG, data: {} });
  }

  protected edit(account: Account, event: Event): void {
    event.stopPropagation();
    this.dialog.open<AccountFormDialog, AccountFormDialogData>(AccountFormDialog, { ...FORM_DIALOG, data: { account } });
  }
}
