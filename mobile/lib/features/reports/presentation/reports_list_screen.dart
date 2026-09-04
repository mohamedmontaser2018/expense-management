import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/utils/money.dart';
import '../../authentication/presentation/auth_controller.dart';
import '../domain/expense_report.dart';
import 'create_report_screen.dart';
import 'report_detail_screen.dart';
import 'reports_list_controller.dart';

class ReportsListScreen extends ConsumerWidget {
  const ReportsListScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final session = ref.watch(authControllerProvider).value;
    final showApprovals = session?.canReviewApprovals ?? false;

    return DefaultTabController(
      length: showApprovals ? 2 : 1,
      child: Scaffold(
        appBar: AppBar(
          title: const Text('Expense Management'),
          bottom: showApprovals
              ? const TabBar(tabs: [Tab(text: 'My Reports'), Tab(text: 'Approvals')])
              : null,
          actions: [
            IconButton(
              icon: const Icon(Icons.logout),
              tooltip: 'Sign out',
              onPressed: () => ref.read(authControllerProvider.notifier).logout(),
            ),
          ],
        ),
        body: showApprovals
            ? const TabBarView(children: [_MyReportsTab(), _ApprovalsTab()])
            : const _MyReportsTab(),
        floatingActionButton: FloatingActionButton.extended(
          onPressed: () => Navigator.of(context).push(
            MaterialPageRoute(builder: (_) => const CreateReportScreen()),
          ),
          icon: const Icon(Icons.add),
          label: const Text('New report'),
        ),
      ),
    );
  }
}

class _MyReportsTab extends ConsumerWidget {
  const _MyReportsTab();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final reportsAsync = ref.watch(myReportsProvider);
    return reportsAsync.when(
      loading: () => const Center(child: CircularProgressIndicator()),
      error: (e, _) => Center(child: Text('Could not load reports: $e')),
      data: (reports) {
        if (reports.isEmpty) {
          return const Center(child: Text('No expense reports yet. Tap "New report" to create one.'));
        }
        return RefreshIndicator(
          onRefresh: () => ref.refresh(myReportsProvider.future),
          child: ListView.builder(
            itemCount: reports.length,
            itemBuilder: (context, index) => _ReportListTile(report: reports[index]),
          ),
        );
      },
    );
  }
}

class _ApprovalsTab extends ConsumerWidget {
  const _ApprovalsTab();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final reportsAsync = ref.watch(approvalQueueProvider);
    return reportsAsync.when(
      loading: () => const Center(child: CircularProgressIndicator()),
      error: (e, _) => Center(child: Text('Could not load approvals: $e')),
      data: (reports) {
        if (reports.isEmpty) {
          return const Center(child: Text('Nothing waiting on your approval right now.'));
        }
        return RefreshIndicator(
          onRefresh: () => ref.refresh(approvalQueueProvider.future),
          child: ListView.builder(
            itemCount: reports.length,
            itemBuilder: (context, index) => _ReportListTile(report: reports[index]),
          ),
        );
      },
    );
  }
}

class _ReportListTile extends StatelessWidget {
  final ExpenseReport report;

  const _ReportListTile({required this.report});

  @override
  Widget build(BuildContext context) {
    return ListTile(
      title: Text(report.title),
      subtitle: Text('${report.userFullName} · ${report.status.label}'),
      trailing: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        crossAxisAlignment: CrossAxisAlignment.end,
        children: [
          Text(Money.format(report.totalAmountCents, report.currency)),
          if (report.hasPolicyViolation)
            Icon(Icons.warning_amber, color: Colors.orange.shade800, size: 16),
        ],
      ),
      onTap: () => Navigator.of(context).push(
        MaterialPageRoute(builder: (_) => ReportDetailScreen(reportId: report.id)),
      ),
    );
  }
}
