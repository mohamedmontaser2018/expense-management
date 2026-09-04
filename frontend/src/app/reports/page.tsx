"use client";

import { FormEvent, useEffect, useState } from "react";
import Link from "next/link";
import RequireAuth from "@/components/RequireAuth";
import ErrorBanner from "@/components/ErrorBanner";
import StatusBadge from "@/components/StatusBadge";
import { useAuth } from "@/hooks/useAuth";
import { createReport, listReports } from "@/services/expenseService";
import { ExpenseReportDto } from "@/types/api";
import { formatCents } from "@/utils/money";
import { ApiError } from "@/utils/apiError";

function ReportsPageContent() {
  const { user } = useAuth();
  const [reports, setReports] = useState<ExpenseReportDto[]>([]);
  const [title, setTitle] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const isReviewer = user?.roles.some((r) => ["MANAGER", "FINANCE", "ADMIN"].includes(r));

  async function refresh() {
    setLoading(true);
    try {
      const data = await listReports(isReviewer ? {} : { mineOnly: true });
      setReports(data);
    } catch (err) {
      setError(err instanceof ApiError ? err.userMessage : "Failed to load reports");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    refresh();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function handleCreate(e: FormEvent) {
    e.preventDefault();
    if (!title.trim()) return;
    setError(null);
    try {
      await createReport(title.trim());
      setTitle("");
      await refresh();
    } catch (err) {
      setError(err instanceof ApiError ? err.userMessage : "Failed to create report");
    }
  }

  return (
    <div className="mx-auto max-w-4xl p-8">
      <h1 className="mb-6 text-2xl font-semibold text-gray-900">
        {isReviewer ? "All Expense Reports" : "My Expense Reports"}
      </h1>
      <ErrorBanner message={error} />

      {!isReviewer && (
        <form onSubmit={handleCreate} className="mb-6 flex gap-2">
          <input
            className="flex-1 rounded border border-gray-300 px-3 py-2 text-sm"
            placeholder="New report title, e.g. Cairo client trip"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
          <button className="rounded bg-gray-900 px-4 py-2 text-sm font-medium text-white hover:bg-gray-800">
            New report
          </button>
        </form>
      )}

      {loading ? (
        <p className="text-sm text-gray-500">Loading...</p>
      ) : reports.length === 0 ? (
        <p className="text-sm text-gray-500">No expense reports yet.</p>
      ) : (
        <div className="overflow-hidden rounded border border-gray-200 bg-white">
          <table className="w-full text-sm">
            <thead className="bg-gray-50 text-left text-gray-500">
              <tr>
                <th className="px-4 py-2">Title</th>
                <th className="px-4 py-2">Owner</th>
                <th className="px-4 py-2">Total</th>
                <th className="px-4 py-2">Status</th>
                <th className="px-4 py-2">Violation</th>
              </tr>
            </thead>
            <tbody>
              {reports.map((r) => (
                <tr key={r.id} className="border-t border-gray-100 hover:bg-gray-50">
                  <td className="px-4 py-2">
                    <Link href={`/reports/${r.id}`} className="text-blue-600 hover:underline">
                      {r.title}
                    </Link>
                  </td>
                  <td className="px-4 py-2">{r.userFullName}</td>
                  <td className="px-4 py-2">{formatCents(r.totalAmountCents, r.currency)}</td>
                  <td className="px-4 py-2"><StatusBadge status={r.status} /></td>
                  <td className="px-4 py-2">{r.hasPolicyViolation ? "Yes" : "-"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

export default function ReportsPage() {
  return (
    <RequireAuth>
      <ReportsPageContent />
    </RequireAuth>
  );
}
