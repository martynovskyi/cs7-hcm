import { DOCUMENT } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AuthService } from '@/shared/auth.service';
import { ReportService } from './report.service';

// Reports about employees (/hr/reports), downloaded as PDF files.
@Component({
  selector: 'app-reports',
  imports: [MatButton, MatIcon, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './reports.html',
  styleUrl: './reports.scss',
})
export class Reports {
  private readonly reports = inject(ReportService);
  private readonly auth = inject(AuthService);
  private readonly document = inject(DOCUMENT);

  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly canDownload = computed(
    () => this.auth.hasPermission('employment:read') && this.auth.hasPermission('absence:read'),
  );

  protected downloadVacationBalances(): void {
    this.error.set('');
    this.loading.set(true);
    this.reports.vacationBalances().subscribe({
      next: (file) => {
        this.loading.set(false);
        this.save(file, `Залишки відпусток ${new Date().toLocaleDateString('uk-UA')}.pdf`);
      },
      error: (err: unknown) => {
        this.loading.set(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося сформувати звіт'));
      },
    });
  }

  // A plain link to the file would not carry the access token.
  private save(file: Blob, name: string): void {
    const url = URL.createObjectURL(file);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = name;
    link.click();
    // Some browsers start the download only after this code has finished.
    setTimeout(() => URL.revokeObjectURL(url));
  }
}
