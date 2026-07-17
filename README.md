# Shield TV

An experimental Flutter + Android TV ad/tracker domain blocker. Shield TV uses Android's local `VpnService` only to answer DNS queries; it does not send traffic through a remote VPN or collect browsing data.

## MVP status

This repository is a working starter MVP for Android TV / Google TV:

- Couch-friendly Flutter dashboard with D-pad focus support.
- Explicit Android VPN consent flow and start/stop control.
- Kotlin DNS filtering service with an on-device block/allow domain matcher.
- Atomic snapshot bridge and safe parser for hosts files and a small subset of Adblock/AdGuard network rules.
- Unit coverage for filter parsing.

The app currently starts with a small built-in demonstration list. AdGuard DNS Filter is documented as the first remote source for the update workflow; remote list downloads should be audited, pinned, and enabled only with their license metadata.

## Important limitations

DNS filtering does **not** remove ads served from the same domain as the content, ads embedded in encrypted video streams, or ads delivered by hard-coded IP addresses. It is not a full port of uBlock Origin and does not support cosmetic CSS rules, scriptlets, DOM access, or full extended filter syntax. Do not expect it to reliably remove YouTube or streaming-video ads. Apps using DoH/DoT/QUIC or embedded resolvers may bypass it.

Android allows one active VPN service at a time. Starting Shield TV may require stopping another VPN or firewall app. The app processes DNS locally, but the selected upstream resolver still receives allowed DNS queries.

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

The implementation is intentionally a small DNS-only engine. It takes design and compatibility guidance from DNSNet and BlockAds Android, and uses compatible domain-oriented portions of AdGuard/EasyList/uBlock-style lists. See `docs/filter-sources.md` and `THIRD_PARTY_NOTICES` before bundling or redistributing any list.
