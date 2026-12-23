import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { vi } from 'vitest';

// Providers for rendering a dialog component directly, outside MatDialog.
export function dialogProviders(data: unknown = {}) {
  const dialogRef = { close: vi.fn(), disableClose: false };
  return {
    dialogRef,
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      { provide: MAT_DIALOG_DATA, useValue: data },
      { provide: MatDialogRef, useValue: dialogRef },
    ],
  };
}
