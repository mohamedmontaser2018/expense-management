import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../features/authentication/presentation/auth_controller.dart';
import '../../features/authentication/presentation/login_screen.dart';
import '../../features/reports/presentation/reports_list_screen.dart';

/// Root of the app: shows the login screen when signed out, the reports
/// list when signed in, and a splash spinner while the session is being
/// restored from device storage.
class AuthGate extends ConsumerWidget {
  const AuthGate({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final authState = ref.watch(authControllerProvider);

    return authState.when(
      loading: () => const Scaffold(body: Center(child: CircularProgressIndicator())),
      error: (_, __) => const LoginScreen(),
      data: (session) => session == null ? const LoginScreen() : const ReportsListScreen(),
    );
  }
}
