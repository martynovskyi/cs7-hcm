# Security policy

## Supported versions

Only the latest release gets security fixes.

## Reporting a vulnerability

Please do not open a public issue or pull request. Use [private vulnerability reporting](https://github.com/martynovskyi/cs7-hcm/security/advisories/new) (Security tab, "Report a vulnerability") and include:

- the affected version or commit
- steps to reproduce, or a proof of concept
- what an attacker could achieve

Test only on your own install, and use made-up data. Once a fix is released, the report is published as an advisory and credits you, unless you prefer otherwise.

## Running it safely

See [Deployment](README.md#deployment): use HTTPS, unique secrets, and keep the database and port 8080 off public networks.
