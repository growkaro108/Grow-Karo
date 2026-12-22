import React from "react";
import { CircleDot } from "lucide-react";

export function PlanStatusBadge({ active }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-bold tracking-wide uppercase border ${active
        ? "bg-emerald-500/10 text-emerald-400 border-emerald-500/20 shadow-[0_0_12px_rgba(16,185,129,0.1)]"
        : "bg-rose-500/10 text-rose-400 border-rose-500/20"
        }`}
    >
      <span
        className={`w-1.5 h-1.5 rounded-full animate-pulse ${active ? "bg-emerald-400 shadow-[0_0_8px_#34d399]" : "bg-rose-400"}
                    `}
      />
      {active ? "Active" : "Closed"}
    </span>
  );
}

export function StatusBadge({ status }) {
  const map = {
    pending: "bg-amber-500/10 text-amber-400 ring-amber-500/30",
    requested: "bg-amber-500/10 text-amber-400 ring-amber-500/30",
    completed: "bg-emerald-500/10 text-emerald-400 ring-emerald-500/30",
    scheme_enrolled: "bg-emerald-500/10 text-emerald-400 ring-emerald-500/30",
    approved: "bg-emerald-500/10 text-emerald-400 ring-emerald-500/30",
    Reinvested: "bg-emerald-500/20 text-emerald-500 ring-emerald-500/40",
    scheme_reinvested: "bg-emerald-500/20 text-emerald-500 ring-emerald-500/40",
    matured: "bg-indigo-500/10 text-indigo-400 ring-indigo-500/30",
    scheme_withdrawal: "bg-rose-500/10 text-rose-400 ring-rose-500/30",
    scheme_rejected: "bg-rose-500/10 text-rose-400 ring-rose-500/30",
    rejected: "bg-rose-500/20 text-rose-500 ring-rose-500/30",
    failed: "bg-rose-600/20 text-rose-600 ring-rose-600/30",
    open: "bg-amber-500/10 text-amber-400 ring-amber-500/30",
    in_progress: "bg-indigo-500/10 text-indigo-400 ring-indigo-500/30",
    resolved: "bg-emerald-500/10 text-emerald-400 ring-emerald-500/30",
    active: "bg-emerald-500/10 text-emerald-400 ring-emerald-500/30",
    true: "bg-emerald-500/10 text-emerald-400 ring-emerald-500/30",
    false: "bg-rose-500/10 text-rose-400 ring-rose-500/30",
    login: "bg-indigo-500/10 text-indigo-400 ring-indigo-500/30",
    logout: "bg-red-500/10 text-red-400 ring-red-500/30",
    signup: "bg-green-500/10 text-green-400 ring-green-500/30",
    closed: "bg-green-500/10 text-green-400 ring-green-500/30",
    withdrawal_processed: "bg-green-500/10 text-green-400 ring-green-500/30",
    create: "bg-blue-500/10 text-blue-400 ring-blue-500/30",
    processed: "bg-indigo-500/10 text-indigo-400 ring-indigo-500/30",
    remitter_added: "bg-emerald-500/10 text-emerald-400 ring-emerald-500/30",
    withdrawal: "bg-amber-500/10 text-amber-400 ring-amber-500/30",
    account_updated: "bg-fuchsia-500/10 text-fuchsia-400 ring-fuchsia-500/30"
  };

  const label = status.replace("_", " ");

  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-medium capitalize ring-1 ${map[status]}`}
    >
      <CircleDot className="h-3 w-3" />
      {label}
    </span>
  );
}
