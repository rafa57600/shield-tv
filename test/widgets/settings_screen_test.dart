import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:adblock_tv/screens/settings_screen.dart';
import 'package:adblock_tv/services/native_blocker_service.dart';

void main() {
  testWidgets('renders remote-friendly settings controls', (tester) async {
    await tester.pumpWidget(
      MaterialApp(home: SettingsScreen(service: NativeBlockerService())),
    );
    await tester.pumpAndSettle();

    expect(find.text('Reconnect on boot'), findsOneWidget);
    expect(find.text('Local diagnostics'), findsOneWidget);
    expect(find.text('FILTER SOURCES'), findsOneWidget);
  });
}
