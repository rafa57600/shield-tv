import 'package:flutter_test/flutter_test.dart';

import 'package:adblock_tv/services/filter_repository.dart';

void main() {
  test('parses hosts and simple ABP domains, ignoring cosmetic rules', () {
    const input = '''
! comment
0.0.0.0 ads.example.com
127.0.0.1 tracker.example.org
||doubleclick.net^
example.com##.ad
||not a domain^
''';

    final result = FilterRepository().parse(input);

    expect(
      result.domains,
      containsAll(<String>[
        'ads.example.com',
        'tracker.example.org',
        'doubleclick.net',
      ]),
    );
    expect(result.domains, isNot(contains('example.com')));
    expect(result.skippedLines, 2);
  });

  test('normalizes casing, www prefix, and trailing dot', () {
    final result = FilterRepository().parse('WWW.Ads.Example.com.\n');
    expect(result.domains, contains('ads.example.com'));
  });

  test('rejects IPs and invalid labels', () {
    final result = FilterRepository().parse(
      '192.168.0.1\nbad_domain.example\n',
    );
    expect(result.domains, isEmpty);
    expect(result.skippedLines, 2);
  });

  test('keeps exceptions separate from block rules and creates a digest', () {
    final snapshot = FilterRepository().parseSnapshot(
      '||ads.example.com^\n@@||safe.example.com^\n',
    );
    expect(snapshot.blockedDomains, contains('ads.example.com'));
    expect(snapshot.allowedDomains, contains('safe.example.com'));
    expect(snapshot.sha256, hasLength(64));
  });
}
