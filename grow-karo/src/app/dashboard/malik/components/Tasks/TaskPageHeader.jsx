import { ClipboardCheck, Plus, RefreshCw } from "lucide-react";

export default function TaskPageHeader({
  isEmployee,
  loading,
  createOpen,
  onRefresh,
  onCreate,
}) {
  return (
    <div className="flex flex-wrap items-start justify-between gap-4">
      <div>
        <div className="flex items-center gap-2">
          <ClipboardCheck className="text-emerald-400" size={22} />
          <h1 className="text-xl font-semibold">Verification tasks</h1>
        </div>
        <p className="mt-1.5 text-sm text-slate-400">
          {isEmployee
            ? "Work only on tasks assigned to your account and their scoped scheme records."
            : "Assign scoped reviews, track verification progress, and resolve escalated records."}
        </p>
      </div>
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onRefresh}
          disabled={loading}
          className="inline-flex items-center gap-2 rounded-lg border border-slate-700 px-3 py-2 text-sm text-slate-300 hover:bg-slate-800 disabled:opacity-50"
        >
          <RefreshCw size={15} className={loading ? "animate-spin" : ""} />
          Refresh
        </button>
        {!isEmployee && !createOpen && (
          <button
            type="button"
            onClick={onCreate}
            className="inline-flex items-center gap-2 rounded-lg bg-emerald-500 px-4 py-2 text-sm font-semibold text-slate-950 hover:bg-emerald-400"
          >
            <Plus size={16} /> Create task
          </button>
        )}
      </div>
    </div>
  );
}
