import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../data/category_repository.dart';
import '../domain/expense_category.dart';

final categoryRepositoryProvider = Provider<CategoryRepository>((ref) {
  return CategoryRepository(apiClient: ref.watch(apiClientProvider));
});

final categoriesProvider = FutureProvider<List<ExpenseCategory>>((ref) {
  return ref.watch(categoryRepositoryProvider).listAll();
});
