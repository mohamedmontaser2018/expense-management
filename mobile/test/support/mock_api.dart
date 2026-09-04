import 'dart:convert';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

/// Builds a [MockClient] that routes requests by "METHOD path[?query]" to a
/// canned JSON response, so tests exercise the real ApiClient/repository/
/// controller code paths against a fake transport instead of a real backend -
/// the mobile app never connects to Postgres, and neither should its tests.
http.Client buildMockHttpClient(
  Map<String, Object?> routes, {
  Map<String, int>? statusOverrides,
}) {
  return MockClient((request) async {
    final withQuery = '${request.method} ${request.url.path}${request.url.query.isNotEmpty ? '?${request.url.query}' : ''}';
    final withoutQuery = '${request.method} ${request.url.path}';
    final matchedKey = routes.keys.firstWhere(
      (k) => k == withQuery || k == withoutQuery,
      orElse: () => '',
    );
    if (matchedKey.isEmpty) {
      return http.Response(
        jsonEncode({'status': 404, 'message': 'No mock route for $withQuery'}),
        404,
      );
    }
    final status = statusOverrides?[matchedKey] ?? 200;
    return http.Response(jsonEncode(routes[matchedKey]), status);
  });
}
