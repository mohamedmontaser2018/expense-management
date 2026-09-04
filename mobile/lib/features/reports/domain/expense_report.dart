import '../../authentication/domain/auth_session.dart';
import 'expense_line.dart';

enum ExpenseReportStatus {
  draft,
  submitted,
  managerApproved,
  managerRejected,
  financeApproved,
  financeRejected,
  paid;

  static ExpenseReportStatus fromWire(String value) {
    switch (value) {
      case 'DRAFT':
        return ExpenseReportStatus.draft;
      case 'SUBMITTED':
        return ExpenseReportStatus.submitted;
      case 'MANAGER_APPROVED':
        return ExpenseReportStatus.managerApproved;
      case 'MANAGER_REJECTED':
        return ExpenseReportStatus.managerRejected;
      case 'FINANCE_APPROVED':
        return ExpenseReportStatus.financeApproved;
      case 'FINANCE_REJECTED':
        return ExpenseReportStatus.financeRejected;
      case 'PAID':
        return ExpenseReportStatus.paid;
      default:
        throw ArgumentError('Unknown expense report status: $value');
    }
  }

  String get label {
    switch (this) {
      case ExpenseReportStatus.draft:
        return 'Draft';
      case ExpenseReportStatus.submitted:
        return 'Submitted';
      case ExpenseReportStatus.managerApproved:
        return 'Manager Approved';
      case ExpenseReportStatus.managerRejected:
        return 'Manager Rejected';
      case ExpenseReportStatus.financeApproved:
        return 'Finance Approved';
      case ExpenseReportStatus.financeRejected:
        return 'Finance Rejected';
      case ExpenseReportStatus.paid:
        return 'Paid';
    }
  }
}

class ExpenseReport {
  final int id;
  final int userId;
  final String userFullName;
  final String title;
  final String currency;
  final int totalAmountCents;
  final bool hasPolicyViolation;
  final ExpenseReportStatus status;
  final DateTime? submittedAt;
  final DateTime? managerDecidedAt;
  final DateTime? financeDecidedAt;
  final DateTime? paidAt;
  final List<ExpenseLine> lines;

  const ExpenseReport({
    required this.id,
    required this.userId,
    required this.userFullName,
    required this.title,
    required this.currency,
    required this.totalAmountCents,
    required this.hasPolicyViolation,
    required this.status,
    this.submittedAt,
    this.managerDecidedAt,
    this.financeDecidedAt,
    this.paidAt,
    required this.lines,
  });

  factory ExpenseReport.fromJson(Map<String, dynamic> json) {
    return ExpenseReport(
      id: json['id'] as int,
      userId: json['userId'] as int,
      userFullName: json['userFullName'] as String? ?? '',
      title: json['title'] as String,
      currency: json['currency'] as String,
      totalAmountCents: json['totalAmountCents'] as int? ?? 0,
      hasPolicyViolation: json['hasPolicyViolation'] as bool? ?? false,
      status: ExpenseReportStatus.fromWire(json['status'] as String),
      submittedAt: _parseNullable(json['submittedAt']),
      managerDecidedAt: _parseNullable(json['managerDecidedAt']),
      financeDecidedAt: _parseNullable(json['financeDecidedAt']),
      paidAt: _parseNullable(json['paidAt']),
      lines: (json['lines'] as List<dynamic>? ?? const [])
          .map((e) => ExpenseLine.fromJson(e as Map<String, dynamic>))
          .toList(),
    );
  }

  static DateTime? _parseNullable(dynamic value) => value == null ? null : DateTime.parse(value as String);

  /// Mirrors ExpenseReportValidationService#assertEditable: only the owner,
  /// only while DRAFT.
  bool canEditLines(AuthSession session) => status == ExpenseReportStatus.draft && userId == session.userId;

  /// Mirrors ExpenseReportValidationService#assertSubmittable.
  bool canSubmit(AuthSession session) => canEditLines(session) && lines.isNotEmpty;

  /// Mirrors ExpenseReportService#managerDecision's guarded SUBMITTED -> * transition.
  bool canManagerDecide(AuthSession session) => session.isManager && status == ExpenseReportStatus.submitted;

  /// Mirrors ExpenseReportService#financeDecision's guarded MANAGER_APPROVED -> * transition.
  bool canFinanceDecide(AuthSession session) => session.isFinance && status == ExpenseReportStatus.managerApproved;

  /// Mirrors ExpenseReportService#pay: payable straight from MANAGER_APPROVED
  /// only when clean, otherwise it must have already reached FINANCE_APPROVED.
  bool canPay(AuthSession session) {
    if (!session.isFinance) return false;
    if (status == ExpenseReportStatus.financeApproved) return true;
    return status == ExpenseReportStatus.managerApproved && !hasPolicyViolation;
  }
}
