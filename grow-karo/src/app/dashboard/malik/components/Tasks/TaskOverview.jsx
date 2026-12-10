import { Eye, Search, ShieldCheck } from "lucide-react";
import { CATEGORY_LABELS, formatDate, STATUS_FILTERS } from "./taskConstants";
import StatusPill from "./StatusPill";

export default function TaskOverview({
  tasks,
  isEmployee,
  loading,
  statusFilter,
  onStatusFilter,
  search,
  onSearch,
  onOpenTask,
}) {
  const searchValue = search.trim().toLowerCase();
  const filteredTasks = tasks.filter((task) => {
    const matchesStatus =
      statusFilter === "ALL" || task.status === statusFilter;
    const searchable = [
      CATEGORY_LABELS[task.category] ?? task.category,
      task.scopeLabel,
      task.assigneeName,
      task.instructions,
    ];
    const matchesSearch =
      !searchValue ||
      searchable.some((value) => value?.toLowerCase().includes(searchValue));
    return matchesStatus && matchesSearch;
  });

  return (
    <div className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/60">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 p-4">
        <div>
          <h2 className="font-semibold">Task overview</h2>
          <p className="mt-1 text-xs text-slate-500">
            {tasks.length} assigned task{tasks.length === 1 ? "" : "s"}
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          <label className="relative block">
            <Search
              size={15}
              className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-500"
            />
            <input
              type="search"
              aria-label="Search tasks"
              value={search}
              onChange={(event) => onSearch(event.target.value)}
              placeholder="Search task, scheme, assignee"
              className="w-64 rounded-lg border border-slate-700 bg-slate-950 py-2 pl-9 pr-3 text-xs text-slate-100 outline-none placeholder:text-slate-600 focus:border-emerald-500"
            />
          </label>
          <div className="flex flex-wrap gap-1 rounded-xl bg-slate-950 p-1">
            {STATUS_FILTERS.map((filter) => (
              <button
                key={filter.id}
                type="button"
                onClick={() => onStatusFilter(filter.id)}
                className={`rounded-lg px-3 py-1.5 text-xs transition ${statusFilter === filter.id ? "bg-slate-700 text-white" : "text-slate-400 hover:text-white"}`}
              >
                {filter.label}
              </button>
            ))}
          </div>
        </div>
      </div>
      {loading ? (
        <div className="p-8 text-center text-sm text-slate-400">
          Loading assigned tasks...
        </div>
      ) : filteredTasks.length === 0 ? (
        <div className="p-10 text-center">
          <ShieldCheck className="mx-auto text-slate-600" size={30} />
          <p className="mt-3 text-sm text-slate-300">
            {tasks.length
              ? "No tasks match your filters."
              : "No tasks assigned yet."}
          </p>
          {!isEmployee && tasks.length === 0 && (
            <p className="mt-1 text-xs text-slate-500">
              Create a scoped verification task to get started.
            </p>
          )}
        </div>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full min-w-225 text-left text-sm">
            <thead className="bg-slate-950/70 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Task</th>
                <th className="px-4 py-3">Assigned scheme</th>
                <th className="px-4 py-3">Amount</th>
                <th className="px-4 py-3">
                  {isEmployee ? "Due date" : "Assignee / due"}
                </th>
                <th className="px-4 py-3">Progress</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3" />
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800">
              {filteredTasks.map((task) => (
                <tr
                  key={task.id}
                  className="text-slate-300 hover:bg-slate-800/30"
                >
                  <td className="px-4 py-4">
                    <p className="font-medium text-slate-100">
                      {CATEGORY_LABELS[task.category] ?? task.category}
                    </p>
                    <p className="mt-1 text-xs text-slate-500">
                      Priority: {task.priority.toLowerCase()} · Created{" "}
                      {formatDate(task.createdAt, { dateStyle: "medium" })}
                    </p>
                  </td>
                  <td className="px-4 py-4">
                    <p>{task.scopeLabel}</p>
                    <p className="mt-1 text-xs text-slate-500">
                      {task.scopeType === "CATEGORY"
                        ? "Category scope"
                        : "Single scheme"}
                      {task.depositFromDate && task.depositToDate && (
                        <>
                          {" · Deposits "}
                          {formatDate(task.depositFromDate, {
                            dateStyle: "medium",
                          })}
                          {" – "}
                          {formatDate(task.depositToDate, {
                            dateStyle: "medium",
                          })}
                        </>
                      )}
                    </p>
                    <p className="mt-1 text-xs text-slate-400">
                      {task.amount && `Amount: ₹${Number(task.amount).toLocaleString("en-IN")}`}
                    </p>
                  </td>
                  <td className="px-4 py-4">
                    {!isEmployee && (
                      <p className="text-slate-100">{task.assigneeName}</p>
                    )}
                    <p className="mt-1 text-xs text-slate-400">
                      {formatDate(task.dueDate, { dateStyle: "medium" })}
                    </p>
                  </td>
                  <td className="px-4 py-4">
                    <p>
                      {task.verifiedCount} verified · {task.flaggedCount} flagged
                    </p>
                    <p className="mt-1 text-xs text-slate-500">
                      {task.pendingCount} pending / {task.totalRecords} total
                    </p>
                  </td>
                  <td className="px-4 py-4">
                    <StatusPill status={task.status} />
                  </td>
                  <td className="px-4 py-4">
                    <button
                      type="button"
                      onClick={() => onOpenTask(task)}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 px-3 py-2 text-xs text-slate-300 hover:bg-slate-800"
                    >
                      <Eye size={14} /> Open
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
