class ExpenseCategory {
  final int id;
  final String code;
  final String name;
  final String? description;

  const ExpenseCategory({required this.id, required this.code, required this.name, this.description});

  factory ExpenseCategory.fromJson(Map<String, dynamic> json) {
    return ExpenseCategory(
      id: json['id'] as int,
      code: json['code'] as String,
      name: json['name'] as String,
      description: json['description'] as String?,
    );
  }
}
