class AuthSession {
  final int userId;
  final String username;
  final List<String> roles;

  const AuthSession({required this.userId, required this.username, required this.roles});

  bool hasRole(String role) => roles.contains(role);

  bool get isManager => hasRole('MANAGER');
  bool get isFinance => hasRole('FINANCE');
  bool get isAdmin => hasRole('ADMIN');

  /// Managers/finance/admins also review other people's reports, so the
  /// "Approvals" tab is only meaningful for them.
  bool get canReviewApprovals => isManager || isFinance || isAdmin;
}
