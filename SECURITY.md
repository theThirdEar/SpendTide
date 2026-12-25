# Security Policy

## Supported versions

SpendTide is an early, pre-release project. Security fixes are applied to the
latest commit on `main`; no versioned release is currently supported.

## Reporting a vulnerability

Please do **not** open a public issue for a security vulnerability.

Use one of these private channels:

1. GitHub's **Security → Advisories → Report a vulnerability** flow for this
   repository, if private vulnerability reporting is enabled.
2. Email the maintainer at [wzj2558286989@163.com](mailto:wzj2558286989@163.com).

Please include:

- A description of the issue and its potential impact.
- Steps to reproduce, or a proof-of-concept if available.
- The affected version or commit, and your Android version/device if relevant.
- Any suggested mitigation.

The maintainer will review the report and coordinate disclosure. Do not publish
details before a fix or mitigation has been agreed.

## Scope

SpendTide stores ledger data locally and declares no network permission. Useful
reports include local data exposure through the app's UI, incorrect
hidden-amount behavior, backup/privacy policy regressions, and dependency
issues that affect the app. Vulnerabilities in third-party libraries should also
be reported to the relevant upstream project.

This project does not currently operate a bug-bounty program.
