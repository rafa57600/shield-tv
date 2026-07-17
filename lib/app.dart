import 'package:flutter/material.dart';

import 'models/blocking_state.dart';
import 'screens/dashboard_screen.dart';
import 'screens/settings_screen.dart';
import 'services/native_blocker_service.dart';
import 'services/filter_repository.dart';

class AdBlockTvApp extends StatefulWidget {
  const AdBlockTvApp({super.key});

  @override
  State<AdBlockTvApp> createState() => _AdBlockTvAppState();
}

class _AdBlockTvAppState extends State<AdBlockTvApp> {
  final NativeBlockerService _service = NativeBlockerService();
  final FilterRepository _filters = FilterRepository();
  final GlobalKey<NavigatorState> _navigatorKey = GlobalKey<NavigatorState>();
  BlockingState _state = BlockingState.initial();

  @override
  void initState() {
    super.initState();
    _service.statusStream.listen((status) {
      if (mounted) setState(() => _state = _state.copyWith(status: status));
    });
    _loadStatus();
    _activateStarterSnapshot();
  }

  Future<void> _activateStarterSnapshot() async {
    const starterRules = '''
||doubleclick.net^
||googlesyndication.com^
||adservice.google.com^
||adsrvr.org^
''';
    await _service.replaceSnapshot(
      _filters.parseSnapshot(starterRules, id: 'starter-demo'),
    );
  }

  Future<void> _loadStatus() async {
    final status = await _service.getStatus();
    if (mounted) setState(() => _state = status);
  }

  Future<void> _toggle() async {
    if (_state.isRunning) {
      await _service.stop();
    } else {
      final result = await _service.start();
      if (!result && mounted) {
        setState(
          () => _state = _state.copyWith(error: 'VPN permission is required.'),
        );
      }
    }
    await _loadStatus();
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      navigatorKey: _navigatorKey,
      title: 'Shield TV',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        brightness: Brightness.dark,
        scaffoldBackgroundColor: const Color(0xFF09110F),
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFFE4FF4F),
          brightness: Brightness.dark,
          surface: const Color(0xFF101B18),
        ),
        fontFamily: 'sans',
        focusColor: const Color(0xFFE4FF4F),
        cardTheme: const CardThemeData(color: Color(0xFF101B18)),
      ),
      home: DashboardScreen(
        state: _state,
        onToggle: _toggle,
        onRefresh: _loadStatus,
        onSettings: () => _navigatorKey.currentState?.push(
          MaterialPageRoute(builder: (_) => SettingsScreen(service: _service)),
        ),
      ),
    );
  }
}
