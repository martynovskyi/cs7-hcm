import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import type { Observable } from 'rxjs';

// HTTP access to reports, which come as PDF files.
@Injectable({ providedIn: 'root' })
export class ReportService {
  private readonly http = inject(HttpClient);

  vacationBalances(): Observable<Blob> {
    return this.http.get('/api/v1/reports/vacation-balances', { responseType: 'blob' });
  }
}
