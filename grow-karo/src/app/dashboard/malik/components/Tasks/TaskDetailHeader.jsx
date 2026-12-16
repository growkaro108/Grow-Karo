import { ArrowLeft, Pause, Pencil, Play } from "lucide-react";
import { CATEGORY_LABELS, formatDate } from "./taskConstants";
import StatusPill from "./StatusPill";

export default function TaskDetailHeader({
  task,
  isEmployee,
  onBack,
  onEdit,
  onTogglePause,
  taskActionSaving,
}) {
  return (
    <>
      <button
        type="button"
        onClick={onBack}
        className="inline-flex items-center gap-2 text-sm text-slate-400 hover:text-white"
      >
        <ArrowLeft size={16} /> Back to tasks
      </button>
      <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-lg font-semibold">
                {CATEGORY_LABELS[task.category] ?? task.category}
              </h2>
              <StatusPill status={task.status} />
            </div>
            <p className="mt-2 text-sm text-slate-400">
              Scope: {task.scopeLabel} · Due{" "}
              {formatDate(task.dueDate, { dateStyle: "medium" })}
            </p>
            {task.depositFromDate && task.depositToDate && (
              <p className="mt-1 text-xs text-slate-400">
                Deposit date range:{" "}
                {formatDate(task.depositFromDate, { dateStyle: "medium" })}
                {" – "}
                {formatDate(task.depositToDate, { dateStyle: "medium" })}
              </p>
            )}
            {!isEmployee && (
              <p className="mt-1 text-xs text-slate-500">
                Assigned to {task.assigneeName} · Priority{" "}
                {task.priority.toLowerCase()}
              </p>
            )}
          </div>
          <div className="flex flex-col items-end gap-3 text-right text-xs text-slate-400">
            <p>
              {task.verifiedCount} verified / {task.flaggedCount} flagged /{" "}
              {task.totalRecords} total
            </p>
            <p className="mt-1">{task.pendingCount} records still need review</p>
            {!isEmployee && (
              <div className="flex flex-wrap justify-end gap-2">
                <button
                  type="button"
                  disabled={taskActionSaving}
                  onClick={onEdit}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 px-3 py-2 text-xs text-slate-200 hover:bg-slate-800 disabled:opacity-50"
                >
                  <Pencil size={14} /> Update
                </button>
                <button
                  type="button"
                  disabled={taskActionSaving}
                  onClick={onTogglePause}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-amber-800 px-3 py-2 text-xs text-amber-200 hover:bg-amber-950/50 disabled:opacity-50"
                >
                  {task.status === "PAUSED" ? (
                    <><Play size={14} /> Resume</>
                  ) : (
                    <><Pause size={14} /> Pause</>
                  )}
                </button>
              </div>
            )}
          </div>
        </div>
        <div className="mt-4 rounded-lg border border-slate-800 bg-slate-950/50 p-3">
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Instructions
          </p>
          <p className="mt-1.5 whitespace-pre-wrap text-sm leading-6 text-slate-300">
            {task.instructions}
          </p>
        </div>
      </div>
    </>
  );
}
