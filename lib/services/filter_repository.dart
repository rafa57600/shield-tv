import 'dart:convert';

import 'package:crypto/crypto.dart';

class FilterSource {
  const FilterSource({
    required this.id,
    required this.name,
    required this.url,
    required this.licenseUrl,
  });

  final String id;
  final String name;
  final String url;
  final String licenseUrl;
}

class FilterSnapshot {
  const FilterSnapshot({
    required this.id,
    required this.blockedDomains,
    required this.allowedDomains,
    required this.skippedLines,
    required this.sha256,
  });

  final String id;
  final Set<String> blockedDomains;
  final Set<String> allowedDomains;
  final int skippedLines;
  final String sha256;

  int get ruleCount => blockedDomains.length;
}

class FilterParseResult {
  const FilterParseResult({
    required this.domains,
    required this.allowlist,
    required this.skippedLines,
  });

  final Set<String> domains;
  final Set<String> allowlist;
  final int skippedLines;
}

class FilterRepository {
  static const defaultSources = <FilterSource>[
    FilterSource(
      id: 'adguard-dns',
      name: 'AdGuard DNS filter',
      url: 'https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt',
      licenseUrl: 'https://github.com/AdguardTeam/AdGuardSDNSFilter',
    ),
  ];

  FilterSnapshot parseSnapshot(String content, {String id = 'local'}) {
    final result = parse(content);
    final digest = sha256.convert(utf8.encode(content)).toString();
    return FilterSnapshot(
      id: id,
      blockedDomains: result.domains,
      allowedDomains: result.allowlist,
      skippedLines: result.skippedLines,
      sha256: digest,
    );
  }

  FilterParseResult parse(String content) {
    final domains = <String>{};
    final allowlist = <String>{};
    var skipped = 0;
    for (final raw in content.split(RegExp(r'\r?\n'))) {
      final line = raw.trim();
      if (line.isEmpty || line.startsWith('#') || line.startsWith('!')) {
        continue;
      }
      final isAllow = line.startsWith('@@');
      final domain = _domainFromLine(isAllow ? line.substring(2) : line);
      if (domain == null) {
        skipped++;
      } else if (isAllow) {
        allowlist.add(domain);
      } else {
        domains.add(domain);
      }
    }
    return FilterParseResult(
      domains: domains,
      allowlist: allowlist,
      skippedLines: skipped,
    );
  }

  String? _domainFromLine(String line) {
    if (line.contains('##') || line.contains('#@#') || line.contains('#%#')) {
      return null;
    }
    var value = line;
    if (value.startsWith('0.0.0.0 ') || value.startsWith('127.0.0.1 ')) {
      value = value.split(RegExp(r'\s+')).last;
    } else if (value.startsWith('||')) {
      value = value.substring(2).split('^').first;
    }
    value = value
        .split(RegExp(r'[/$\s]'))
        .first
        .toLowerCase()
        .replaceFirst(RegExp(r'\.$'), '');
    if (value.startsWith('www.')) value = value.substring(4);
    if (!_isDomain(value)) return null;
    return value;
  }

  bool _isDomain(String value) {
    if (value.isEmpty ||
        value.contains(':') ||
        value.contains('_') ||
        RegExp(r'^\d{1,3}(\.\d{1,3}){3}$').hasMatch(value)) {
      return false;
    }
    final labels = value.split('.');
    return labels.length >= 2 &&
        labels.every(
          (label) =>
              label.isNotEmpty &&
              label.length <= 63 &&
              RegExp(r'^[a-z0-9](?:[a-z0-9-]*[a-z0-9])?$').hasMatch(label),
        );
  }
}
