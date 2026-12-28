# Sample files for the department import

All departments are made up. The results below are for a database without other departments. Import `1-new.csv` first: `2-all-cases.csv` repeats some of it.

| File | Expected |
|---|---|
| `1-new.csv` | 4 new, 3 of them with a short name |
| `2-all-cases.csv` | 2 new, 3 existing, 1 repeated in the file, 1 invalid; an extra column and a row without a name are ignored |
| `3-no-header.csv` | rejected: the first row does not name the columns |
| `4-40-departments.csv` | 40 new; for sorting and choosing a department when hiring |
