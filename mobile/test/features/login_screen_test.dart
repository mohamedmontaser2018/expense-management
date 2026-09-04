import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:mobile/core/api/api_client.dart';
import 'package:mobile/core/api/providers.dart';
import 'package:mobile/core/routing/auth_gate.dart';

import '../support/mock_api.dart';

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  testWidgets('shows the login form when signed out', (tester) async {
    final client = buildMockHttpClient({});

    await tester.pumpWidget(
      ProviderScope(
        overrides: [apiClientProvider.overrideWithValue(ApiClient(httpClient: client))],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Expense Management'), findsOneWidget);
    expect(find.widgetWithText(TextField, 'Username'), findsOneWidget);
    expect(find.widgetWithText(TextField, 'Password'), findsOneWidget);
    expect(find.widgetWithText(FilledButton, 'Sign in'), findsOneWidget);
  });

  testWidgets('shows the backend error message on failed login', (tester) async {
    final client = buildMockHttpClient(
      {
        'POST /api/auth/login': {'message': 'Invalid username or password.'},
      },
      statusOverrides: {'POST /api/auth/login': 401},
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: [apiClientProvider.overrideWithValue(ApiClient(httpClient: client))],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextField, 'Username'), 'employee1');
    await tester.enterText(find.widgetWithText(TextField, 'Password'), 'wrong-password');
    await tester.tap(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.pumpAndSettle();

    expect(find.text('Invalid username or password.'), findsOneWidget);
  });

  testWidgets('an employee sees only the My Reports tab (no Approvals)', (tester) async {
    final client = buildMockHttpClient({
      'POST /api/auth/login': {
        'accessToken': 'fake-access-token',
        'refreshToken': 'fake-refresh-token',
        'tokenType': 'Bearer',
        'userId': 2,
        'username': 'employee1',
        'roles': ['EMPLOYEE'],
      },
      'GET /api/reports?mineOnly=true': [],
    });

    await tester.pumpWidget(
      ProviderScope(
        overrides: [apiClientProvider.overrideWithValue(ApiClient(httpClient: client))],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextField, 'Username'), 'employee1');
    await tester.enterText(find.widgetWithText(TextField, 'Password'), 'Password123!');
    await tester.tap(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.pumpAndSettle();

    expect(find.text('Expense Management'), findsOneWidget);
    expect(find.text('Approvals'), findsNothing);
    expect(find.text('No expense reports yet. Tap "New report" to create one.'), findsOneWidget);
  });

  testWidgets('a manager sees both My Reports and Approvals tabs', (tester) async {
    final client = buildMockHttpClient({
      'POST /api/auth/login': {
        'accessToken': 'fake-access-token',
        'refreshToken': 'fake-refresh-token',
        'tokenType': 'Bearer',
        'userId': 5,
        'username': 'manager1',
        'roles': ['MANAGER'],
      },
      'GET /api/reports?mineOnly=true': [],
      'GET /api/reports?status=SUBMITTED': [],
    });

    await tester.pumpWidget(
      ProviderScope(
        overrides: [apiClientProvider.overrideWithValue(ApiClient(httpClient: client))],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextField, 'Username'), 'manager1');
    await tester.enterText(find.widgetWithText(TextField, 'Password'), 'Password123!');
    await tester.tap(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.pumpAndSettle();

    expect(find.text('My Reports'), findsOneWidget);
    expect(find.text('Approvals'), findsOneWidget);
  });
}
