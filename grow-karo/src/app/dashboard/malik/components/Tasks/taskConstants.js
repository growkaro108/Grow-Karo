export const CATEGORY_LABELS = {
  USER_SCHEME_ENROLLMENT_CHECK: "User Scheme Enrollment Check",
  DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK: "Daily Deposit Payment Entry Check",
};

export const STATUS_FILTERS = [
  { id: "ALL", label: "All tasks" },
  { id: "PENDING", label: "Pending" },
  { id: "IN_PROGRESS", label: "In progress" },
  { id: "ESCALATED", label: "Flagged / Escalated" },
  { id: "COMPLETED", label: "Completed" },
  { id: "PAUSED", label: "Paused" },
];

export const REASONS = {
  ENROLLMENT: [
    ["WRONG_USER_ACCOUNT", "Wrong user account"],
    ["DUPLICATE_ENROLLMENT", "Duplicate enrollment"],
    ["INCORRECT_SCHEME_TIER", "Incorrect scheme tier"],
    ["OTHER", "Other"],
  ],
  DEPOSIT: [
    ["AMOUNT_MISMATCH", "Amount mismatch"],
    ["INVALID_DUPLICATE_UTR", "Invalid / duplicate UTR"],
    ["WRONG_USER_CREDIT", "Wrong user credit"],
    ["MISSING_PAYMENT_PROOF", "Missing payment proof"],
    ["OTHER", "Other"],
  ],
};

export const FIELD_CLASS =
  "mt-1.5 w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2.5 text-sm text-slate-100 outline-none transition focus:border-emerald-500";

export function formatDate(value, options = {}) {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? "—"
    : date.toLocaleString(undefined, options);
}

export function localDateInputValue(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}
