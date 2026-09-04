"use client";

import { FormEvent, useEffect, useState } from "react";
import { useParams } from "next/navigation";
import RequireAuth from "@/components/RequireAuth";
import ErrorBanner from "@/components/ErrorBanner";
import StatusBadge from "@/components/StatusBadge";
import { useAuth } from "@/hooks/useAuth";
import {
  addLine, financeDecision, getReport, listCategories, managerDecision, payReport,
  removeLine, submitReport,
} from "@/services/expenseService";
import { ExpenseCategoryDto, ExpenseReportDto } from "@/types/api";
import { formatCents } from "@/utils/money";
import { ApiError } from "@/utils/apiError";

function ReportDetailContent() {
  const params = useParams<{ id: string }>();
  const reportId = Number(params.id);
  const { user } = useAuth();

  const [report, setReport] = useState<ExpenseReportDto | null>(null);
  const [categories, setCategories] = useState<ExpenseCategoryDto[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [categoryId, setCategoryId] = useState<number | "">("");
  const [amount, setAmount] = useState("");
  const [description, setDescription] = useState("");
  const [expenseDate, setExpenseDate] = useState(() => new Date().toISOString().slice(0, 10));

  async function refresh() {
    try {
      const [r, c] = await Promise.all([getReport(reportId), listCategories()]);
      setReport(r);
      setCategories(c);
    } catch (err) {
      setError(err instanceof ApiError ? err.userMessage : "Failed to load report");
    }
  }

  useEffect(() => {
    refresh();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [reportId]);

  const isOwner = report && user && report.userId === user.userId;
  const isManager = user?.roles.includes("MANAGER");
  const isFinance = user?.roles.includes("FINANCE");

  async function handleAddLine(e: FormEvent) {
    e.preventDefault();
    if (!categoryId || !amount) return;
    setError(null);
    try {
      const cents = Math.round(parseFloat(amount) * 100);
      await addLine(reportId, { categoryId: Number(categoryId), description, amountCents: cents, expenseDate });
      setAmount("");
      setDescription("");
      await refresh();
    } catch (err) {
      setError(err instanceof ApiError ? err.userMessage : "Failed to add line");
    }
  }

  async function handleRemoveLine(lineId: number) {
    setError(null);
    try {
      await removeLine(reportId, lineId);
      await refresh();
    } catch (err) {
      setError(err instanceof ApiError ? err.userMessage : "Failed to remove line");
    }
  }

  async function handleAction(action: () => Promise<ExpenseReportDto>, successMessage: string) {
    setError(null);
    setNotice(null);
    try {
      const updated = await action();
      setReport(updated);
      setNotice(successMessage);
    } catch (err) {
      setError(err instanceof ApiError ? err.userMessage : "Action failed");
    }
  }

  if (!report) {
    return <div className="p-8 text-sm text-gray-500">{error || "Loading..."}</div>;
  }

  const canEdit = isOwner && report.status === "DRAFT";

  return (
    <div className="mx-auto max-w-3xl p-8">
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-2xl font-semibold text-gray-900">{report.title}</h1>
        <StatusBadge status={report.status} />
      </div>
      <ErrorBanner message={error} />
      {notice && <div className="mb-4 rounded border border-green-200 bg-green-50 px-4 py-2 text-sm text-green-700">{notice}</div>}

      <div className="mb-6 grid grid-cols-2 gap-4 rounded border border-gray-200 bg-white p-4 text-sm">
        <div><span className="text-gray-500">Owner:</span> {report.userFullName}</div>
        <div><span className="text-gray-500">Total:</span> {formatCents(report.totalAmountCents, report.currency)}</div>
        <div><span className="text-gray-500">Policy violation:</span> {report.hasPolicyViolation ? "Yes - requires finance approval" : "No"}</div>
      </div>

      <h2 className="mb-2 text-lg font-medium text-gray-900">Lines</h2>
      <div className="mb-4 overflow-hidden rounded border border-gray-200 bg-white">
        <table className="w-full text-sm">
          <thead className="bg-gray-50 text-left text-gray-500">
            <tr>
              <th className="px-3 py-2">Category</th>
              <th className="px-3 py-2">Description</th>
              <th className="px-3 py-2">Amount</th>
              <th className="px-3 py-2">Date</th>
              <th className="px-3 py-2">Policy</th>
              <th className="px-3 py-2">Receipts</th>
              {canEdit && <th className="px-3 py-2" />}
            </tr>
          </thead>
          <tbody>
            {report.lines.map((l) => (
              <tr key={l.id} className="border-t border-gray-100">
                <td className="px-3 py-2">{l.categoryName}</td>
                <td className="px-3 py-2">{l.description}</td>
                <td className="px-3 py-2">{formatCents(l.amountCents, l.currency)}</td>
                <td className="px-3 py-2">{l.expenseDate}</td>
                <td className="px-3 py-2">
                  {!l.policyEvaluated ? "-" : l.policyViolation ? (
                    <span className="text-red-600">Over limit ({formatCents(l.policyLimitCentsSnapshot ?? 0)})</span>
                  ) : (
                    <span className="text-green-600">Within limit</span>
                  )}
                </td>
                <td className="px-3 py-2">{l.receiptCount}</td>
                {canEdit && (
                  <td className="px-3 py-2">
                    <button onClick={() => handleRemoveLine(l.id)} className="text-xs text-red-600 hover:underline">Remove</button>
                  </td>
                )}
              </tr>
            ))}
            {report.lines.length === 0 && (
              <tr><td colSpan={7} className="px-3 py-4 text-center text-gray-400">No lines yet</td></tr>
            )}
          </tbody>
        </table>
      </div>

      {canEdit && (
        <form onSubmit={handleAddLine} className="mb-6 grid grid-cols-5 gap-2 rounded border border-gray-200 bg-white p-4">
          <select
            className="col-span-1 rounded border border-gray-300 px-2 py-1 text-sm"
            value={categoryId}
            onChange={(e) => setCategoryId(Number(e.target.value))}
          >
            <option value="">Category</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <input
            className="col-span-1 rounded border border-gray-300 px-2 py-1 text-sm"
            placeholder="Amount (EGP)"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />
          <input
            className="col-span-1 rounded border border-gray-300 px-2 py-1 text-sm"
            type="date"
            value={expenseDate}
            onChange={(e) => setExpenseDate(e.target.value)}
          />
          <input
            className="col-span-1 rounded border border-gray-300 px-2 py-1 text-sm"
            placeholder="Description"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
          <button className="col-span-1 rounded bg-gray-900 px-3 py-1 text-sm text-white hover:bg-gray-800">Add line</button>
        </form>
      )}

      <div className="flex flex-wrap gap-2">
        {canEdit && report.lines.length > 0 && (
          <button
            onClick={() => handleAction(() => submitReport(reportId), "Report submitted for manager approval")}
            className="rounded bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
          >
            Submit for approval
          </button>
        )}

        {isManager && report.status === "SUBMITTED" && (
          <>
            <button
              onClick={() => handleAction(() => managerDecision(reportId, true), "Approved at manager stage")}
              className="rounded bg-green-600 px-4 py-2 text-sm font-medium text-white hover:bg-green-700"
            >
              Manager approve
            </button>
            <button
              onClick={() => handleAction(() => managerDecision(reportId, false, "Rejected"), "Rejected at manager stage")}
              className="rounded bg-red-600 px-4 py-2 text-sm font-medium text-white hover:bg-red-700"
            >
              Manager reject
            </button>
          </>
        )}

        {isFinance && report.status === "MANAGER_APPROVED" && (
          <>
            <button
              onClick={() => handleAction(() => financeDecision(reportId, true), "Approved at finance stage")}
              className="rounded bg-purple-600 px-4 py-2 text-sm font-medium text-white hover:bg-purple-700"
            >
              Finance approve
            </button>
            <button
              onClick={() => handleAction(() => financeDecision(reportId, false, "Rejected"), "Rejected at finance stage")}
              className="rounded bg-red-600 px-4 py-2 text-sm font-medium text-white hover:bg-red-700"
            >
              Finance reject
            </button>
          </>
        )}

        {isFinance && (report.status === "FINANCE_APPROVED" || (report.status === "MANAGER_APPROVED" && !report.hasPolicyViolation)) && (
          <button
            onClick={() => handleAction(() => payReport(reportId), "Report paid")}
            className="rounded bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700"
          >
            Mark as paid
          </button>
        )}
      </div>
    </div>
  );
}

export default function ReportDetailPage() {
  return (
    <RequireAuth>
      <ReportDetailContent />
    </RequireAuth>
  );
}
