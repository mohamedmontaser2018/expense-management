import 'dart:io';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../data/receipt_repository.dart';
import '../domain/receipt.dart';

final receiptRepositoryProvider = Provider<ReceiptRepository>((ref) {
  return ReceiptRepository(apiClient: ref.watch(apiClientProvider));
});

final receiptsForLineProvider = FutureProvider.autoDispose.family<List<Receipt>, int>((ref, lineId) {
  return ref.watch(receiptRepositoryProvider).listForLine(lineId);
});

class ReceiptUploadController extends AutoDisposeFamilyAsyncNotifier<void, int> {
  @override
  Future<void> build(int arg) async {}

  Future<void> attach(File file) async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(() async {
      await ref.read(receiptRepositoryProvider).attach(arg, file);
      ref.invalidate(receiptsForLineProvider(arg));
    });
  }
}

final receiptUploadControllerProvider =
    AsyncNotifierProvider.autoDispose.family<ReceiptUploadController, void, int>(ReceiptUploadController.new);
