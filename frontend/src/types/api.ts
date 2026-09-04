export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  details?: string[];
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  userId: number;
  username: string;
  roles: string[];
}

export interface ExpenseLineDto {
  id: number;
  categoryId: number;
  categoryName: string;
  description: string | null;
  amountCents: number;
  currency: string;
  expenseDate: string;
  policyEvaluated: boolean;
  policyViolation: boolean;
  policyLimitCentsSnapshot: number | null;
  policyEvaluatedAt: string | null;
  receiptCount: number;
}

export interface ExpenseReportDto {
  id: number;
  userId: number;
  userFullName: string;
  title: string;
  currency: string;
  totalAmountCents: number;
  hasPolicyViolation: boolean;
  status: string;
  submittedAt: string | null;
  managerDecidedAt: string | null;
  financeDecidedAt: string | null;
  paidAt: string | null;
  lines: ExpenseLineDto[];
}

export interface ExpenseCategoryDto {
  id: number;
  code: string;
  name: string;
  description: string | null;
}

export interface SpendingPolicyDto {
  id: number;
  categoryId: number;
  categoryCode: string;
  roleId: number | null;
  roleName: string | null;
  period: string;
  limitAmountCents: number;
  currency: string;
  effectiveFrom: string;
  effectiveTo: string | null;
}
