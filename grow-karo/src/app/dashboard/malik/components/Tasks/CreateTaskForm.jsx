import { useMemo, useState } from "react";
import { Plus, RefreshCw, X } from "lucide-react";
import {
  CATEGORY_LABELS,
  FIELD_CLASS,
  localDateInputValue,
} from "./taskConstants";

function initialForm() {
  const today = new Date();
  const endDate = localDateInputValue(today);
  const start = new Date(today);
  start.setDate(start.getDate() - 6);

  return {
    category: "USER_SCHEME_ENROLLMENT_CHECK",
    scopeType: "SCHEME",
    scopeValue: "",
    assigneeId: "",
    priority: "MEDIUM",
    dueDate: endDate,
    instructions: "",
    depositFromDate: localDateInputValue(start),
    depositToDate: endDate,
  };
}

export default function CreateTaskForm({
  options,
  saving,
  onCancel,
  onSubmit,
}) {
  const [form, setForm] = useState(initialForm);
  const isDepositTask =
    form.category === "DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK";
  const categories = useMemo(() => {
    const uniqueCategories = new Set();
    (options.schemes ?? []).forEach((scheme) => {
      if (scheme.category) uniqueCategories.add(scheme.category);
    });
    return Array.from(uniqueCategories);
  }, [options.schemes]);

  const scopeOptions =
    form.scopeType === "SCHEME" ? isDepositTask ? options.schemes?.filter((scheme) => scheme.category === "DAILY") || [] : options.schemes ?? [] : categories;
  const update = (key, value) =>
    setForm((current) => ({ ...current, [key]: value }));

  return (
    <form
      onSubmit={(event) => {
        event.preventDefault();
        onSubmit({
          ...form,
          depositFromDate: isDepositTask ? form.depositFromDate : null,
          depositToDate: isDepositTask ? form.depositToDate : null,
        });
      }}
      className="space-y-4 rounded-2xl border border-emerald-800/50 bg-slate-900/80 p-5"
    >
      <div className="flex items-start justify-between gap-4">
        <div>
          <h3 className="font-semibold text-slate-100">
            Create verification task
          </h3>
          <p className="mt-1 text-sm text-slate-400">
            {isDepositTask
              ? "Only accepted daily-deposit entries within this date range will be assigned."
              : "Eligible enrollment records are snapshotted from the chosen scope."}
          </p>
        </div>
        <button
          type="button"
          onClick={onCancel}
          aria-label="Close create task form"
          className="rounded-lg p-2 text-slate-400 hover:bg-slate-800 hover:text-white"
        >
          <X size={18} />
        </button>
      </div>
      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        <label className="text-sm text-slate-300">
          Task category
          <select
            className={FIELD_CLASS}
            value={form.category}
            onChange={(event) => update("category", event.target.value)}
          >
            {Object.entries(CATEGORY_LABELS).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </label>
        <label className="text-sm text-slate-300">
          Scope by
          <select
            className={FIELD_CLASS}
            value={form.scopeType}
            onChange={(event) =>
              setForm((current) => ({
                ...current,
                scopeType: event.target.value,
                scopeValue: "",
              }))
            }
          >
            <option value="SCHEME">Specific scheme</option>
            <option value="CATEGORY">Scheme category</option>
          </select>
        </label>
        <label className="text-sm text-slate-300">
          {form.scopeType === "SCHEME" ? "Scheme" : "Scheme category"}
          <select
            required
            className={FIELD_CLASS}
            value={form.scopeValue}
            onChange={(event) => update("scopeValue", event.target.value)}
          >
            <option value="">Select scope</option>
            {form.scopeType === "SCHEME"
              ? scopeOptions.map((option) => (
                  <option key={option.id} value={option.id}>
                    {option.name}
                    {option.category ? ` · ${option.category}` : ""}
                  </option>
                ))
              : categories.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))}
          </select>
        </label>
        {isDepositTask && (
          <>
            <label className="text-sm text-slate-300">
              Deposits from
              <input
                required
                type="date"
                max={form.depositToDate}
                className={FIELD_CLASS}
                value={form.depositFromDate}
                onChange={(event) =>
                  update("depositFromDate", event.target.value)
                }
              />
            </label>
            <label className="text-sm text-slate-300">
              Deposits through
              <input
                required
                type="date"
                min={form.depositFromDate}
                className={FIELD_CLASS}
                value={form.depositToDate}
                onChange={(event) => update("depositToDate", event.target.value)}
              />
            </label>
          </>
        )}
        <label className="text-sm text-slate-300">
          Assign to employee
          <select
            required
            className={FIELD_CLASS}
            value={form.assigneeId}
            onChange={(event) => update("assigneeId", event.target.value)}
          >
            <option value="">Select employee</option>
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
            min={localDateInputValue(new Date())}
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
        <label className="text-sm text-slate-300 md:col-span-2 xl:col-span-3">
          Instructions
          <textarea
            required
            maxLength={4000}
            rows={3}
            className={FIELD_CLASS}
            value={form.instructions}
            onChange={(event) => update("instructions", event.target.value)}
            placeholder="Describe what the employee should compare and verify."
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
          disabled={saving || !options.employees?.length}
          className="inline-flex items-center gap-2 rounded-lg bg-emerald-500 px-4 py-2 text-sm font-semibold text-slate-950 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {saving ? (
            <RefreshCw size={15} className="animate-spin" />
          ) : (
            <Plus size={15} />
          )}{" "}
          Assign task
        </button>
      </div>
    </form>
  );
}
