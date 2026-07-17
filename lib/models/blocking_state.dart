enum BlockerStatus {
  idle,
  permissionRequired,
  starting,
  running,
  stopping,
  stopped,
  error,
}

class BlockingState {
  const BlockingState({
    required this.status,
    required this.blockedQueries,
    required this.ruleCount,
    required this.listCount,
    this.error,
  });

  factory BlockingState.initial() => const BlockingState(
    status: BlockerStatus.idle,
    blockedQueries: 0,
    ruleCount: 0,
    listCount: 0,
  );

  final BlockerStatus status;
  final int blockedQueries;
  final int ruleCount;
  final int listCount;
  final String? error;

  bool get isRunning => status == BlockerStatus.running;

  BlockingState copyWith({BlockerStatus? status, String? error}) =>
      BlockingState(
        status: status ?? this.status,
        blockedQueries: blockedQueries,
        ruleCount: ruleCount,
        listCount: listCount,
        error: error,
      );
}
