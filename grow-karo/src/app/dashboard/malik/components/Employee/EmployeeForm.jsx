import { useId, useState } from "react";
import {
  AlertCircle,
  Briefcase,
  CalendarClock,
  Check,
  Eye,
  EyeOff,
  KeyRound,
  LayoutDashboard,
  Loader2,
  Mail,
  Phone,
  ShieldCheck,
  User,
  UserPlus,
  X,
} from "lucide-react";

function currentLocalDateTime() {
  const now = new Date();
  now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
  return now.toISOString().slice(0, 16);
}
const TITLE_SUGGESTIONS = [
  "Manager",
  "Senior Manager",
  "Product Manager",
  "Engineering Manager",
  "Operations Manager",
];

const inputBase =
  "peer w-full rounded-xl border border-slate-700/80 bg-slate-950/70 py-2.5 pl-10 pr-3 text-sm text-slate-100 " +
  "placeholder:text-slate-600 shadow-inner shadow-black/20 transition " +
  "hover:border-slate-600 focus:border-emerald-500/70 focus:outline-none focus:ring-4 focus:ring-emerald-500/10";

function Section({ icon: Icon, title, description, children }) {
  return (
    <section className="space-y-4">
      <header className="flex items-start gap-3">
        <span className="mt-0.5 grid h-8 w-8 shrink-0 place-items-center rounded-lg bg-emerald-500/10 text-emerald-400 ring-1 ring-emerald-500/20">
          <Icon size={16} aria-hidden="true" />
        </span>
        <div>
          <h4 className="text-sm font-semibold text-slate-100">{title}</h4>
          {description && (
            <p className="text-xs text-slate-500">{description}</p>
          )}
        </div>
      </header>
      {children}
    </section>
  );
}

function Field({ label, hint, icon: Icon, children, action }) {
  const id = useId();
  return (
    <div className="space-y-1.5">
      <label htmlFor={id} className="block text-xs font-medium text-slate-300">
        {label}
      </label>
      <div className="relative">
        {children(id)}
        <Icon
          size={16}
          aria-hidden="true"
          className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-500 transition peer-focus:text-emerald-400"
        />
        {action}
      </div>
      {hint && <p className="text-[11px] text-slate-500">{hint}</p>}
    </div>
  );
}

export default function EmployeeForm({
  form,
  setForm,
  tabs,
  editingId,
  saving,
  error,
  onCancel,
  onSubmit,
  onToggleTab,
}) {
  const [showPassword, setShowPassword] = useState(false);
  const update = (key) => (event) =>
    setForm({ ...form, [key]: event.target.value });

  const selectedCount = form.allowedTabs.length;
  const allSelected = tabs.length > 0 && selectedCount === tabs.length;

  return (
    <form
      onSubmit={onSubmit}
      className="overflow-hidden rounded-2xl border border-slate-800 bg-linear-to-b from-slate-900/80 to-slate-900/40 shadow-2xl shadow-black/30 backdrop-blur"
    >
      {/* Header */}
      <div className="flex items-start justify-between gap-4 border-b border-slate-800 px-6 py-5">
        <div className="flex items-center gap-3">
          <span className="grid h-10 w-10 place-items-center rounded-xl bg-emerald-500 text-slate-950 shadow-lg shadow-emerald-500/20">
            <UserPlus size={18} aria-hidden="true" />
          </span>
          <div>
            <h3 className="text-base font-semibold text-white">
              {editingId ? "Update employee" : "Create employee"}
            </h3>
            <p className="text-xs text-slate-400">
              {editingId
                ? "Edit profile details, access and account status."
                : "Set up a new account and choose what they can access."}
            </p>
          </div>
        </div>
        <button
          type="button"
          onClick={onCancel}
          aria-label="Close employee form"
          className="rounded-lg p-2 text-slate-400 transition hover:bg-slate-800 hover:text-white focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-500/60"
        >
          <X size={18} />
        </button>
      </div>

      <div className="space-y-8 px-6 py-6">
        {/* Profile */}
        <Section
          icon={User}
          title="Profile"
          description="Basic information about the employee."
        >
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Field label="Full name" icon={User}>
              {(id) => (
                <input
                  id={id}
                  required
                  placeholder="Jane Cooper"
                  autoComplete="off"
                  value={form.name}
                  onChange={update("name")}
                  className={inputBase}
                />
              )}
            </Field>
            <Field label="Phone" icon={Phone} hint="Up to 10 digits">
              {(id) => (
                <input
                  id={id}
                  required
                  type="tel"
                  inputMode="tel"
                  maxLength={10}
                  placeholder="9876543210"
                  value={form.phone}
                  onChange={update("phone")}
                  className={inputBase}
                />
              )}
            </Field>
            <Field label="Job title" icon={Briefcase} hint="e.g. Manager">
              {(id) => (
                <>
                  <input
                    id={id}
                    list={`${id}-suggestions`}
                    placeholder="manager"
                    value={form.title}
                    onChange={update("title")}
                    className={inputBase}
                  />
                  <datalist id={`${id}-suggestions`}>
                    {TITLE_SUGGESTIONS.map((role) => (
                      <option key={role} value={role} />
                    ))}
                  </datalist>
                </>
              )}
            </Field>
          </div>
        </Section>

        <hr className="border-slate-800" />

        {/* Credentials */}
        <Section
          icon={KeyRound}
          title="Sign-in & expiry"
          description="Credentials the employee uses to log in."
        >
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Field label="Email / login" icon={Mail}>
              {(id) => (
                <input
                  id={id}
                  required
                  type="email"
                  autoComplete="off"
                  placeholder="name@company.com"
                  value={form.email}
                  onChange={update("email")}
                  className={inputBase}
                />
              )}
            </Field>
            <Field
              label={editingId ? "New password" : "Password"}
              icon={KeyRound}
              hint={
                editingId
                  ? "Leave blank to keep the current password"
                  : "Minimum 8 characters"
              }
              action={
                <button
                  type="button"
                  onClick={() => setShowPassword((v) => !v)}
                  aria-label={showPassword ? "Hide password" : "Show password"}
                  className="absolute right-2 top-1/2 -translate-y-1/2 rounded-md p-1.5 text-slate-500 transition hover:text-slate-200 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-500/60"
                >
                  {showPassword ? <EyeOff size={15} /> : <Eye size={15} />}
                </button>
              }
            >
              {(id) => (
                <input
                  id={id}
                  required={!editingId}
                  type={showPassword ? "text" : "password"}
                  autoComplete="new-password"
                  minLength={8}
                  placeholder="••••••••"
                  value={form.password}
                  onChange={update("password")}
                  className={`${inputBase} pr-10`}
                />
              )}
            </Field>
            <Field label="Account expires" icon={CalendarClock}>
              {(id) => (
                <input
                  id={id}
                  required
                  type="datetime-local"
                  min={currentLocalDateTime()}
                  value={form.expiresAt}
                  onChange={update("expiresAt")}
                  className={`${inputBase} [color-scheme:dark]`}
                />
              )}
            </Field>
          </div>
        </Section>

        <hr className="border-slate-800" />

        {/* Access */}
        <Section
          icon={LayoutDashboard}
          title="Dashboard access"
          description="Choose which tabs this employee can open."
        >
          <fieldset>
            <legend className="sr-only">Allowed dashboard tabs</legend>
            <div className="mb-3 flex items-center justify-between text-xs">
              <span className="text-slate-400">
                <span className="font-semibold text-emerald-400">
                  {selectedCount}
                </span>{" "}
                of {tabs.length} selected
              </span>
              <button
                type="button"
                onClick={() =>
                  setForm({
                    ...form,
                    allowedTabs: allSelected ? [] : tabs.map((t) => t.id),
                  })
                }
                className="rounded-md px-2 py-1 font-medium text-emerald-400 transition hover:bg-emerald-500/10 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-500/60"
              >
                {allSelected ? "Clear all" : "Select all"}
              </button>
            </div>

            <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
              {tabs.map((tab) => {
                const checked = form.allowedTabs.includes(tab.id);
                return (
                  <label
                    key={tab.id}
                    className={`group flex cursor-pointer items-center gap-3 rounded-xl border px-3 py-2.5 text-sm transition focus-within:ring-4 focus-within:ring-emerald-500/10 ${
                      checked
                        ? "border-emerald-500/50 bg-emerald-500/10 text-white"
                        : "border-slate-800 bg-slate-950/60 text-slate-300 hover:border-slate-700"
                    }`}
                  >
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={() => onToggleTab(tab.id)}
                      className="sr-only"
                    />
                    <span
                      aria-hidden="true"
                      className={`grid h-5 w-5 shrink-0 place-items-center rounded-md border transition ${
                        checked
                          ? "border-emerald-500 bg-emerald-500 text-slate-950"
                          : "border-slate-600 bg-slate-900 text-transparent group-hover:border-slate-500"
                      }`}
                    >
                      <Check size={13} strokeWidth={3} />
                    </span>
                    <span className="truncate">{tab.label}</span>
                  </label>
                );
              })}
            </div>
          </fieldset>
        </Section>

        <hr className="border-slate-800" />

        {/* Status */}
        <Section
          icon={ShieldCheck}
          title="Account status"
          description="Disabled accounts cannot sign in."
        >
          <label className="flex cursor-pointer items-center justify-between gap-4 rounded-xl border border-slate-800 bg-slate-950/60 px-4 py-3">
            <span>
              <span className="block text-sm font-medium text-slate-100">
                Account enabled
              </span>
              <span className="block text-xs text-slate-500">
                {form.enabled
                  ? "Employee can sign in right now."
                  : "Employee is blocked from signing in."}
              </span>
            </span>
            <input
              type="checkbox"
              role="switch"
              checked={form.enabled}
              onChange={(event) =>
                setForm({ ...form, enabled: event.target.checked })
              }
              className="peer sr-only"
            />
            <span
              aria-hidden="true"
              className="relative h-6 w-11 shrink-0 rounded-full bg-slate-700 transition peer-checked:bg-emerald-500 peer-focus-visible:ring-4 peer-focus-visible:ring-emerald-500/20 after:absolute after:left-0.5 after:top-0.5 after:h-5 after:w-5 after:rounded-full after:bg-white after:shadow after:transition-transform peer-checked:after:translate-x-5"
            />
          </label>
        </Section>

        {error && (
          <div
            role="alert"
            className="flex items-start gap-2 rounded-xl border border-rose-500/30 bg-rose-500/10 px-4 py-3 text-sm text-rose-300"
          >
            <AlertCircle size={16} className="mt-0.5 shrink-0" />
            <span>{error}</span>
          </div>
        )}
      </div>

      {/* Footer */}
      <div className="flex flex-col-reverse gap-3 border-t border-slate-800 bg-slate-950/50 px-6 py-4 sm:flex-row sm:items-center sm:justify-end">
        <button
          type="button"
          onClick={onCancel}
          disabled={saving}
          className="rounded-xl border border-slate-700 px-4 py-2.5 text-sm font-medium text-slate-300 transition hover:bg-slate-800 hover:text-white disabled:opacity-50 focus:outline-none focus-visible:ring-2 focus-visible:ring-slate-500"
        >
          Cancel
        </button>
        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center justify-center gap-2 rounded-xl bg-emerald-500 px-5 py-2.5 text-sm font-semibold text-slate-950 shadow-lg shadow-emerald-500/20 transition hover:bg-emerald-400 active:scale-[0.98] disabled:cursor-not-allowed disabled:opacity-60 focus:outline-none focus-visible:ring-4 focus-visible:ring-emerald-500/30"
        >
          {saving ? (
            <Loader2 size={16} className="animate-spin" />
          ) : (
            <UserPlus size={16} />
          )}
          {saving ? "Saving..." : editingId ? "Save changes" : "Create account"}
        </button>
      </div>
    </form>
  );
}
