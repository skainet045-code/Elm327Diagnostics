# GitHub repository integrations

This document records the repository-side automation and the account-level settings that must be enabled by a repository administrator.

## Already configured in the repository

| Capability | Configuration | Purpose |
| --- | --- | --- |
| Android CI | `.github/workflows/android.yml` | Debug APK, release APK/AAB build attempts, JVM unit tests, Android lint, emulator UI tests, test reports and available APK/AAB artifacts; optional RuStore signing via Actions secrets |
| CodeQL | `.github/workflows/codeql.yml` | Scheduled and change-triggered Kotlin/Java security analysis |
| Dependency review | `.github/workflows/dependency-review.yml` | Checks dependency changes in pull requests and fails on high severity |
| Dependabot updates | `.github/dependabot.yml` | Weekly Gradle, Python and GitHub Actions dependency update pull requests |
| Issue intake | `.github/ISSUE_TEMPLATE/` | Compatibility, bug and feature reports |
| Pull request guidance | `.github/pull_request_template.md` | Consistent review context |
| Security policy | `SECURITY.md` | Private vulnerability reporting guidance |
| Contribution guide | `CONTRIBUTING.md` | Test, protocol-evidence and privacy requirements |

## Administrator settings to verify in GitHub

The connected GitHub integration can read repository files and workflow results, but it does not have repository-administration permission to change these settings. A repository owner should review:

1. **Settings → Security → Advanced Security**
   - Enable Dependabot alerts and Dependabot security updates.
   - Enable secret scanning and push protection where available for this repository and plan.
   - Enable private vulnerability reporting.
   - Confirm the dependency graph is enabled.
2. **Settings → Rules → Rulesets**
   - Add a ruleset for `main`.
   - Require pull requests for changes to `main`.
   - Require the Android CI and CodeQL checks before merge after confirming their exact check names.
   - Block force pushes and branch deletion.
   - Do not require approvals if the repository is maintained by a single person and that would prevent all merges.
3. **Settings → Actions → General**
   - Keep the default `GITHUB_TOKEN` permission read-only.
   - Allow only the actions needed by the checked-in workflows.
   - Require approval for external fork workflows where appropriate.
4. **Security tab**
   - Review open CodeQL, Dependabot and secret-scanning alerts and resolve them individually; do not dismiss alerts without triage.

## Important limits

- The presence of a workflow file does not prove that the corresponding account-level security feature is enabled.
- A successful CodeQL workflow does not prove that there are no open security alerts.
- No repository rulesets were returned by the available read-only endpoint at the time this document was added. Branch-protection state could not be read because the connected integration lacks the required permission.
- Some advanced security controls depend on repository visibility and GitHub plan. See the [GitHub security features documentation](https://docs.github.com/en/code-security/getting-started/github-security-features).
