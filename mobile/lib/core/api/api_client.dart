import 'dart:convert';
import 'dart:io';
import 'package:http/http.dart' as http;
import 'api_exception.dart';
import 'token_storage.dart';

/// Base URL of the Spring Boot backend. Override at build/run time with:
///   flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080
const String _defaultBaseUrl = 'http://10.0.2.2:8080'; // Android emulator -> host loopback

/// Thin HTTP client wrapper. Every screen in this app talks to the Spring
/// Boot REST API - never to Postgres directly - exactly like the Next.js web client.
class ApiClient {
  final String baseUrl;
  final TokenStorage tokenStorage;
  final http.Client _http;

  ApiClient({
    this.baseUrl = const String.fromEnvironment(
      'API_BASE_URL',
      defaultValue: _defaultBaseUrl,
    ),
    TokenStorage? tokenStorage,
    http.Client? httpClient,
  })  : tokenStorage = tokenStorage ?? TokenStorage(),
        _http = httpClient ?? http.Client();

  Future<Map<String, String>> _headers({bool auth = true}) async {
    final headers = {'Content-Type': 'application/json'};
    if (auth) {
      final token = await tokenStorage.readAccessToken();
      if (token != null) headers['Authorization'] = 'Bearer $token';
    }
    return headers;
  }

  Future<dynamic> get(String path, {bool auth = true}) async {
    final res = await _http.get(Uri.parse('$baseUrl$path'), headers: await _headers(auth: auth));
    return _decode(res);
  }

  Future<dynamic> post(String path, {Object? body, bool auth = true}) async {
    final res = await _http.post(
      Uri.parse('$baseUrl$path'),
      headers: await _headers(auth: auth),
      body: body != null ? jsonEncode(body) : null,
    );
    return _decode(res);
  }

  Future<dynamic> put(String path, {Object? body, bool auth = true}) async {
    final res = await _http.put(
      Uri.parse('$baseUrl$path'),
      headers: await _headers(auth: auth),
      body: body != null ? jsonEncode(body) : null,
    );
    return _decode(res);
  }

  Future<dynamic> delete(String path, {bool auth = true}) async {
    final res = await _http.delete(Uri.parse('$baseUrl$path'), headers: await _headers(auth: auth));
    return _decode(res);
  }

  /// Uploads a receipt file as multipart/form-data, matching
  /// ReceiptController#attach's `@RequestParam("file") MultipartFile file`.
  Future<dynamic> uploadFile(String path, {required File file, required String fieldName}) async {
    final uri = Uri.parse('$baseUrl$path');
    final request = http.MultipartRequest('POST', uri);
    final token = await tokenStorage.readAccessToken();
    if (token != null) request.headers['Authorization'] = 'Bearer $token';
    request.files.add(await http.MultipartFile.fromPath(fieldName, file.path));
    final streamed = await _http.send(request);
    final res = await http.Response.fromStream(streamed);
    return _decode(res);
  }

  dynamic _decode(http.Response res) {
    if (res.statusCode >= 200 && res.statusCode < 300) {
      if (res.body.isEmpty) return null;
      return jsonDecode(res.body);
    }
    String message = 'Request failed with status ${res.statusCode}';
    try {
      final body = jsonDecode(res.body) as Map<String, dynamic>;
      message = body['message'] as String? ?? message;
    } catch (_) {
      // non-JSON error body, keep the default message
    }
    throw ApiException(statusCode: res.statusCode, message: message);
  }
}
