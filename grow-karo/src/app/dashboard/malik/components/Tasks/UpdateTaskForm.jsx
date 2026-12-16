import { useState } from "react";
import { RefreshCw, X } from "lucide-react";
import { FIELD_CLASS } from "./taskConstants";

export default function UpdateTaskForm({
  task,
  options,
  saving,
  onCancel,
  onSubmit,
}) {
  const [form, setForm] = useState({
    assigneeId: task.assigneeId,
    priority: task.priority,
    dueDate: task.dueDate,
    instructions: task.instructions,
  });
  const update = (key, value) =>
    setForm((current) => ({ ...current, [key]: value }));

  return (
    <form
      onSubmit={(event) => {
        event.preventDefault();
        onSubmit(form);
      }}
      className="space-y-4 rounded-2xl border border-sky-800/50 bg-slate-900/80 p-5"
    >
      <div className="flex items-start justify-between gap-4">
        <div>
          <h3 className="font-semibold text-slate-100">Update task</h3>
          <p className="mt-1 text-sm text-slate-400">
            Task category and assigned records stay unchanged.
          </p>
        </div>
        <button
          type="button"
          onClick={onCancel}
          aria-label="Close update task form"
          className="rounded-lg p-2 text-slate-400 hover:bg-slate-800 hover:text-white"
        >
          <X size={18} />
        </button>
      </div>
      <div className="grid gap-4 md:grid-cols-2">
        <label className="text-sm text-slate-300">
          Assign to employee
          <select
            required
            className={FIELD_CLASS}
            value={form.assigneeId}
            onChange={(event) => update("assigneeId", event.target.value)}
          >
            {(options.employees ?? []).map((employee) => (
              <option key={employee.id} value={employee.id}>
                {employee.name} · {employee.email}
              </option>
            ))}
          </select>
        </label>
        <label className="text-sm text-slate-300">
          Due date
          <input
            required
            type="date"
            className={FIELD_CLASS}
            value={form.dueDate}
            onChange={(event) => update("dueDate", event.target.value)}
          />
        </label>
        <label className="text-sm text-slate-300">
          Priority
          <select
            className={FIELD_CLASS}
            value={form.priority}
            onChange={(event) => update("priority", event.target.value)}
          >
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
          </select>
        </label>
        <label className="text-sm text-slate-300 md:col-span-2">
          Instructions
          <textarea
            required
            minLength={1}
            maxLength={4000}
            rows={3}
            className={FIELD_CLASS}
            value={form.instructions}
            onChange={(event) => update("instructions", event.target.value)}
          />
        </label>
      </div>
      <div className="flex justify-end gap-2">
        <button
          type="button"
          onClick={onCancel}
          className="rounded-lg border border-slate-700 px-4 py-2 text-sm text-slate-300 hover:bg-slate-800"
        >
          Cancel
        </button>
        <button
          disabled={saving}
          className="inline-flex items-center gap-2 rounded-lg bg-sky-400 px-4 py-2 text-sm font-semibold text-slate-950 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {saving && <RefreshCw size={15} className="animate-spin" />}
          Save changes
        </button>
      </div>
    </form>
  );
}
