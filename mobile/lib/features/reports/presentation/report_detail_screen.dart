import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/utils/money.dart';
import '../../authentication/domain/auth_session.dart';
import '../../authentication/presentation/auth_controller.dart';
import '../../receipts/presentation/receipt_section.dart';
import '../domain/expense_line.dart';
import '../domain/expense_report.dart';
import 'add_edit_line_screen.dart';
import 'report_detail_controller.dart';

class ReportDetailScreen extends ConsumerWidget {
  final int reportId;

  const ReportDetailScreen({super.key, required this.reportId});

  Future<void> _act(BuildContext context, WidgetRef ref, Future<void> Function() action) async {
    await action();
    final state = ref.read(reportDetailProvider(reportId));
    if (state.hasError && context.mounted) {
      final err = state.error;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(err is ApiException ? err.message : 'Action failed.')),
      );
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final reportAsync = ref.watch(reportDetailProvider(reportId));
    final sessionAsync = ref.watch(authControllerProvider);

    return Scaffold(
      appBar: AppBar(title: const Text('Expense Report')),
      body: reportAsync.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(child: Text('Could not load report: $e')),
        data: (report) {
          final session = sessionAsync.value;
          if (session == null) return const SizedBox.shrink();

          final controller = ref.read(reportDetailProvider(reportId).notifier);
          final canEdit = report.canEditLines(session);

          return RefreshIndicator(
            onRefresh: () => ref.refresh(reportDetailProvider(reportId).future),
            child: ListView(
              padding: const EdgeInsets.all(16),
              children: [
                _Header(report: report),
                const SizedBox(height: 16),
                Text('Expense lines', style: Theme.of(context).textTheme.titleMedium),
                const SizedBox(height: 8),
                if (report.lines.isEmpty)
                  const Padding(
                    padding: EdgeInsets.symmetric(vertical: 16),
                    child: Text('No lines yet.', style: TextStyle(color: Colors.grey)),
                  )
                else
                  ...report.lines.map((line) => _LineTile(
                        line: line,
                        canEdit: canEdit,
                        onEdit: () => Navigator.of(context).push(MaterialPageRoute(
                          builder: (_) => AddEditLineScreen(
                            reportId: reportId,
                            reportCurrency: report.currency,
                            existingLine: line,
                          ),
                        )),
                        onDelete: () => _act(context, ref, () => controller.removeLine(line.id)),
                      )),
                if (canEdit) ...[
                  const SizedBox(height: 8),
                  OutlinedButton.icon(
                    onPressed: () => Navigator.of(context).push(MaterialPageRoute(
                      builder: (_) => AddEditLineScreen(reportId: reportId, reportCurrency: report.currency),
                    )),
                    icon: const Icon(Icons.add),
                    label: const Text('Add expense line'),
                  ),
                ],
                const SizedBox(height: 24),
                _ActionBar(report: report, session: session, reportId: reportId),
              ],
            ),
          );
        },
      ),
    );
  }
}

class _Header extends StatelessWidget {
  final ExpenseReport report;

  const _Header({required this.report});

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(report.title, style: Theme.of(context).textTheme.titleLarge),
                ),
                Chip(label: Text(report.status.label)),
              ],
            ),
            const SizedBox(height: 4),
            Text('By ${report.userFullName}', style: Theme.of(context).textTheme.bodySmall),
            const SizedBox(height: 12),
            Text(
              Money.format(report.totalAmountCents, report.currency),
              style: Theme.of(context).textTheme.headlineSmall,
            ),
            if (report.hasPolicyViolation) ...[
              const SizedBox(height: 8),
              Row(
                children: [
                  Icon(Icons.warning_amber, color: Colors.orange.shade800, size: 18),
                  const SizedBox(width: 6),
                  Text('Contains a spending policy violation', style: TextStyle(color: Colors.orange.shade800)),
                ],
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _LineTile extends ConsumerWidget {
  final ExpenseLine line;
  final bool canEdit;
  final VoidCallback onEdit;
  final VoidCallback onDelete;

  const _LineTile({
    required this.line,
    required this.canEdit,
    required this.onEdit,
    required this.onDelete,
  });

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return Card(
      margin: const EdgeInsets.only(bottom: 8),
      child: ExpansionTile(
        title: Text(line.categoryName),
        subtitle: Text(
          line.description?.isNotEmpty == true
              ? line.description!
              : '${line.expenseDate.year}-${line.expenseDate.month.toString().padLeft(2, '0')}-${line.expenseDate.day.toString().padLeft(2, '0')}',
        ),
        trailing: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          crossAxisAlignment: CrossAxisAlignment.end,
          children: [
            Text(Money.format(line.amountCents, line.currency)),
            if (line.policyViolation)
              Text('Over policy', style: TextStyle(color: Colors.red.shade700, fontSize: 11)),
          ],
        ),
        children: [
          ReceiptSection(lineId: line.id, canAttach: canEdit),
          if (canEdit)
            OverflowBar(
              alignment: MainAxisAlignment.end,
              children: [
                TextButton(onPressed: onEdit, child: const Text('Edit')),
                TextButton(
                  onPressed: onDelete,
                  style: TextButton.styleFrom(foregroundColor: Colors.red),
                  child: const Text('Remove'),
                ),
              ],
            ),
          const SizedBox(height: 4),
        ],
      ),
    );
  }
}

class _ActionBar extends ConsumerWidget {
  final ExpenseReport report;
  final AuthSession session;
  final int reportId;

  const _ActionBar({required this.report, required this.session, required this.reportId});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final controller = ref.read(reportDetailProvider(reportId).notifier);
    Future<void> act(Future<void> Function() action) async {
      await action();
      final result = ref.read(reportDetailProvider(reportId));
      if (result.hasError && context.mounted) {
        final err = result.error;
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text(err is ApiException ? err.message : 'Action failed.')),
        );
      }
    }

    final buttons = <Widget>[];

    if (report.canSubmit(session)) {
      buttons.add(FilledButton.icon(
        onPressed: () => act(controller.submit),
        icon: const Icon(Icons.send),
        label: const Text('Submit for approval'),
      ));
    }

    if (report.canManagerDecide(session)) {
      buttons.add(FilledButton.icon(
        onPressed: () => act(() => controller.managerDecision(approve: true)),
        icon: const Icon(Icons.check),
        label: const Text('Approve (Manager)'),
      ));
      buttons.add(OutlinedButton.icon(
        onPressed: () => act(() => controller.managerDecision(approve: false)),
        icon: const Icon(Icons.close),
        label: const Text('Reject (Manager)'),
      ));
    }

    if (report.canFinanceDecide(session)) {
      buttons.add(FilledButton.icon(
        onPressed: () => act(() => controller.financeDecision(approve: true)),
        icon: const Icon(Icons.check),
        label: const Text('Approve (Finance)'),
      ));
      buttons.add(OutlinedButton.icon(
        onPressed: () => act(() => controller.financeDecision(approve: false)),
        icon: const Icon(Icons.close),
        label: const Text('Reject (Finance)'),
      ));
    }

    if (report.canPay(session)) {
      buttons.add(FilledButton.icon(
        onPressed: () => act(controller.pay),
        icon: const Icon(Icons.payments),
        label: const Text('Mark as paid'),
      ));
    }

    if (buttons.isEmpty) return const SizedBox.shrink();

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [for (final b in buttons) Padding(padding: const EdgeInsets.only(bottom: 8), child: b)],
    );
  }
}
