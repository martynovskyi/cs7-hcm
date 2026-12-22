import { UkPaginatorIntl } from './uk-paginator-intl';

describe('UkPaginatorIntl', () => {
  const intl = new UkPaginatorIntl();

  it('formats the range in Ukrainian', () => {
    expect(intl.getRangeLabel(0, 20, 45)).toBe('1–20 з 45');
    expect(intl.getRangeLabel(2, 20, 45)).toBe('41–45 з 45');
    expect(intl.getRangeLabel(0, 20, 0)).toBe('0 з 0');
  });

  it('uses the Ukrainian page-size label', () => {
    expect(intl.itemsPerPageLabel).toBe('Рядків на сторінці:');
  });
});
