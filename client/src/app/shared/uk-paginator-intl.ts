import { Injectable } from '@angular/core';
import { MatPaginatorIntl } from '@angular/material/paginator';

@Injectable()
export class UkPaginatorIntl extends MatPaginatorIntl {
  override itemsPerPageLabel = 'Рядків на сторінці:';
  override nextPageLabel = 'Наступна сторінка';
  override previousPageLabel = 'Попередня сторінка';
  override firstPageLabel = 'Перша сторінка';
  override lastPageLabel = 'Остання сторінка';

  override getRangeLabel = (page: number, pageSize: number, length: number): string => {
    if (length === 0) return `0 з ${length}`;
    const from = page * pageSize + 1;
    const to = Math.min((page + 1) * pageSize, length);
    return `${from}–${to} з ${length}`;
  };
}
