import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:adblock_tv/models/blocking_state.dart';
import 'package:adblock_tv/screens/dashboard_screen.dart';

void main() {
  testWidgets(
    'starts with the primary action focused and activates with center',
    (tester) async {
      await tester.binding.setSurfaceSize(const Size(1920, 1080));
      var toggled = false;
      await tester.pumpWidget(
        MaterialApp(
          home: DashboardScreen(
            state: BlockingState.initial(),
            onToggle: () => toggled = true,
            onRefresh: () {},
            onSettings: () {},
          ),
        ),
      );
      await tester.pumpAndSettle();

      expect(find.text('Start blocking'), findsOneWidget);
      await tester.sendKeyEvent(LogicalKeyboardKey.select);
      await tester.pump();
      expect(toggled, isTrue);
      await tester.binding.setSurfaceSize(null);
    },
  );
}
