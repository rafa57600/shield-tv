import 'package:flutter/material.dart';

import '../models/blocking_state.dart';

class DashboardScreen extends StatelessWidget {
  const DashboardScreen({
    super.key,
    required this.state,
    required this.onToggle,
    required this.onRefresh,
    required this.onSettings,
  });

  final BlockingState state;
  final VoidCallback onToggle;
  final VoidCallback onRefresh;
  final VoidCallback onSettings;

  @override
  Widget build(BuildContext context) {
    final running = state.isRunning;
    final accent = running ? const Color(0xFFE4FF4F) : const Color(0xFFFFB86B);
    return Scaffold(
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(72, 48, 72, 40),
          child: FocusTraversalGroup(
            policy: OrderedTraversalPolicy(),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Text(
                      'SHIELD',
                      style: Theme.of(context).textTheme.labelLarge?.copyWith(
                        letterSpacing: 4,
                        color: accent,
                      ),
                    ),
                    const Spacer(),
                    FocusTraversalOrder(
                      order: const NumericFocusOrder(1),
                      child: IconButton(
                        onPressed: onSettings,
                        tooltip: 'Settings',
                        icon: const Icon(Icons.tune),
                        style: IconButton.styleFrom(
                          focusColor: const Color(
                            0xFFE4FF4F,
                          ).withValues(alpha: .18),
                          side: const BorderSide(
                            color: Color(0xFFE4FF4F),
                            width: 2,
                          ),
                        ),
                      ),
                    ),
                    Text(
                      'ANDROID TV  /  MVP',
                      style: Theme.of(
                        context,
                      ).textTheme.labelSmall?.copyWith(color: Colors.white54),
                    ),
                  ],
                ),
                const SizedBox(height: 44),
                Text(
                  running ? 'Your TV is quieter.' : 'Take back the signal.',
                  style: Theme.of(context).textTheme.displaySmall?.copyWith(
                    fontWeight: FontWeight.w700,
                    height: 1.05,
                  ),
                ),
                const SizedBox(height: 10),
                Text(
                  running
                      ? 'Full-tunnel protection is active across this device.'
                      : 'Block ad and tracker domains locally — no account, no cloud tunnel.',
                  style: Theme.of(
                    context,
                  ).textTheme.titleMedium?.copyWith(color: Colors.white60),
                ),
                const SizedBox(height: 34),
                Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Expanded(
                      flex: 5,
                      child: _MainCard(
                        running: running,
                        accent: accent,
                        onToggle: onToggle,
                      ),
                    ),
                    const SizedBox(width: 18),
                    Expanded(flex: 3, child: _StatsCard(state: state)),
                  ],
                ),
                const Spacer(),
                Row(
                  children: [
                    Text(
                      'BLOCKADS ENGINE  •  LOCAL FULL TUNNEL',
                      style: Theme.of(context).textTheme.labelSmall?.copyWith(
                        letterSpacing: 1.5,
                        color: Colors.white38,
                      ),
                    ),
                    const Spacer(),
                    FocusTraversalOrder(
                      order: const NumericFocusOrder(3),
                      child: TextButton.icon(
                        onPressed: onRefresh,
                        icon: const Icon(Icons.refresh, size: 18),
                        label: const Text('Refresh status'),
                        style: TextButton.styleFrom(
                          foregroundColor: Colors.white,
                          overlayColor: const Color(
                            0xFFE4FF4F,
                          ).withValues(alpha: .15),
                          side: const BorderSide(
                            color: Color(0xFFE4FF4F),
                            width: 2,
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _MainCard extends StatelessWidget {
  const _MainCard({
    required this.running,
    required this.accent,
    required this.onToggle,
  });
  final bool running;
  final Color accent;
  final VoidCallback onToggle;

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(30),
      child: Row(
        children: [
          Container(
            width: 112,
            height: 112,
            decoration: BoxDecoration(
              color: accent.withValues(alpha: .13),
              shape: BoxShape.circle,
            ),
            child: Icon(
              running ? Icons.shield : Icons.shield_outlined,
              size: 56,
              color: accent,
            ),
          ),
          const SizedBox(width: 28),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  running ? 'PROTECTION ON' : 'PROTECTION OFF',
                  style: Theme.of(context).textTheme.titleLarge?.copyWith(
                    color: accent,
                    fontWeight: FontWeight.bold,
                    letterSpacing: 1.2,
                  ),
                ),
                const SizedBox(height: 8),
                Text(
                  running
                      ? 'Queries are checked before they leave your TV.'
                      : 'Start the local VPN to filter DNS requests.',
                  style: Theme.of(
                    context,
                  ).textTheme.bodyLarge?.copyWith(color: Colors.white70),
                ),
                const SizedBox(height: 22),
                FocusTraversalOrder(
                  order: const NumericFocusOrder(2),
                  child: ElevatedButton.icon(
                    autofocus: true,
                    onPressed: onToggle,
                    icon: Icon(running ? Icons.pause : Icons.play_arrow),
                    label: Text(running ? 'Pause blocking' : 'Start blocking'),
                    style: ElevatedButton.styleFrom(
                      side: const BorderSide(
                        color: Color(0xFFE4FF4F),
                        width: 2,
                      ),
                      overlayColor: const Color(
                        0xFFE4FF4F,
                      ).withValues(alpha: .2),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    ),
  );
}

class _StatsCard extends StatelessWidget {
  const _StatsCard({required this.state});
  final BlockingState state;

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(28),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'TELEMETRY',
            style: Theme.of(context).textTheme.labelMedium?.copyWith(
              letterSpacing: 2,
              color: Colors.white54,
            ),
          ),
          const SizedBox(height: 24),
          _Metric(label: 'Blocked queries', value: '${state.blockedQueries}'),
          const Divider(height: 30, color: Colors.white12),
          _Metric(label: 'Loaded rules', value: '${state.ruleCount}'),
          const Divider(height: 30, color: Colors.white12),
          _Metric(label: 'Filter lists', value: '${state.listCount}'),
          if (state.error != null) ...[
            const SizedBox(height: 18),
            Text(
              state.error!,
              style: const TextStyle(color: Color(0xFFFF8A80)),
            ),
          ],
        ],
      ),
    ),
  );
}

class _Metric extends StatelessWidget {
  const _Metric({required this.label, required this.value});
  final String label;
  final String value;
  @override
  Widget build(BuildContext context) => Row(
    children: [
      Text(label, style: const TextStyle(color: Colors.white60)),
      const Spacer(),
      Text(
        value,
        style: Theme.of(
          context,
        ).textTheme.titleLarge?.copyWith(fontWeight: FontWeight.bold),
      ),
    ],
  );
}
