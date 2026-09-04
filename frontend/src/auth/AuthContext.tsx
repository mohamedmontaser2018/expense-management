"use client";

import { createContext, useCallback, useEffect, useState, ReactNode } from "react";
import { login as loginApi } from "@/services/authService";
import { getAccessToken, setTokens } from "@/services/apiClient";

interface AuthUser {
  userId: number;
  username: string;
  roles: string[];
}

interface AuthContextValue {
  user: AuthUser | null;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
}

export const AuthContext = createContext<AuthContextValue>({
  user: null,
  loading: true,
  login: async () => {},
  logout: () => {},
});

const USER_KEY = "expense_mgmt_user";

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = getAccessToken();
    const raw = typeof window !== "undefined" ? window.localStorage.getItem(USER_KEY) : null;
    if (token && raw) {
      try {
        setUser(JSON.parse(raw));
      } catch {
        // ignore parse failure
      }
    }
    setLoading(false);
  }, []);

  const login = useCallback(async (username: string, password: string) => {
    const response = await loginApi(username, password);
    setTokens(response.accessToken, response.refreshToken);
    const authUser: AuthUser = { userId: response.userId, username: response.username, roles: response.roles };
    window.localStorage.setItem(USER_KEY, JSON.stringify(authUser));
    setUser(authUser);
  }, []);

  const logout = useCallback(() => {
    setTokens(null, null);
    window.localStorage.removeItem(USER_KEY);
    setUser(null);
  }, []);

  return <AuthContext.Provider value={{ user, loading, login, logout }}>{children}</AuthContext.Provider>;
}
