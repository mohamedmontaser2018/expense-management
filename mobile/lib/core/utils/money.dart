import 'package:intl/intl.dart';

/// Formats integer cents (the wire format used by every backend DTO field
/// ending in `Cents`) as a human amount, e.g. 123456 -> "1,234.56".
class Money {
  Money._();

  static final _format = NumberFormat('#,##0.00', 'en_US');

  static String format(int cents, String currency) {
    final major = cents / 100;
    return '${_format.format(major)} $currency';
  }

  /// Parses a user-typed decimal amount (e.g. "125.50") into integer cents.
  /// Returns null if the input isn't a valid non-negative amount.
  static int? parseToCents(String input) {
    final trimmed = input.trim();
    if (trimmed.isEmpty) return null;
    final value = double.tryParse(trimmed);
    if (value == null || value < 0) return null;
    return (value * 100).round();
  }
}
