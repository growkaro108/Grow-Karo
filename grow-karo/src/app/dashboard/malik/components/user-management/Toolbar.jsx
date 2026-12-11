import React, { useEffect, useRef, useState } from "react";
import {
  Search,
  SlidersHorizontal,
  ArrowUpDown,
  UserCheck,
  FileSpreadsheet,
  RefreshCcwDot,
  ChevronDown,
} from "lucide-react";
import SelectFilter from "./SelectFilter";

/**
 * One button that opens a small menu of actions (Add User / Add Bulk User).
 * Closes on outside click, Escape, or after picking an option.
 */
function AddUserMenu({ options, full = false }) {
  const [open, setOpen] = useState(false);
  const ref = useRef(null);

  useEffect(() => {
    if (!open) return;
    const onMouseDown = (e) => {
      if (ref.current && !ref.current.contains(e.target)) setOpen(false);
    };
    const onKeyDown = (e) => {
      if (e.key === "Escape") setOpen(false);
    };
    document.addEventListener("mousedown", onMouseDown);
    document.addEventListener("keydown", onKeyDown);
    return () => {
      document.removeEventListener("mousedown", onMouseDown);
      document.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  return (
    <div ref={ref} className={`relative ${full ? "w-full" : ""}`}>
      <button
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        onClick={() => setOpen((v) => !v)}
        className={`inline-flex items-center justify-center gap-1.5 whitespace-nowrap rounded-lg border border-teal-500/30 px-3 py-2.5 text-sm font-medium text-teal-300 transition hover:bg-teal-500/10 hover:text-teal-200 focus:outline-none focus-visible:ring-2 focus-visible:ring-teal-500/30 ${
          full ? "w-full" : ""
        }`}
      >
        <UserCheck className="h-4 w-4 text-teal-400" />
        Add User
        <ChevronDown
          className={`h-4 w-4 transition-transform ${open ? "rotate-180" : ""}`}
        />
      </button>

      {open && (
        <div
          role="menu"
          className={`absolute right-0 top-full z-20 mt-2 min-w-[12rem] overflow-hidden rounded-lg border border-slate-800 bg-[#0F172A] py-1 shadow-lg shadow-black/40 ${
            full ? "w-full" : ""
          }`}
        >
          {options.map(({ value, label, icon: Icon, onClick }) => (
            <button
              key={value}
              type="button"
              role="menuitem"
              onClick={() => {
                setOpen(false);
                onClick?.();
              }}
              className="flex w-full items-center gap-2 px-3.5 py-2.5 text-left text-sm text-slate-300 transition hover:bg-white/5 hover:text-teal-200"
            >
              <Icon className="h-4 w-4 text-teal-400" />
              {label}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

export default function Toolbar({
  query,
  onQueryChange,
  statusFilter,
  onStatusChange,
  schemeFilter,
  onSchemeChange,
  sortDesc,
  onToggleSort,
  onAddUserClick,
  onAddBulkUserClick,
  loading,
  schemes = [],
}) {
  const [filtersOpen, setFiltersOpen] = useState(false);

  const activeFilterCount =
    (statusFilter !== "all" ? 1 : 0) + (schemeFilter !== "all" ? 1 : 0);

  const resetFilters = () => {
    onStatusChange("all");
    onSchemeChange("all");
  };

  // Add User + Add Bulk User wrapped into a single dropdown button
  const userOptions = [
    {
      value: "addUser",
      label: "Single User",
      icon: UserCheck,
      onClick: onAddUserClick,
    },
    {
      value: "addBulkUser",
      label: "Multiple Users (CSV)",
      icon: FileSpreadsheet,
      onClick: onAddBulkUserClick,
    },
  ];
  const SCHEME_OPTIONS = [
    { value: "all", label: "All schemes" },
    ...schemes.map((s) => ({ value: s.schemeId, label: s.schemeName })),
  ];
  return (
    <div className={`mb-4 rounded-2xl border border-slate-800 bg-[#111827] p-4 shadow-lg shadow-black/20 ${loading ? "animate-pulse" : ""}`}>
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
        {/* Search */}
        <div className="relative flex-1">
          {loading ? (
            <RefreshCcwDot className="animate-spin pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#fcd34d]" />
          ) : (
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-500" />
          )}
          <input
            value={query}
            onChange={(e) => onQueryChange(e.target.value)}
            placeholder={loading ? "Searching, please wait..." : "Search by name, email, or user ID..."}
            className={`w-full rounded-lg border border-slate-800 bg-[#0F172A] py-2.5 pl-9 pr-3 text-sm text-slate-200 placeholder:text-slate-500 ${loading ? "focus:border-[#fc4d4d] animate-pulse" : "focus:border-teal-500"} focus:outline-none focus-visible:ring-2 focus-visible:ring-teal-500/30`}
          />
        </div>

        {/* Filter toggle (mobile) */}
        <button
          onClick={() => setFiltersOpen((v) => !v)}
          className="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-800 px-3.5 py-2.5 text-sm font-medium text-slate-300 transition hover:bg-white/5 sm:hidden"
        >
          <SlidersHorizontal className="h-4 w-4" />
          Filters
          {activeFilterCount > 0 && (
            <span className="ml-1 flex h-5 w-5 items-center justify-center rounded-full bg-teal-500 text-[11px] text-slate-950">
              {activeFilterCount}
            </span>
          )}
        </button>

        {/* Filters (desktop inline) */}
        <div className="hidden items-center gap-7 sm:flex">
          <SelectFilter
            value={schemeFilter}
            onChange={onSchemeChange}
            options={SCHEME_OPTIONS}
          />
          <button
            onClick={onToggleSort}
            className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg border border-slate-800 px-3 py-2.5 text-sm font-medium text-slate-300 transition hover:bg-white/5"
            title="Toggle sort order"
          >
            <ArrowUpDown className="h-4 w-4" />
            {sortDesc ? "Newest" : "Oldest"}
          </button>

          <AddUserMenu options={userOptions} />

          {activeFilterCount > 0 && (
            <button
              onClick={resetFilters}
              className="whitespace-nowrap text-sm font-medium text-teal-400 hover:underline"
            >
              Clear
            </button>
          )}
        </div>
      </div>

      {/* Filters (mobile expanded) */}
      {filtersOpen && (
        <div className="mt-3 flex flex-col gap-2 sm:hidden">
          <SelectFilter
            value={schemeFilter}
            onChange={onSchemeChange}
            options={SCHEME_OPTIONS}
            full
          />
          <button
            onClick={onToggleSort}
            className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-800 px-3 py-2.5 text-sm font-medium text-slate-300"
          >
            <ArrowUpDown className="h-4 w-4" />
            Sort: {sortDesc ? "Newest first" : "Oldest first"}
          </button>

          <AddUserMenu options={userOptions} full />

          {activeFilterCount > 0 && (
            <button
              onClick={resetFilters}
              className="py-2 text-sm font-medium text-teal-400 hover:underline"
            >
              Clear filters
            </button>
          )}
        </div>
      )}
    </div>
  );
}
