# Paid release checklist

This checklist is a launch gate, not a claim that the items are already complete.

## Product identity and ownership
- [ ] Approve final product name, icon, visual identity and permanent Android application ID.
- [ ] Confirm rights to all code, dependencies, diagnostic databases, translations, icons and store assets.
- [ ] Decide whether public MIT source is intentional or whether future releases require a different license.
- [ ] Create/verify the RuStore publisher account and ownership details; defer Google Play Console setup until the later Google Play launch phase.

## Engineering
- [ ] Add Gradle wrapper and pin dependency/plugin versions.
- [x] Add optional RuStore release-signing configuration for local properties/environment variables and protected GitHub Actions secrets; signing credentials are not yet configured in the repository.
- [x] Enable R8 code shrinking and resource shrinking for the release variant; CI now attempts release APK and AAB builds.
- [ ] Configure protected signing secrets, then verify that the CI release APK/AAB are actually signed; never commit keystores or passwords.
- [ ] Complete a successful CI run for minified release APK/AAB, JVM unit tests, Android Lint and emulator UI tests.
- [ ] Validate startup, permissions, Bluetooth, BLE, USB and Wi-Fi on physical devices.
- [x] Add dependency review to pull requests; the latest Dependency Review run completed successfully with no reported vulnerability/license/Scorecard findings.
- [ ] Triage any CodeQL or Dependabot alerts and verify account-level security settings.
- [ ] Validate protocol behavior against physical adapters and vehicles; publish tested compatibility.
- [ ] Test malformed replies, disconnects, timeouts, reconnects, app backgrounding and process recreation.
- [ ] Verify all diagnostic values, DTC definitions, units and formulas.
- [ ] Add crash-safe local session storage, export and recovery tests.

## Paid distribution
- [ ] Choose the first Russian storefront (RuStore is the current first target) and create the publisher account.
- [ ] Confirm the final application ID, package ownership, publisher details and store-specific legal requirements.
- [ ] Select paid-download pricing where supported; no free tier and no ads. Verify each storefront's current billing and payout rules.
- [ ] Prepare signed APK/AAB according to that store's current requirements. For RuStore, validate the separate AAB signature workflow if using AAB.
- [ ] Preserve the signing certificate and package identity across every update; document key custody and recovery.
- [ ] Complete moderation declarations, privacy/data disclosures, age rating and required support contacts.
- [ ] Prepare Russian store listing, description, screenshots, icon, privacy policy and support channel.
- [ ] Add Russian introductory/help content (or another moderation-accessible language as allowed by the store) and verify the store description is in Russian.
- [ ] Prepare reviewer test access/tokens or a review mode if required for a paid app by the storefront; do not make moderation depend on unavailable external services.
- [ ] Test installation, first launch, adapter permissions and update-in-place from the store-delivered build.
- [ ] Verify paid purchase/download, refunds and support processes for the chosen storefront.
- [ ] Repeat compatibility and policy review separately for each additional Russian store.
- [ ] Defer Google Play Console setup and Play-specific release requirements until the Google Play launch phase.

## Legal, privacy and support
- [ ] Publish privacy policy and terms that match actual app behavior.
- [ ] Document what data stays on device and what is exported/shared.
- [ ] Provide a support contact and response process.
- [ ] Review open-source license obligations and all third-party notices.
- [ ] Confirm rights to any OEM-specific diagnostic definitions or data.
- [ ] Do not advertise vehicle/adapter compatibility that has not been tested.

## Launch approval
- [ ] All release-blocking tests pass.
- [ ] Hardware validation report is reviewed.
- [ ] Known limitations are visible in onboarding and store listing.
- [ ] Production release is signed, versioned, backed up and traceable to a source commit.
