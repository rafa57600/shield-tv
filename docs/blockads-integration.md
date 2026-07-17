# BlockAds full-tunnel integration

Shield TV vendors the BlockAds Android tunnel package at commit `2e9ab0d77fb55efd2a7101739c9470069c0aa20c` and builds it into `android/app/libs/tunnel.aar` with gomobile. The Flutter UI remains the TV UI; `GoTunnelAdapter` is the native boundary.

## Build the AAR

Requirements:

- Go 1.23.5-compatible toolchain
- gomobile compatible with the vendored module
- Android SDK 36
- Android NDK 26.x (set `ANDROID_NDK_HOME`)

On Windows:

```powershell
./scripts/build_blockads_tunnel.ps1
```

The AAR contains native libraries for `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`. The generated artifact is not a substitute for the vendored source; preserve the GPL/source notices when distributing it.

## Runtime mode

The app uses `Engine.startFull()` with a protected-socket callback. That mode captures IPv4/IPv6 traffic and forwards non-DNS traffic through the upstream Go/gVisor stack. HTTPS MITM, CA installation, WireGuard, and cosmetic filtering are disabled in this initial integration.

Before shipping, verify ordinary HTTPS traffic and DNS forwarding on physical Android TV hardware. If the tunnel starts but allowed DNS fails, inspect the generated engine API, `VpnService.protect()` results, upstream resolver reachability, and `Engine.getStats()` before publishing.
