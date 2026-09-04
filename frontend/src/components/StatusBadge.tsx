const COLORS: Record<string, string> = {
  DRAFT: "bg-gray-100 text-gray-700",
  SUBMITTED: "bg-blue-100 text-blue-700",
  MANAGER_APPROVED: "bg-indigo-100 text-indigo-700",
  MANAGER_REJECTED: "bg-red-100 text-red-700",
  FINANCE_APPROVED: "bg-purple-100 text-purple-700",
  FINANCE_REJECTED: "bg-red-100 text-red-700",
  PAID: "bg-green-100 text-green-700",
};

export default function StatusBadge({ status }: { status: string }) {
  const cls = COLORS[status] || "bg-gray-100 text-gray-700";
  return <span className={`inline-block rounded px-2 py-0.5 text-xs font-medium ${cls}`}>{status}</span>;
}
