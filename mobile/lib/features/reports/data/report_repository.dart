import '../../../core/api/api_client.dart';
import '../domain/expense_report.dart';

class ReportRepository {
  final ApiClient apiClient;

  ReportRepository({required this.apiClient});

  Future<List<ExpenseReport>> list({String? status, bool? mineOnly}) async {
    final params = <String, String>{};
    if (status != null) params['status'] = status;
    if (mineOnly != null) params['mineOnly'] = mineOnly.toString();
    final query = params.isEmpty ? '' : '?${Uri(queryParameters: params).query}';
    final response = await apiClient.get('/api/reports$query') as List<dynamic>;
    return response.map((e) => ExpenseReport.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<ExpenseReport> get(int id) async {
    final json = await apiClient.get('/api/reports/$id') as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  Future<ExpenseReport> create({required String title, String? currency}) async {
    final json = await apiClient.post('/api/reports', body: {
      'title': title,
      if (currency != null) 'currency': currency,
    }) as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  Future<ExpenseReport> addLine(
    int reportId, {
    required int categoryId,
    String? description,
    required int amountCents,
    String? currency,
    required DateTime expenseDate,
  }) async {
    final json = await apiClient.post('/api/reports/$reportId/lines', body: _lineBody(
      categoryId: categoryId,
      description: description,
      amountCents: amountCents,
      currency: currency,
      expenseDate: expenseDate,
    )) as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  Future<ExpenseReport> updateLine(
    int reportId,
    int lineId, {
    required int categoryId,
    String? description,
    required int amountCents,
    String? currency,
    required DateTime expenseDate,
  }) async {
    final json = await apiClient.put('/api/reports/$reportId/lines/$lineId', body: _lineBody(
      categoryId: categoryId,
      description: description,
      amountCents: amountCents,
      currency: currency,
      expenseDate: expenseDate,
    )) as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  Map<String, dynamic> _lineBody({
    required int categoryId,
    String? description,
    required int amountCents,
    String? currency,
    required DateTime expenseDate,
  }) {
    return {
      'categoryId': categoryId,
      if (description != null) 'description': description,
      'amountCents': amountCents,
      if (currency != null) 'currency': currency,
      'expenseDate': _formatDate(expenseDate),
    };
  }

  Future<ExpenseReport> removeLine(int reportId, int lineId) async {
    final json = await apiClient.delete('/api/reports/$reportId/lines/$lineId') as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  Future<ExpenseReport> submit(int reportId) async {
    final json = await apiClient.post('/api/reports/$reportId/submit') as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  Future<ExpenseReport> managerDecision(int reportId, {required bool approve, String? comment}) async {
    final json = await apiClient.post('/api/reports/$reportId/manager-decision', body: {
      'approve': approve,
      if (comment != null) 'comment': comment,
    }) as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  Future<ExpenseReport> financeDecision(int reportId, {required bool approve, String? comment}) async {
    final json = await apiClient.post('/api/reports/$reportId/finance-decision', body: {
      'approve': approve,
      if (comment != null) 'comment': comment,
    }) as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  Future<ExpenseReport> pay(int reportId) async {
    final json = await apiClient.post('/api/reports/$reportId/pay') as Map<String, dynamic>;
    return ExpenseReport.fromJson(json);
  }

  String _formatDate(DateTime date) {
    final y = date.year.toString().padLeft(4, '0');
    final m = date.month.toString().padLeft(2, '0');
    final d = date.day.toString().padLeft(2, '0');
    return '$y-$m-$d';
  }
}
