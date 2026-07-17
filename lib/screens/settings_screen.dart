import 'package:flutter/material.dart';

import '../services/native_blocker_service.dart';

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({super.key, required this.service});

  final NativeBlockerService service;

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  bool diagnostics = false;
  bool reconnect = true;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Settings')),
      body: FocusTraversalGroup(
        policy: OrderedTraversalPolicy(),
        child: ListView(
          padding: const EdgeInsets.all(56),
          children: [
            Text(
              'CONTROL PLANE',
              style: Theme.of(context).textTheme.labelMedium?.copyWith(
                letterSpacing: 2,
                color: Colors.white54,
              ),
            ),
            const SizedBox(height: 18),
            FocusTraversalOrder(
              order: const NumericFocusOrder(1),
              child: Focus(
                autofocus: true,
                child: SwitchListTile.adaptive(
                  title: const Text('Reconnect on boot'),
                  subtitle: const Text(
                    'Restore protection after the TV restarts.',
                  ),
                  value: reconnect,
                  onChanged: (value) => setState(() => reconnect = value),
                ),
              ),
            ),
            FocusTraversalOrder(
              order: const NumericFocusOrder(2),
              child: SwitchListTile.adaptive(
                title: const Text('Local diagnostics'),
                subtitle: const Text(
                  'Keep a small query log on this device. Nothing is uploaded.',
                ),
                value: diagnostics,
                onChanged: (value) {
                  setState(() => diagnostics = value);
                  widget.service.setDiagnosticsEnabled(value);
                },
              ),
            ),
            const Divider(height: 40),
            Text(
              'FILTER SOURCES',
              style: Theme.of(context).textTheme.labelMedium?.copyWith(
                letterSpacing: 2,
                color: Colors.white54,
              ),
            ),
            const ListTile(
              leading: Icon(Icons.check_circle_outline),
              title: Text('Starter DNS rules'),
              subtitle: Text('Local demonstration list • 4 domains'),
            ),
            const ListTile(
              leading: Icon(Icons.open_in_new),
              title: Text('AdGuard DNS Filter'),
              subtitle: Text(
                'HTTPS source configured for the next update release',
              ),
            ),
            const SizedBox(height: 28),
            const Text(
              'Full-tunnel filtering forwards traffic locally through the BlockAds engine. HTTPS cosmetic filtering and same-domain streaming ads are not guaranteed.',
            ),
          ],
        ),
      ),
    );
  }
}
