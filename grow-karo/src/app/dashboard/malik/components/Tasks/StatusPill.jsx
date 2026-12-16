const styles = {
  PENDING: "border-slate-700 bg-slate-800 text-slate-300",
  UNVERIFIED: "border-slate-700 bg-slate-800 text-slate-300",
  IN_PROGRESS: "border-sky-800 bg-sky-950/60 text-sky-300",
  REVERIFY: "border-amber-800 bg-amber-950/50 text-amber-300",
  ESCALATED: "border-rose-800 bg-rose-950/50 text-rose-300",
  FLAGGED: "border-rose-800 bg-rose-950/50 text-rose-300",
  VERIFIED: "border-emerald-800 bg-emerald-950/50 text-emerald-300",
  RESOLVED: "border-teal-800 bg-teal-950/50 text-teal-300",
  COMPLETED: "border-emerald-800 bg-emerald-950/50 text-emerald-300",
  PAUSED: "border-amber-800 bg-amber-950/50 text-amber-300",
};

const labels = {
  IN_PROGRESS: "In progress",
  ESCALATED: "Action required",
  UNVERIFIED: "Unverified",
  REVERIFY: "Re-verify",
  VERIFIED: "Verified",
  FLAGGED: "Flagged",
  RESOLVED: "Resolved",
  COMPLETED: "Completed",
  PENDING: "Pending",
  PAUSED: "Paused",
};

export default function StatusPill({ status }) {
  return (
    <span
      className={`inline-flex whitespace-nowrap rounded-full border px-2.5 py-1 text-xs font-medium ${styles[status] ?? styles.PENDING}`}
    >
      {labels[status] ?? status}
    </span>
  );
}
