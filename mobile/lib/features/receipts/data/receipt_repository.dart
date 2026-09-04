import 'dart:io';
import '../../../core/api/api_client.dart';
import '../domain/receipt.dart';

class ReceiptRepository {
  final ApiClient apiClient;

  ReceiptRepository({required this.apiClient});

  Future<List<Receipt>> listForLine(int lineId) async {
    final response = await apiClient.get('/api/lines/$lineId/receipts') as List<dynamic>;
    return response.map((e) => Receipt.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<Receipt> attach(int lineId, File file) async {
    final json = await apiClient.uploadFile(
      '/api/lines/$lineId/receipts',
      file: file,
      fieldName: 'file',
    ) as Map<String, dynamic>;
    return Receipt.fromJson(json);
  }
}
