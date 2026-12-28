import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import type { Observable } from 'rxjs';
import type { ConfirmRow, ImportPreview, ImportResult } from './position-import.types';

// HTTP access to /api/v1/positions/import.
@Injectable({ providedIn: 'root' })
export class PositionImportService {
  private readonly http = inject(HttpClient);

  // Only reads the file; nothing is saved until `confirm`.
  preview(file: File): Observable<ImportPreview> {
    const body = new FormData();
    body.set('file', file);
    return this.http.post<ImportPreview>('/api/v1/positions/import/preview', body);
  }

  confirm(rows: ConfirmRow[]): Observable<ImportResult> {
    return this.http.post<ImportResult>('/api/v1/positions/import', { rows });
  }
}
