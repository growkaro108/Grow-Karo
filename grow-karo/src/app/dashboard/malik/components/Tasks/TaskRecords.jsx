import {
  Check,
  ChevronLeft,
  ChevronRight,
  ClipboardCheck,
  ExternalLink,
  Flag,
  Inbox,
  Mail,
  Phone,
  RefreshCw,
  Search,
  X,
} from "lucide-react";
import { resolveMediaUrl } from "@/api/apiClient";
import { formatDate } from "./taskConstants";
import StatusPill from "./StatusPill";
import { currency, dateFmt } from "../user-management/format";
import { formatDateTime } from "@/app/plan/utils/planUtils";

const PAGE_SIZES = [5, 10, 15, 25, 50, 100];

const focusRing =
  "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-emerald-500/60 focus-visible:ring-offset-2 focus-visible:ring-offset-slate-900";

function initialsOf(name) {
  const parts = String(name ?? "")
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (parts.length === 0) return "?";
  return (parts[0][0] + (parts[1]?.[0] ?? "")).toUpperCase();
}

function FilterTab({ active, tone = "default", onClick, children }) {
  const activeStyles =
    tone === "danger"
      ? "bg-rose-500/15 text-rose-200 ring-1 ring-inset ring-rose-500/30"
      : "bg-slate-700/80 text-white ring-1 ring-inset ring-slate-600";
  return (
    <button
      type="button"
      aria-pressed={active}
      onClick={onClick}
      className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${focusRing} ${
        active
          ? activeStyles
          : "text-slate-400 hover:bg-slate-800 hover:text-slate-200"
      }`}
    >
      {children}
    </button>
  );
}

function ProofLink({ href, tone, children }) {
  const tones = {
    info: "border-sky-500/30 bg-sky-500/10 text-sky-300 hover:bg-sky-500/20",
    warn: "border-amber-500/30 bg-amber-500/10 text-amber-300 hover:bg-amber-500/20",
  };
  return (
    <a
      href={resolveMediaUrl(href)}
      target="_blank"
      rel="noreferrer"
      className={`inline-flex items-center gap-1 rounded-md border px-2 py-1 text-[11px] font-medium transition-colors ${tones[tone]} ${focusRing}`}
    >
      {children}
      <ExternalLink size={11} aria-hidden="true" />
    </a>
  );
}

function ActionButton({ tone, disabled, onClick, icon: Icon, children }) {
  const tones = {
    success:
      "border-emerald-500/30 bg-emerald-500/10 text-emerald-300 hover:bg-emerald-500/20",
    danger:
      "border-rose-500/30 bg-rose-500/10 text-rose-300 hover:bg-rose-500/20",
    warn: "border-amber-500/30 bg-amber-500/10 text-amber-200 hover:bg-amber-500/20",
  };
  return (
    <button
      type="button"
      disabled={disabled}
      onClick={onClick}
      className={`inline-flex w-full items-center justify-center gap-1.5 rounded-lg border px-3 py-2 text-xs font-medium transition-colors disabled:cursor-not-allowed disabled:opacity-50 ${tones[tone]} ${focusRing}`}
    >
      {disabled ? (
        <RefreshCw size={14} className="animate-spin" aria-hidden="true" />
      ) : (
        <Icon size={14} aria-hidden="true" />
      )}
      {children}
    </button>
  );
}

function SkeletonRows() {
  return Array.from({ length: 5 }).map((_, index) => (
    <tr key={index} aria-hidden="true">
      {[0, 1, 2, 3, 4].map((cell) => (
        <td key={cell} className="px-4 py-4">
          <div className="h-3 w-3/4 animate-pulse rounded bg-slate-800" />
          <div className="mt-2 h-3 w-1/2 animate-pulse rounded bg-slate-800/70" />
        </td>
      ))}
    </tr>
  ));
}

export default function TaskRecords({
  task,
  result,
  isEmployee,
  loading,
  recordFilter,
  onRecordFilter,
  search,
  onSearch,
  page,
  pageSize,
  onPageChange,
  onPageSizeChange,
  onVerify,
  onFlag,
  onResolve,
  savingId,
}) {
  const records = result.content ?? [];
  const totalElements = result.totalElements ?? 0;
  const offset = result.offset ?? page * pageSize;
  const firstItem = totalElements ? offset + 1 : 0;
  const lastItem = Math.min(offset + records.length, totalElements);
  const totalPages = result.totalPages ?? 0;
  const isEnrollment = task.category === "USER_SCHEME_ENROLLMENT_CHECK";
  const isFiltered = Boolean(search) || recordFilter !== "ALL";

  return (
    <section
      aria-labelledby="task-records-title"
      className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/60 shadow-lg shadow-black/20"
    >
      {/* Header + toolbar */}
      <header className="flex flex-wrap items-start justify-between gap-4 border-b border-slate-800 bg-slate-900/80 px-5 py-4">
        <div className="min-w-0">
          <div className="flex items-center gap-2.5">
            <h3
              id="task-records-title"
              className="text-base font-semibold tracking-tight text-slate-100"
            >
              Verification records
            </h3>
            <span className="rounded-full bg-slate-800 px-2 py-0.5 text-[11px] font-medium tabular-nums text-slate-300">
              {loading && totalElements === 0 ? "…" : totalElements}
            </span>
          </div>
          <p
            className="mt-1 text-xs text-slate-500"
            role="status"
            aria-live="polite"
          >
            {loading ? "Loading records…" : `${totalElements} matching records`}
            {task.scopeLabel && (
              <>
                <span className="mx-1.5 text-slate-700">•</span>
                {task.scopeLabel}
              </>
            )}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="relative">
            <Search
              size={15}
              aria-hidden="true"
              className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-500"
            />
            <input
              type="search"
              aria-label="Search task records"
              value={search}
              onChange={(event) => onSearch(event.target.value)}
              placeholder="Search user, phone, UTR, scheme"
              className="w-64 rounded-lg border border-slate-700 bg-slate-950 py-2 pl-9 pr-8 text-xs text-slate-100 outline-none transition-colors placeholder:text-slate-600 focus:border-emerald-500 focus:ring-1 focus:ring-emerald-500/40 [&::-webkit-search-cancel-button]:hidden"
            />
            {search && (
              <button
                type="button"
                aria-label="Clear search"
                onClick={() => onSearch("")}
                className={`absolute right-2 top-1/2 -translate-y-1/2 rounded p-0.5 text-slate-500 hover:text-slate-200 ${focusRing}`}
              >
                <X size={14} aria-hidden="true" />
              </button>
            )}
          </div>

          <div
            role="group"
            aria-label="Filter records by verification status"
            className="flex items-center gap-1 rounded-lg border border-slate-800 bg-slate-950/60 p-1"
          >
            <FilterTab
              active={recordFilter === "ALL"}
              onClick={() => onRecordFilter("ALL")}
            >
              All
            </FilterTab>
            <FilterTab
              active={recordFilter === "VERIFIED"}
              onClick={() => onRecordFilter("VERIFIED")}
            >
              Verified
            </FilterTab>
            <FilterTab
              active={recordFilter === "UNVERIFIED"}
              onClick={() => onRecordFilter("UNVERIFIED")}
            >
              Unverified
            </FilterTab>
            {!isEmployee && (
              <FilterTab
                tone="danger"
                active={recordFilter === "FLAGGED"}
                onClick={() => onRecordFilter("FLAGGED")}
              >
                Flagged
                <span className="ml-1.5 tabular-nums opacity-80">
                  {task.flaggedCount}
                </span>
              </FilterTab>
            )}
          </div>
        </div>
      </header>

      {/* Body */}
      {!loading && records.length === 0 ? (
        <div className="flex flex-col items-center gap-3 px-6 py-16 text-center">
          <div className="flex h-12 w-12 items-center justify-center rounded-full bg-slate-800/80 text-slate-500">
            <Inbox size={22} aria-hidden="true" />
          </div>
          <div>
            <p className="text-sm font-medium text-slate-200">
              No records found
            </p>
            <p className="mt-1 text-xs text-slate-500">
              No records match your search and status filters.
            </p>
          </div>
          {isFiltered && (
            <button
              type="button"
              onClick={() => {
                onSearch("");
                onRecordFilter("ALL");
              }}
              className={`rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-300 hover:bg-slate-800 ${focusRing}`}
            >
              Clear search and filters
            </button>
          )}
        </div>
      ) : (
        <div
          className={`overflow-x-auto transition-opacity ${
            loading && records.length > 0 ? "opacity-60" : "opacity-100"
          }`}
          aria-busy={loading}
        >
          <table className="w-full min-w-265 text-left text-sm">
            <caption className="sr-only">
              Verification records for this task
            </caption>
            <thead className="bg-slate-950/70 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
              <tr>
                <th scope="col" className="px-5 py-3">
                  User / record
                </th>
                <th scope="col" className="px-4 py-3">
                  Assigned scheme
                </th>
                <th scope="col" className="px-4 py-3">
                  {isEnrollment ? "Enrollment date" : "Deposit details"}
                </th>
                <th scope="col" className="px-4 py-3">
                  Status / discrepancy
                </th>
                <th scope="col" className="w-48 px-4 py-3">
                  Actions
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/80">
              {loading && records.length === 0 ? (
                <SkeletonRows />
              ) : (
                records.map((record) => {
                  const busy = savingId === record.id;
                  const canReview =
                    isEmployee &&
                    task.status !== "PAUSED" &&
                    ["UNVERIFIED", "REVERIFY"].includes(record.state);
                  const canResolve = !isEmployee && record.state === "FLAGGED";

                  return (
                    <tr
                      key={record.id}
                      className="align-top text-slate-300 transition-colors hover:bg-slate-800/30"
                    >
                      {/* User */}
                      <td className="px-5 py-4">
                        <div className="flex items-start gap-3">
                          <div
                            aria-hidden="true"
                            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-emerald-500/10 text-xs font-semibold text-emerald-300 ring-1 ring-inset ring-emerald-500/20"
                          >
                            {initialsOf(record.userName)}
                          </div>
                          <div className="min-w-0">
                            <p className="truncate font-medium text-slate-100">
                              {record.userName}
                            </p>
                            {/* <p className="mt-0.5 font-mono text-[11px] text-slate-500">
                              {record.userId}
                            </p> */}
                            <p className="mt-1.5 flex items-center gap-1.5 text-xs text-slate-400">
                              <Phone
                                size={12}
                                aria-hidden="true"
                                className="shrink-0 text-slate-600"
                              />
                              {record.phone || "No phone number"}
                            </p>
                            {record.email && (
                              <p className="mt-1 flex items-center gap-1.5 truncate text-xs text-slate-400">
                                <Mail
                                  size={12}
                                  aria-hidden="true"
                                  className="shrink-0 text-slate-600"
                                />
                                {record.email}
                              </p>
                            )}
                            {/* {record.sourceRecordId && (
                              <p className="mt-1.5 font-mono text-[10px] text-slate-600">
                                {record.sourceRecordId}
                              </p>
                            )} */}
                          </div>
                        </div>
                      </td>

                      {/* Scheme */}
                      <td className="px-4 py-4">
                        <p className="font-medium text-slate-200">
                          {record.schemeName}
                        </p>
                        {record.schemeCategory && (
                          <span className="mt-1.5 inline-block rounded-md bg-slate-800 px-2 py-0.5 text-[11px] text-slate-400">
                            {record.schemeCategory}
                          </span>
                        )}
                        {record.amount && (
                          <p className="ml-1 mt-1.5 inline-block rounded-md bg-slate-700 px-2 py-0.5 text-[11px] text-green-500 font-medium">
                           {currency(record.amount) || 0} 
                          </p>
                        )}
                      </td>

                      {/* Enrollment / deposit */}
                      <td className="px-4 py-4">
                        {isEnrollment ? (
                          <p className="text-slate-200">
                            {formatDateTime(record.enrollmentDate)}
                          </p>
                        ) : (
                          <div className="space-y-1">
                            <p className="text-base font-semibold tabular-nums text-slate-100">
                              {record.amount == null
                                ? "—"
                                : `₹${Number(record.amount).toLocaleString("en-IN")}`}
                            </p>
                            <p className="text-xs text-slate-400">
                              {record.paymentMode || "Mode unavailable"}
                              <span className="mx-1.5 text-slate-700">•</span>
                              {formatDate(record.timestamp)}
                            </p>
                            <p
                              className="max-w-55 truncate font-mono text-[11px] text-slate-500"
                              title={record.transactionReference || undefined}
                            >
                              Ref: {record.transactionReference || "—"}
                            </p>
                            {record.sourceStatus && (
                              <p className="text-xs capitalize text-slate-500">
                                Ledger: {record.sourceStatus.toLowerCase()}
                              </p>
                            )}
                            {(record.proofUrl || record.discrepancyProofUrl) && (
                              <div className="flex flex-wrap gap-1.5 pt-1.5">
                                {record.proofUrl && (
                                  <ProofLink href={record.proofUrl} tone="info">
                                    Payment proof
                                  </ProofLink>
                                )}
                                {record.discrepancyProofUrl && (
                                  <ProofLink
                                    href={record.discrepancyProofUrl}
                                    tone="warn"
                                  >
                                    Flagged proof
                                  </ProofLink>
                                )}
                              </div>
                            )}
                          </div>
                        )}
                      </td>

                      {/* Status */}
                      <td className="px-4 py-4">
                        <StatusPill status={record.state} />
                        {record.reasonCode && (
                          <p className="mt-2 text-[11px] font-semibold uppercase tracking-wide text-rose-300">
                            {record.reasonCode.replaceAll("_", " ")}
                          </p>
                        )}
                        {record.remarks && (
                          <p className="mt-1.5 max-w-65 text-xs leading-5 text-slate-400">
                            {record.remarks}
                          </p>
                        )}
                        {record.resolutionRemarks && (
                          <div className="mt-2 max-w-65 rounded-lg border border-teal-500/20 bg-teal-500/5 px-2.5 py-2">
                            <p className="text-[10px] font-semibold uppercase tracking-wider text-teal-400">
                              Resolution
                            </p>
                            <p className="mt-0.5 text-xs leading-5 text-teal-200">
                              {record.resolutionRemarks}
                            </p>
                          </div>
                        )}
                      </td>

                      {/* Actions */}
                      <td className="px-4 py-4">
                        {canReview ? (
                          <div className="flex flex-col gap-2">
                            <ActionButton
                              tone="success"
                              icon={Check}
                              disabled={busy}
                              onClick={() => onVerify(record)}
                            >
                              Mark verified
                            </ActionButton>
                            <ActionButton
                              tone="danger"
                              icon={Flag}
                              disabled={busy}
                              onClick={() => onFlag(record)}
                            >
                              Flag mismatch
                            </ActionButton>
                          </div>
                        ) : canResolve ? (
                          <ActionButton
                            tone="warn"
                            icon={ClipboardCheck}
                            disabled={busy}
                            onClick={() => onResolve(record)}
                          >
                            Review item
                          </ActionButton>
                        ) : (
                          <span className="text-xs text-slate-600">
                            {isEmployee && task.status === "PAUSED"
                              ? "Task is paused"
                              : "No action needed"}
                          </span>
                        )}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      )}

      {/* Footer / pagination */}
      <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-800 bg-slate-900/80 px-5 py-3 text-xs text-slate-400">
        <div className="flex items-center gap-4">
          <span className="tabular-nums">
            Showing{" "}
            <span className="font-medium text-slate-200">
              {firstItem}–{lastItem}
            </span>{" "}
            of <span className="font-medium text-slate-200">{totalElements}</span>
          </span>
          {loading && (
            <RefreshCw
              size={13}
              className="animate-spin text-slate-500"
              aria-label="Loading"
            />
          )}
          <label className="flex items-center gap-2">
            <span>Rows per page</span>
            <select
              value={pageSize}
              onChange={(event) => onPageSizeChange(Number(event.target.value))}
              className={`rounded-md border border-slate-700 bg-slate-950 px-2 py-1 text-slate-200 ${focusRing}`}
              aria-label="Records per page"
            >
              {PAGE_SIZES.map((size) => (
                <option key={size} value={size}>
                  {size}
                </option>
              ))}
            </select>
          </label>
        </div>

        <nav aria-label="Pagination" className="flex items-center gap-2">
          <button
            type="button"
            disabled={page <= 0 || loading}
            onClick={() => onPageChange(page - 1)}
            className={`inline-flex items-center gap-1 rounded-md border border-slate-700 px-2.5 py-1.5 font-medium text-slate-300 transition-colors hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-40 ${focusRing}`}
          >
            <ChevronLeft size={14} aria-hidden="true" />
            Previous
          </button>
          <span className="min-w-22 text-center tabular-nums">
            {totalElements === 0 ? "No pages" : `Page ${page + 1} of ${totalPages}`}
          </span>
          <button
            type="button"
            disabled={!result.hasNext || loading}
            onClick={() => onPageChange(page + 1)}
            className={`inline-flex items-center gap-1 rounded-md border border-slate-700 px-2.5 py-1.5 font-medium text-slate-300 transition-colors hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-40 ${focusRing}`}
          >
            Next
            <ChevronRight size={14} aria-hidden="true" />
          </button>
        </nav>
      </footer>
    </section>
  );
}