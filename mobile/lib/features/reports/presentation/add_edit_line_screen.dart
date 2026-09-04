import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/utils/money.dart';
import '../../categories/presentation/categories_provider.dart';
import '../domain/expense_line.dart';
import 'report_detail_controller.dart';

/// Add mode when [existingLine] is null, edit mode otherwise.
class AddEditLineScreen extends ConsumerStatefulWidget {
  final int reportId;
  final String reportCurrency;
  final ExpenseLine? existingLine;

  const AddEditLineScreen({super.key, required this.reportId, required this.reportCurrency, this.existingLine});

  @override
  ConsumerState<AddEditLineScreen> createState() => _AddEditLineScreenState();
}

class _AddEditLineScreenState extends ConsumerState<AddEditLineScreen> {
  late final TextEditingController _descriptionController;
  late final TextEditingController _amountController;
  int? _categoryId;
  late DateTime _expenseDate;
  bool _submitting = false;
  String? _error;

  bool get _isEdit => widget.existingLine != null;

  @override
  void initState() {
    super.initState();
    final line = widget.existingLine;
    _descriptionController = TextEditingController(text: line?.description ?? '');
    _amountController = TextEditingController(
      text: line == null ? '' : (line.amountCents / 100).toStringAsFixed(2),
    );
    _categoryId = line?.categoryId;
    _expenseDate = line?.expenseDate ?? DateTime.now();
  }

  @override
  void dispose() {
    _descriptionController.dispose();
    _amountController.dispose();
    super.dispose();
  }

  Future<void> _pickDate() async {
    final picked = await showDatePicker(
      context: context,
      initialDate: _expenseDate,
      firstDate: DateTime.now().subtract(const Duration(days: 365)),
      lastDate: DateTime.now(),
    );
    if (picked != null) setState(() => _expenseDate = picked);
  }

  Future<void> _save() async {
    final categoryId = _categoryId;
    final amountCents = Money.parseToCents(_amountController.text);
    if (categoryId == null) {
      setState(() => _error = 'Choose a category.');
      return;
    }
    if (amountCents == null || amountCents <= 0) {
      setState(() => _error = 'Enter a valid amount greater than zero.');
      return;
    }

    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      final controller = ref.read(reportDetailProvider(widget.reportId).notifier);
      final description = _descriptionController.text.trim();
      if (_isEdit) {
        await controller.updateLine(
          widget.existingLine!.id,
          categoryId: categoryId,
          description: description.isEmpty ? null : description,
          amountCents: amountCents,
          currency: widget.reportCurrency,
          expenseDate: _expenseDate,
        );
      } else {
        await controller.addLine(
          categoryId: categoryId,
          description: description.isEmpty ? null : description,
          amountCents: amountCents,
          currency: widget.reportCurrency,
          expenseDate: _expenseDate,
        );
      }
      final state = ref.read(reportDetailProvider(widget.reportId));
      if (state.hasError) {
        final err = state.error;
        setState(() => _error = err is ApiException ? err.message : 'Could not save the expense line.');
        return;
      }
      if (mounted) Navigator.of(context).pop();
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final categoriesAsync = ref.watch(categoriesProvider);

    return Scaffold(
      appBar: AppBar(title: Text(_isEdit ? 'Edit Expense Line' : 'Add Expense Line')),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            if (_error != null) ...[
              Text(_error!, style: TextStyle(color: Colors.red.shade700)),
              const SizedBox(height: 12),
            ],
            categoriesAsync.when(
              loading: () => const LinearProgressIndicator(),
              error: (e, _) => Text('Could not load categories: $e', style: TextStyle(color: Colors.red.shade700)),
              data: (categories) => DropdownButtonFormField<int>(
                value: categories.any((c) => c.id == _categoryId) ? _categoryId : null,
                decoration: const InputDecoration(labelText: 'Category'),
                items: categories
                    .map((c) => DropdownMenuItem(value: c.id, child: Text(c.name)))
                    .toList(),
                onChanged: (value) => setState(() => _categoryId = value),
              ),
            ),
            const SizedBox(height: 16),
            TextField(
              controller: _amountController,
              decoration: InputDecoration(labelText: 'Amount (${widget.reportCurrency})'),
              keyboardType: const TextInputType.numberWithOptions(decimal: true),
            ),
            const SizedBox(height: 16),
            TextField(
              controller: _descriptionController,
              decoration: const InputDecoration(labelText: 'Description (optional)'),
              maxLines: 2,
            ),
            const SizedBox(height: 16),
            ListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text('Expense date'),
              subtitle: Text('${_expenseDate.year}-${_expenseDate.month.toString().padLeft(2, '0')}-${_expenseDate.day.toString().padLeft(2, '0')}'),
              trailing: const Icon(Icons.calendar_month),
              onTap: _pickDate,
            ),
            const SizedBox(height: 24),
            FilledButton(
              onPressed: _submitting ? null : _save,
              child: _submitting
                  ? const SizedBox(
                      height: 18,
                      width: 18,
                      child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                    )
                  : Text(_isEdit ? 'Save changes' : 'Add line'),
            ),
          ],
        ),
      ),
    );
  }
}
