# Paid release checklist

This checklist is a launch gate, not a claim that the items are already complete.

## Product identity and ownership
- [ ] Approve final product name, icon, visual identity and permanent Android application ID.
- [ ] Confirm rights to all code, dependencies, diagnostic databases, translations, icons and store assets.
- [ ] Decide whether public MIT source is intentional or whether future releases require a different license.
- [ ] Create/verify Google Play Console organization/developer account and ownership details.

## Engineering
- [ ] Add Gradle wrapper and pin dependency/plugin versions.
- [ ] Configure release signing using protected CI secrets; never commit keystores or passwords.
- [ ] Build a minified release variant and validate startup, permissions, Bluetooth, BLE, USB and Wi-Fi.
- [ ] Run unit, instrumentation, lint and dependency vulnerability/license checks.
- [ ] Validate protocol behavior against physical adapters and vehicles; publish tested compatibility.
- [ ] Test malformed replies, disconnects, timeouts, reconnects, app backgrounding and process recreation.
- [ ] Verify all diagnostic values, DTC definitions, units and formulas.
- [ ] Add crash-safe local session storage, export and recovery tests.

## Paid distribution
- [ ] Create the Play Console app using the final application ID.
- [ ] Select paid-download pricing and supported countries; no free tier and no ads.
- [ ] Configure merchant/tax/payout details and review local consumer/refund obligations.
- [ ] Complete Play target API, data safety, content rating, app access and other required declarations.
- [ ] Prepare store listing, screenshots, feature graphic, privacy policy and support contact.
- [ ] Upload a signed Android App Bundle (AAB), not a debug APK.
- [ ] Complete internal/closed testing and any required Play review/testing period.
- [ ] Verify purchase/download, updates, refunds and customer support processes.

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
