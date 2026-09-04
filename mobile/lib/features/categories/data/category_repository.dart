import '../../../core/api/api_client.dart';
import '../domain/expense_category.dart';

class CategoryRepository {
  final ApiClient apiClient;

  CategoryRepository({required this.apiClient});

  Future<List<ExpenseCategory>> listAll() async {
    final response = await apiClient.get('/api/categories') as List<dynamic>;
    return response.map((e) => ExpenseCategory.fromJson(e as Map<String, dynamic>)).toList();
  }
}
