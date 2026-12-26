# Contributing to DayWise

Thank you for your interest in contributing to DayWise! Every bug report, translation refinement, and pull request helps make the app better.

## Ways to Contribute
- **Report bugs** using the [Bug Report template](.github/ISSUE_TEMPLATE/bug_report.md).
- **Suggest improvements** using the [Feature Request template](.github/ISSUE_TEMPLATE/feature_request.md).
- **Improve Arabic & English translations** in `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ar/strings.xml`.
- **Submit code improvements** following the workflow below.

## Development Workflow
1. Fork the repository and create a branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   ```
2. Make focused, clean changes following Kotlin and Jetpack Compose / Material 3 conventions.
3. Keep all user-facing strings localized in both English (`values/strings.xml`) and Arabic (`values-ar/strings.xml`), and verify layouts in both **LTR** and **RTL**.
4. Never commit `.env` files, keystores, or personal API keys.
5. Before opening a PR, verify the build and (if touching `firestore.rules`) the local rules tests:
   ```bash
   ./gradlew :app:compileDebugKotlin
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
6. Open a pull request using the [PR template](.github/PULL_REQUEST_TEMPLATE.md).

## Commit Style
Please use clear, short commit messages, for example:
- `feat: add weekly habit goal filter`
- `fix: adjust RTL padding on budget warning banner`
- `docs: update GitHub Pages setup instructions`
