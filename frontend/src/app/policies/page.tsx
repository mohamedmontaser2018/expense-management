"use client";

import { useEffect, useState } from "react";
import RequireAuth from "@/components/RequireAuth";
import ErrorBanner from "@/components/ErrorBanner";
import { listPolicies } from "@/services/expenseService";
import { SpendingPolicyDto } from "@/types/api";
import { formatCents } from "@/utils/money";
import { ApiError } from "@/utils/apiError";

function PoliciesPageContent() {
  const [policies, setPolicies] = useState<SpendingPolicyDto[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    listPolicies()
      .then(setPolicies)
      .catch((err) => setError(err instanceof ApiError ? err.userMessage : "Failed to load policies"));
  }, []);

  return (
    <div className="mx-auto max-w-3xl p-8">
      <h1 className="mb-2 text-2xl font-semibold text-gray-900">Spending Policies</h1>
      <p className="mb-6 text-sm text-gray-500">
        Data-driven limits by category (and optionally role). Editing a limit here never changes
        an already-submitted expense line - each line freezes its own policy evaluation snapshot
        at submission time.
      </p>
      <ErrorBanner message={error} />
      <div className="overflow-hidden rounded border border-gray-200 bg-white">
        <table className="w-full text-sm">
          <thead className="bg-gray-50 text-left text-gray-500">
            <tr>
              <th className="px-4 py-2">Category</th>
              <th className="px-4 py-2">Role</th>
              <th className="px-4 py-2">Period</th>
              <th className="px-4 py-2">Limit</th>
            </tr>
          </thead>
          <tbody>
            {policies.map((p) => (
              <tr key={p.id} className="border-t border-gray-100">
                <td className="px-4 py-2">{p.categoryCode}</td>
                <td className="px-4 py-2">{p.roleName || "All roles"}</td>
                <td className="px-4 py-2">{p.period}</td>
                <td className="px-4 py-2">{formatCents(p.limitAmountCents, p.currency)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export default function PoliciesPage() {
  return (
    <RequireAuth>
      <PoliciesPageContent />
    </RequireAuth>
  );
}
