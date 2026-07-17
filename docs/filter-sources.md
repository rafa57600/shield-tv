# Filter source policy

## Supported rule subset

The MVP accepts:

- hosts-file lines (`0.0.0.0 domain.example` and `127.0.0.1 domain.example`)
- plain domain lines
- simple blocking rules such as `||domain.example^`

It skips comments, cosmetic selectors, regex rules, scriptlets, URL-specific rules, and unsupported modifiers. Skipped-rule counts should be visible in the filter management UI before external lists are enabled.

## Candidate sources

- AdGuard DNS Filter: domain-oriented and designed for DNS filtering.
- EasyList/EasyPrivacy domain subsets: use only the DNS-compatible subsets.
- uBlock Origin assets: use only rules whose licenses and semantics are compatible; do not claim full uBlock support.

## Update requirements

Downloads must use HTTPS, enforce a response-size limit, validate UTF-8, parse into a new snapshot, and replace the active snapshot atomically only after validation. Retain the previous known-good snapshot on any error. Store source URL, retrieval timestamp, source version/header, accepted count, skipped count, SHA-256 digest, and license URL. The current app bridge supports activating a validated snapshot; scheduled remote fetching remains deliberately opt-in until source licensing and update verification are configured.

Do not silently ship transformed remote content. Pin a source revision for releases, display the last update in the app, and update `THIRD_PARTY_NOTICES` whenever a source or dependency changes.
