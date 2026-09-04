import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'reports_list_controller.dart';
import '../domain/expense_report.dart';

class ReportDetailController extends FamilyAsyncNotifier<ExpenseReport, int> {
  @override
  Future<ExpenseReport> build(int arg) {
    return ref.watch(reportRepositoryProvider).get(arg);
  }

  Future<void> _run(Future<ExpenseReport> Function() action) async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(action);
    if (!state.hasError) {
      ref.invalidate(myReportsProvider);
      ref.invalidate(approvalQueueProvider);
    }
  }

  Future<void> addLine({
    required int categoryId,
    String? description,
    required int amountCents,
    String? currency,
    required DateTime expenseDate,
  }) {
    final repo = ref.read(reportRepositoryProvider);
    return _run(() => repo.addLine(
          arg,
          categoryId: categoryId,
          description: description,
          amountCents: amountCents,
          currency: currency,
          expenseDate: expenseDate,
        ));
  }

  Future<void> updateLine(
    int lineId, {
    required int categoryId,
    String? description,
    required int amountCents,
    String? currency,
    required DateTime expenseDate,
  }) {
    final repo = ref.read(reportRepositoryProvider);
    return _run(() => repo.updateLine(
          arg,
          lineId,
          categoryId: categoryId,
          description: description,
          amountCents: amountCents,
          currency: currency,
          expenseDate: expenseDate,
        ));
  }

  Future<void> removeLine(int lineId) {
    final repo = ref.read(reportRepositoryProvider);
    return _run(() => repo.removeLine(arg, lineId));
  }

  Future<void> submit() {
    final repo = ref.read(reportRepositoryProvider);
    return _run(() => repo.submit(arg));
  }

  Future<void> managerDecision({required bool approve, String? comment}) {
    final repo = ref.read(reportRepositoryProvider);
    return _run(() => repo.managerDecision(arg, approve: approve, comment: comment));
  }

  Future<void> financeDecision({required bool approve, String? comment}) {
    final repo = ref.read(reportRepositoryProvider);
    return _run(() => repo.financeDecision(arg, approve: approve, comment: comment));
  }

  Future<void> pay() {
    final repo = ref.read(reportRepositoryProvider);
    return _run(() => repo.pay(arg));
  }
}

final reportDetailProvider =
    AsyncNotifierProvider.family<ReportDetailController, ExpenseReport, int>(ReportDetailController.new);
