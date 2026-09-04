import '../../../core/api/api_client.dart';
import '../../../core/api/token_storage.dart';
import '../domain/auth_session.dart';

class AuthRepository {
  final ApiClient apiClient;
  final TokenStorage tokenStorage;

  AuthRepository({required this.apiClient, required this.tokenStorage});

  Future<AuthSession> login(String username, String password) async {
    final response = await apiClient.post(
      '/api/auth/login',
      body: {'username': username, 'password': password},
      auth: false,
    ) as Map<String, dynamic>;

    final accessToken = response['accessToken'] as String;
    final refreshToken = response['refreshToken'] as String;
    final userId = response['userId'] as int;
    final actualUsername = response['username'] as String;
    final roles = List<String>.from(response['roles'] as List);

    await tokenStorage.saveSession(
      accessToken: accessToken,
      refreshToken: refreshToken,
      userId: userId,
      username: actualUsername,
      roles: roles,
    );

    return AuthSession(userId: userId, username: actualUsername, roles: roles);
  }

  Future<AuthSession?> restoreSession() async {
    final token = await tokenStorage.readAccessToken();
    if (token == null) return null;
    final userId = await tokenStorage.readUserId();
    final username = await tokenStorage.readUsername();
    if (userId == null || username == null) return null;
    final roles = await tokenStorage.readRoles();
    return AuthSession(userId: userId, username: username, roles: roles);
  }

  Future<void> logout() => tokenStorage.clear();
}
