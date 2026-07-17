# Shield TV

An experimental Flutter + Android TV ad/tracker domain blocker. Shield TV uses a vendored GPL-3.0 BlockAds tunnel engine through Android's local `VpnService`; traffic is processed locally and no remote VPN account is required.

## MVP status

This repository is a working starter MVP for Android TV / Google TV:

- Couch-friendly Flutter dashboard with D-pad focus support.
- Explicit Android VPN consent flow and start/stop control.
- BlockAds full-tunnel engine with an on-device block/allow domain matcher.
- Atomic snapshot bridge and safe parser for hosts files and a small subset of Adblock/AdGuard network rules.
- Unit coverage for filter parsing.

The app currently starts with a small built-in demonstration list. AdGuard DNS Filter is documented as the first remote source for the update workflow; remote list downloads should be audited, pinned, and enabled only with their license metadata.

## Important limitations

The BlockAds engine forwards full traffic through the local VPN, but filtering is still primarily domain/DNS-based. It does **not** guarantee removal of ads served from the same domain as content, encrypted video ads, or YouTube/streaming ads. It is not a full uBlock Origin browser port and cosmetic CSS/scriptlet/DOM behavior is disabled in this integration.

Android allows one active VPN service at a time. Starting Shield TV may require stopping another VPN or firewall app. The app processes DNS locally, but the selected upstream resolver still receives allowed DNS queries.

For testing, set Android **Private DNS** to **Off** or **Automatic**. Apps with embedded resolvers, certificate pinning, or unsupported encrypted transports may still bypass domain filtering.

## Build

Install Flutter 3.32+ and an Android SDK, then run:

```bash
flutter pub get
flutter analyze
flutter test
flutter build apk --debug
```

For a signed release, copy `android/key.properties.example` to `android/key.properties`, fill in your local release keystore values, and run `flutter build apk --release`. Never commit the keystore or `key.properties`.

Install the resulting APK on an Android TV/Google TV device or emulator. The first start opens Android's VPN consent dialog. Test on a real device before relying on it: Android TV vendors differ in background-service and network behavior.

## Open-source sources

The implementation uses the vendored BlockAds tunnel engine and compatible domain-oriented portions of AdGuard/EasyList/uBlock-style lists. See `docs/blockads-integration.md`, `docs/filter-sources.md`, and `THIRD_PARTY_NOTICES` before bundling or redistributing any list or binary.
