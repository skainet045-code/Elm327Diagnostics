# Security Policy

## Supported versions

Security fixes are applied to the latest version on the default branch. Older APKs and unpublished builds are not guaranteed to receive fixes.

## Reporting a vulnerability

Please do not publish exploitable details in a public issue or pull request.

Use GitHub's **Report a vulnerability** option on the repository Security tab when it is available. If private vulnerability reporting is not enabled, contact the repository owner privately through GitHub and request a secure reporting channel. Include the affected commit or app version, impact, and safe reproduction steps. Do not include real vehicle identifiers, VINs, credentials, or personal data.

We will acknowledge reports as soon as reasonably possible, investigate, and coordinate a fix and disclosure.

## Automotive safety

Do not use a vulnerability report as a reason to test against a moving vehicle or safety-critical ECU. Reproduce issues with mocks, recorded traces, or a stationary test setup. Diagnostic commands that can alter vehicle state must remain gated and explicitly documented.
