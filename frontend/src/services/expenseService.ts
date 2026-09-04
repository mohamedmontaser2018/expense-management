import { apiFetch } from "@/services/apiClient";
import { ExpenseCategoryDto, ExpenseReportDto, SpendingPolicyDto } from "@/types/api";

export function listReports(params: { mineOnly?: boolean; status?: string } = {}): Promise<ExpenseReportDto[]> {
  const qs = new URLSearchParams();
  if (params.mineOnly) qs.set("mineOnly", "true");
  if (params.status) qs.set("status", params.status);
  const suffix = qs.toString() ? `?${qs.toString()}` : "";
  return apiFetch<ExpenseReportDto[]>(`/api/reports${suffix}`);
}

export function getReport(id: number): Promise<ExpenseReportDto> {
  return apiFetch<ExpenseReportDto>(`/api/reports/${id}`);
}

export function createReport(title: string, currency = "EGP"): Promise<ExpenseReportDto> {
  return apiFetch<ExpenseReportDto>("/api/reports", { method: "POST", body: { title, currency } });
}

export function addLine(reportId: number, line: {
  categoryId: number; description?: string; amountCents: number; currency?: string; expenseDate: string;
}): Promise<ExpenseReportDto> {
  return apiFetch<ExpenseReportDto>(`/api/reports/${reportId}/lines`, { method: "POST", body: line });
}

export function removeLine(reportId: number, lineId: number): Promise<ExpenseReportDto> {
  return apiFetch<ExpenseReportDto>(`/api/reports/${reportId}/lines/${lineId}`, { method: "DELETE" });
}

export function submitReport(reportId: number): Promise<ExpenseReportDto> {
  return apiFetch<ExpenseReportDto>(`/api/reports/${reportId}/submit`, { method: "POST" });
}

export function managerDecision(reportId: number, approve: boolean, comment?: string): Promise<ExpenseReportDto> {
  return apiFetch<ExpenseReportDto>(`/api/reports/${reportId}/manager-decision`, { method: "POST", body: { approve, comment } });
}

export function financeDecision(reportId: number, approve: boolean, comment?: string): Promise<ExpenseReportDto> {
  return apiFetch<ExpenseReportDto>(`/api/reports/${reportId}/finance-decision`, { method: "POST", body: { approve, comment } });
}

export function payReport(reportId: number): Promise<ExpenseReportDto> {
  return apiFetch<ExpenseReportDto>(`/api/reports/${reportId}/pay`, { method: "POST" });
}

export function listCategories(): Promise<ExpenseCategoryDto[]> {
  return apiFetch<ExpenseCategoryDto[]>("/api/categories");
}

export function listPolicies(): Promise<SpendingPolicyDto[]> {
  return apiFetch<SpendingPolicyDto[]>("/api/policies");
}
