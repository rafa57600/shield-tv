import 'dart:async';

import 'package:flutter/services.dart';

import '../models/blocking_state.dart';
import 'filter_repository.dart';

class NativeBlockerService {
  static const MethodChannel _methods = MethodChannel('adblocktv/blocker');
  static const EventChannel _events = EventChannel('adblocktv/blocker_events');

  Stream<BlockerStatus> get statusStream =>
      _events.receiveBroadcastStream().map(_parseStatus);

  BlockerStatus _parseStatus(Object? value) {
    return switch (value) {
      'running' => BlockerStatus.running,
      'starting' => BlockerStatus.starting,
      'stopping' => BlockerStatus.stopping,
      'permissionRequired' => BlockerStatus.permissionRequired,
      'error' => BlockerStatus.error,
      'stopped' => BlockerStatus.stopped,
      _ => BlockerStatus.idle,
    };
  }

  Future<BlockingState> getStatus() async {
    try {
      final result = await _methods.invokeMethod<Map<Object?, Object?>>(
        'getStatus',
      );
      final status = _parseStatus(result?['status']);
      return BlockingState(
        status: status,
        blockedQueries: (result?['blockedQueries'] as num?)?.toInt() ?? 0,
        forwardedQueries: (result?['forwardedQueries'] as num?)?.toInt() ?? 0,
        upstreamTimeouts: (result?['upstreamTimeouts'] as num?)?.toInt() ?? 0,
        protectionFailures:
            (result?['protectionFailures'] as num?)?.toInt() ?? 0,
        ruleCount: (result?['ruleCount'] as num?)?.toInt() ?? 0,
        listCount: (result?['listCount'] as num?)?.toInt() ?? 0,
      );
    } on PlatformException catch (error) {
      return BlockingState(
        status: BlockerStatus.error,
        blockedQueries: 0,
        ruleCount: 0,
        listCount: 0,
        error: error.message,
      );
    }
  }

  Future<bool> start() async {
    final result = await _methods.invokeMethod<bool>('start');
    return result ?? false;
  }

  Future<void> stop() => _methods.invokeMethod<void>('stop');

  Future<bool> replaceSnapshot(FilterSnapshot snapshot) async {
    final result = await _methods.invokeMethod<bool>('replaceSnapshot', {
      'schemaVersion': 1,
      'snapshotId': snapshot.id,
      'domains': snapshot.blockedDomains.toList(),
      'allowlist': snapshot.allowedDomains.toList(),
      'sha256': snapshot.sha256,
    });
    return result ?? false;
  }

  Future<void> setDiagnosticsEnabled(bool enabled) => _methods
      .invokeMethod<void>('setSettings', {'diagnosticsEnabled': enabled});

  Future<bool> setUpstreams(List<String> upstreams) async {
    final result = await _methods.invokeMethod<bool>('setSettings', {
      'upstreams': upstreams,
    });
    return result ?? false;
  }
}
