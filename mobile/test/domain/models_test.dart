import 'package:flutter_test/flutter_test.dart';
import 'package:mobile/features/authentication/domain/auth_session.dart';
import 'package:mobile/features/reports/domain/expense_line.dart';
import 'package:mobile/features/reports/domain/expense_report.dart';

Map<String, dynamic> _lineJson({
  int id = 1,
  bool policyViolation = false,
}) {
  return {
    'id': id,
    'categoryId': 1,
    'categoryName': 'Hotel / Lodging',
    'description': 'Marriott Cairo',
    'amountCents': 250000,
    'currency': 'EGP',
    'expenseDate': '2026-08-20',
    'policyEvaluated': true,
    'policyViolation': policyViolation,
    'policyLimitCentsSnapshot': 300000,
    'policyEvaluatedAt': '2026-08-21T10:00:00Z',
    'receiptCount': 1,
  };
}

Map<String, dynamic> _reportJson({
  int id = 10,
  int userId = 2,
  String status = 'DRAFT',
  bool hasPolicyViolation = false,
  List<Map<String, dynamic>>? lines,
}) {
  return {
    'id': id,
    'userId': userId,
    'userFullName': 'Employee One',
    'title': 'Cairo client visit',
    'currency': 'EGP',
    'totalAmountCents': 250000,
    'hasPolicyViolation': hasPolicyViolation,
    'status': status,
    'submittedAt': null,
    'managerDecidedAt': null,
    'financeDecidedAt': null,
    'paidAt': null,
    'lines': lines ?? [_lineJson()],
  };
}

void main() {
  group('ExpenseLine.fromJson', () {
    test('parses a policy-evaluated line', () {
      final line = ExpenseLine.fromJson(_lineJson(policyViolation: true));

      expect(line.categoryName, 'Hotel / Lodging');
      expect(line.amountCents, 250000);
      expect(line.policyViolation, isTrue);
      expect(line.policyLimitCentsSnapshot, 300000);
      expect(line.expenseDate, DateTime.parse('2026-08-20'));
    });
  });

  group('ExpenseReport.fromJson', () {
    test('parses nested lines and nullable decision timestamps', () {
      final report = ExpenseReport.fromJson(_reportJson());

      expect(report.title, 'Cairo client visit');
      expect(report.status, ExpenseReportStatus.draft);
      expect(report.lines, hasLength(1));
      expect(report.submittedAt, isNull);
    });
  });

  group('ExpenseReport permission rules', () {
    const owner = AuthSession(userId: 2, username: 'employee1', roles: ['EMPLOYEE']);
    const otherEmployee = AuthSession(userId: 99, username: 'employee2', roles: ['EMPLOYEE']);
    const manager = AuthSession(userId: 5, username: 'manager1', roles: ['MANAGER']);
    const finance = AuthSession(userId: 6, username: 'finance1', roles: ['FINANCE']);

    test('only the owner can edit a DRAFT report, and only while DRAFT', () {
      final draft = ExpenseReport.fromJson(_reportJson(status: 'DRAFT'));
      final submitted = ExpenseReport.fromJson(_reportJson(status: 'SUBMITTED'));

      expect(draft.canEditLines(owner), isTrue);
      expect(draft.canEditLines(otherEmployee), isFalse);
      expect(submitted.canEditLines(owner), isFalse);
    });

    test('cannot submit a DRAFT report with no lines', () {
      final empty = ExpenseReport.fromJson(_reportJson(status: 'DRAFT', lines: []));
      final withLines = ExpenseReport.fromJson(_reportJson(status: 'DRAFT'));

      expect(empty.canSubmit(owner), isFalse);
      expect(withLines.canSubmit(owner), isTrue);
    });

    test('only a manager may decide a SUBMITTED report, mirroring the guarded SUBMITTED transition', () {
      final submitted = ExpenseReport.fromJson(_reportJson(status: 'SUBMITTED'));
      final draft = ExpenseReport.fromJson(_reportJson(status: 'DRAFT'));

      expect(submitted.canManagerDecide(manager), isTrue);
      expect(submitted.canManagerDecide(owner), isFalse);
      expect(draft.canManagerDecide(manager), isFalse);
    });

    test('only finance may decide a MANAGER_APPROVED report', () {
      final managerApproved = ExpenseReport.fromJson(_reportJson(status: 'MANAGER_APPROVED'));

      expect(managerApproved.canFinanceDecide(finance), isTrue);
      expect(managerApproved.canFinanceDecide(manager), isFalse);
    });

    test('a clean report is payable straight from MANAGER_APPROVED', () {
      final clean = ExpenseReport.fromJson(_reportJson(status: 'MANAGER_APPROVED', hasPolicyViolation: false));

      expect(clean.canPay(finance), isTrue);
    });

    test('a violating report is NOT payable at MANAGER_APPROVED - it must reach FINANCE_APPROVED first', () {
      final violating = ExpenseReport.fromJson(_reportJson(status: 'MANAGER_APPROVED', hasPolicyViolation: true));
      final approved = ExpenseReport.fromJson(_reportJson(status: 'FINANCE_APPROVED', hasPolicyViolation: true));

      expect(violating.canPay(finance), isFalse);
      expect(approved.canPay(finance), isTrue);
    });

    test('only finance can ever pay, regardless of status', () {
      final approved = ExpenseReport.fromJson(_reportJson(status: 'FINANCE_APPROVED'));

      expect(approved.canPay(manager), isFalse);
      expect(approved.canPay(owner), isFalse);
    });
  });

  group('AuthSession role helpers', () {
    test('canReviewApprovals is true for manager, finance or admin, false for a plain employee', () {
      expect(const AuthSession(userId: 1, username: 'm', roles: ['MANAGER']).canReviewApprovals, isTrue);
      expect(const AuthSession(userId: 1, username: 'f', roles: ['FINANCE']).canReviewApprovals, isTrue);
      expect(const AuthSession(userId: 1, username: 'a', roles: ['ADMIN']).canReviewApprovals, isTrue);
      expect(const AuthSession(userId: 1, username: 'e', roles: ['EMPLOYEE']).canReviewApprovals, isFalse);
    });
  });
}
