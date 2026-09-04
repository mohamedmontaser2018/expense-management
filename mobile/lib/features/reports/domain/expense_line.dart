class ExpenseLine {
  final int id;
  final int categoryId;
  final String categoryName;
  final String? description;
  final int amountCents;
  final String currency;
  final DateTime expenseDate;
  final bool policyEvaluated;
  final bool policyViolation;
  final int? policyLimitCentsSnapshot;
  final int receiptCount;

  const ExpenseLine({
    required this.id,
    required this.categoryId,
    required this.categoryName,
    this.description,
    required this.amountCents,
    required this.currency,
    required this.expenseDate,
    required this.policyEvaluated,
    required this.policyViolation,
    this.policyLimitCentsSnapshot,
    required this.receiptCount,
  });

  factory ExpenseLine.fromJson(Map<String, dynamic> json) {
    return ExpenseLine(
      id: json['id'] as int,
      categoryId: json['categoryId'] as int,
      categoryName: json['categoryName'] as String,
      description: json['description'] as String?,
      amountCents: json['amountCents'] as int,
      currency: json['currency'] as String,
      expenseDate: DateTime.parse(json['expenseDate'] as String),
      policyEvaluated: json['policyEvaluated'] as bool? ?? false,
      policyViolation: json['policyViolation'] as bool? ?? false,
      policyLimitCentsSnapshot: json['policyLimitCentsSnapshot'] as int?,
      receiptCount: json['receiptCount'] as int? ?? 0,
    );
  }
}
