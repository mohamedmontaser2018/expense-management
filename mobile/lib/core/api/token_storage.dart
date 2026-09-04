import 'package:shared_preferences/shared_preferences.dart';

/// Persists the JWT access/refresh tokens and lightweight session info
/// across app restarts using SharedPreferences.
class TokenStorage {
  static const _accessTokenKey = 'expmgmt_access_token';
  static const _refreshTokenKey = 'expmgmt_refresh_token';
  static const _userIdKey = 'expmgmt_user_id';
  static const _usernameKey = 'expmgmt_username';
  static const _rolesKey = 'expmgmt_roles';

  Future<void> saveSession({
    required String accessToken,
    required String refreshToken,
    required int userId,
    required String username,
    required List<String> roles,
  }) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_accessTokenKey, accessToken);
    await prefs.setString(_refreshTokenKey, refreshToken);
    await prefs.setInt(_userIdKey, userId);
    await prefs.setString(_usernameKey, username);
    await prefs.setStringList(_rolesKey, roles);
  }

  Future<String?> readAccessToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_accessTokenKey);
  }

  Future<String?> readRefreshToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_refreshTokenKey);
  }

  Future<int?> readUserId() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getInt(_userIdKey);
  }

  Future<String?> readUsername() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_usernameKey);
  }

  Future<List<String>> readRoles() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getStringList(_rolesKey) ?? const [];
  }

  Future<void> clear() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_accessTokenKey);
    await prefs.remove(_refreshTokenKey);
    await prefs.remove(_userIdKey);
    await prefs.remove(_usernameKey);
    await prefs.remove(_rolesKey);
  }
}
