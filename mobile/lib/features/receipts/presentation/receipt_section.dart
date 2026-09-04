import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:image_picker/image_picker.dart';
import '../../../core/api/api_exception.dart';
import 'receipts_provider.dart';

/// Embedded in an expense line's expanded row: lists attached receipts and,
/// when [canAttach] (report still DRAFT and owned by the current user),
/// offers a camera/gallery picker that uploads straight to
/// POST /api/lines/{lineId}/receipts.
class ReceiptSection extends ConsumerWidget {
  final int lineId;
  final bool canAttach;

  const ReceiptSection({super.key, required this.lineId, required this.canAttach});

  Future<void> _pickAndUpload(BuildContext context, WidgetRef ref, ImageSource source) async {
    final picker = ImagePicker();
    final XFile? picked = await picker.pickImage(source: source, imageQuality: 85);
    if (picked == null) return;
    await ref.read(receiptUploadControllerProvider(lineId).notifier).attach(File(picked.path));
    final state = ref.read(receiptUploadControllerProvider(lineId));
    if (state.hasError && context.mounted) {
      final err = state.error;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(err is ApiException ? err.message : 'Could not attach receipt.')),
      );
    }
  }

  void _showSourcePicker(BuildContext context, WidgetRef ref) {
    showModalBottomSheet<void>(
      context: context,
      builder: (sheetContext) => SafeArea(
        child: Wrap(
          children: [
            ListTile(
              leading: const Icon(Icons.photo_camera),
              title: const Text('Take a photo'),
              onTap: () {
                Navigator.of(sheetContext).pop();
                _pickAndUpload(context, ref, ImageSource.camera);
              },
            ),
            ListTile(
              leading: const Icon(Icons.photo_library),
              title: const Text('Choose from gallery'),
              onTap: () {
                Navigator.of(sheetContext).pop();
                _pickAndUpload(context, ref, ImageSource.gallery);
              },
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final receiptsAsync = ref.watch(receiptsForLineProvider(lineId));
    final uploading = ref.watch(receiptUploadControllerProvider(lineId)).isLoading;

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          receiptsAsync.when(
            loading: () => const Padding(
              padding: EdgeInsets.symmetric(vertical: 8),
              child: LinearProgressIndicator(),
            ),
            error: (e, _) => Text('Could not load receipts', style: TextStyle(color: Colors.red.shade700)),
            data: (receipts) {
              if (receipts.isEmpty) {
                return const Text('No receipts attached yet.', style: TextStyle(color: Colors.grey));
              }
              return Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: receipts
                    .map((r) => Row(
                          children: [
                            const Icon(Icons.receipt, size: 16),
                            const SizedBox(width: 6),
                            Expanded(child: Text(r.fileName, overflow: TextOverflow.ellipsis)),
                          ],
                        ))
                    .toList(),
              );
            },
          ),
          if (canAttach) ...[
            const SizedBox(height: 4),
            TextButton.icon(
              onPressed: uploading ? null : () => _showSourcePicker(context, ref),
              icon: uploading
                  ? const SizedBox(height: 14, width: 14, child: CircularProgressIndicator(strokeWidth: 2))
                  : const Icon(Icons.add_a_photo, size: 18),
              label: const Text('Attach receipt'),
            ),
          ],
        ],
      ),
    );
  }
}
