# Contributing

Thanks for helping! For anything larger than a small fix, open an issue first so we can agree on the approach. Report security problems privately, see [SECURITY.md](SECURITY.md).

## Setup

See [README.md](README.md) for the database and development servers. The architecture and code conventions are in [CLAUDE.md](CLAUDE.md); they apply to people as much as to AI tools.

## Before opening a pull request

- Add tests for new behaviour, and a regression test for a bug fix.
- Run `.\test-all.ps1` and, in `client/`, `npm run lint`.
- Text shown in the interface is in Ukrainian. Code, comments and docs are in English.
- Change the schema only with a new migration (`.\migrate.ps1 create <name>`); never edit a released one.
- Update the docs when setup, settings or behaviour change.
- Do not include secrets, real personal data or internal addresses, also not in screenshots or logs.
- Contributions are licensed under the [Apache License 2.0](LICENSE), like the rest of the project.
- Contribute only code you have the right to share, and mention the source and license of anything copied.
