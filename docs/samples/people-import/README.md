# Sample files for the people import

All people are made up. The results below are for a database without other people. Import `1-new.csv` first: `2-all-cases.csv` conflicts with it.

| File | Expected |
|---|---|
| `1-new.csv` | 12 new |
| `2-all-cases.csv` | 3 new, 4 conflicts, 1 repeated in the file, 2 unchanged, 5 invalid |
| `3-excel-windows-1251.csv` | 3 new; Excel encoding, other column order, an extra column that is ignored |
| `4-comma-english-headers.csv` | 2 new; commas, English headers, a quoted comma, `yyyy-MM-dd` dates |
| `5-no-header.csv` | rejected: the first row does not name the columns |
| `6-300-people.csv` | 300 new; for paging, search and sorting |
