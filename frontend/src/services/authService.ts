import { apiFetch } from "@/services/apiClient";
import { TokenResponse } from "@/types/api";

export function login(username: string, password: string): Promise<TokenResponse> {
  return apiFetch<TokenResponse>("/api/auth/login", { method: "POST", body: { username, password }, auth: false });
}
