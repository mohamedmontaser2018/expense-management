/// Mirrors the backend's error body shape (com.expensemgmt.exception.ApiException
/// subclasses, rendered by GlobalExceptionHandler) so the app can surface the
/// real backend rejection reason (e.g. a policy violation, a forbidden
/// transition) instead of a generic "something went wrong".
class ApiException implements Exception {
  final int statusCode;
  final String message;

  ApiException({required this.statusCode, required this.message});

  @override
  String toString() => message;
}
