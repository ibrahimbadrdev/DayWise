# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability (for example, an issue with Firestore security rules, authentication handling, or data isolation), please **do not** open a public issue containing exploit details.

Instead, report it privately via GitHub's **Security → Report a vulnerability** advisory flow on this repository, or contact the repository maintainer directly.

Please include:
- A clear description of the issue and its potential impact.
- Steps to reproduce or a minimal proof of concept.
- Any suggested fix if you have one.

## Security Practices in DayWise
- Every Firestore document is strictly scoped under `/users/{userId}/...` with zero-trust rules in `firestore.rules`.
- Authentication uses Google Sign-In via Jetpack Credential Manager.
- Secrets, keystores, and `.env` files are excluded from version control via `.gitignore`.
