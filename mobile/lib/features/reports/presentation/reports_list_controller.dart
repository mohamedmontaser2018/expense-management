import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../../authentication/presentation/auth_controller.dart';
import '../data/report_repository.dart';
import '../domain/expense_report.dart';

final reportRepositoryProvider = Provider<ReportRepository>((ref) {
  return ReportRepository(apiClient: ref.watch(apiClientProvider));
});

/// The signed-in user's own reports, across every status, newest workflow
/// activity first isn't guaranteed by the backend so we sort client-side.
final myReportsProvider = FutureProvider.autoDispose<List<ExpenseReport>>((ref) async {
  final repo = ref.watch(reportRepositoryProvider);
  final reports = await repo.list(mineOnly: true);
  reports.sort((a, b) => b.id.compareTo(a.id));
  return reports;
});

/// Reports waiting on the current reviewer's stage: SUBMITTED for managers,
/// MANAGER_APPROVED for finance. A user holding both roles sees both queues.
final approvalQueueProvider = FutureProvider.autoDispose<List<ExpenseReport>>((ref) async {
  final session = await ref.watch(authControllerProvider.future);
  if (session == null) return const [];
  final repo = ref.watch(reportRepositoryProvider);

  final results = <ExpenseReport>[];
  if (session.isManager) {
    results.addAll(await repo.list(status: 'SUBMITTED'));
  }
  if (session.isFinance) {
    results.addAll(await repo.list(status: 'MANAGER_APPROVED'));
    results.addAll(await repo.list(status: 'FINANCE_APPROVED'));
  }
  final byId = {for (final r in results) r.id: r};
  final unique = byId.values.toList()..sort((a, b) => b.id.compareTo(a.id));
  return unique;
});
