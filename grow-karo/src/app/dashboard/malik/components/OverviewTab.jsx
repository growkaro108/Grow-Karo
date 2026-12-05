"use client";

import { useEffect, useState } from "react";
import {
  AlertTriangle,
  Clock,
  Wallet,
  Users,
} from "lucide-react";
import { Doughnut, Bar } from "react-chartjs-2";
import StatCard from "./StatCard";
import { currency } from "../utils";
import { useEventStream } from "@/api/useEventStream";
import { buildSseUrl, apiRequest } from "@/api/apiClient";
import { fetchAllUsersApi } from "@/api/adminApi";
import EnrollmentChart from "./Report/EnrollmentChart";
import {
  mapBackendLog,
  TYPE_DOT,
} from "./Activity/activityLogShared";
import { normalizeUser, PAGE_SIZE } from "./Report/reportUtils";

const SCHEME_PALETTE = [
  "#10b981", "#6366f1", "#f59e0b", "#ef4444",
  "#3b82f6", "#8b5cf6", "#14b8a6", "#f97316",
];

const STATUS_COLORS = {
  PENDING: "#f59e0b",
  SUCCESS: "#10b981",
  PROCESSED: "#6366f1",
  FAILED: "#ef4444",
  REJECTED: "#ef4444",
  REFUNDED: "#3b82f6",
};

export default function OverviewTab() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [enrollmentUsers, setEnrollmentUsers] = useState([]);
  const [selectedOverviewScheme, setSelectedOverviewScheme] = useState("");

  // ── Fetch overview stats ─────────────────────────────────────────
  useEffect(() => {
    const load = async () => {
      try {
        const res = await apiRequest("/admin/overview", { method: "GET" });
        if (res?.status === "success") setStats(res.data);
      } catch (e) {
        console.error("Failed to load overview:", e);
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  useEffect(() => {
    let cancelled = false;

    const loadEnrollmentUsers = async () => {
      try {
        const firstPage = await fetchAllUsersApi("", 1, PAGE_SIZE);
        if (
          firstPage?.status !== "success" ||
          !Array.isArray(firstPage.data?.content)
        ) {
          throw new Error(firstPage?.message || "Could not load enrollments.");
        }

        const totalUsers = Number(firstPage.data.totalElements);
        if (!Number.isSafeInteger(totalUsers) || totalUsers < 0) {
          throw new Error("The users API returned an invalid user count.");
        }

        const pages = [firstPage.data.content];
        const totalPages = Math.ceil(totalUsers / PAGE_SIZE);
        for (let firstPageInBatch = 2; firstPageInBatch <= totalPages; firstPageInBatch += 4) {
          const lastPageInBatch = Math.min(firstPageInBatch + 3, totalPages);
          const batch = await Promise.all(
            Array.from({ length: lastPageInBatch - firstPageInBatch + 1 }, (_, index) =>
              fetchAllUsersApi("", firstPageInBatch + index, PAGE_SIZE),
            ),
          );
          batch.forEach((response) => {
            if (
              response?.status !== "success" ||
              !Array.isArray(response.data?.content)
            ) {
              throw new Error(response?.message || "Could not load enrollments.");
            }
            pages.push(response.data.content);
          });
        }

        const records = pages.flat();
        if (records.length !== totalUsers) {
          throw new Error("The users API returned an incomplete enrollment list.");
        }
        if (!cancelled) setEnrollmentUsers(records.map(normalizeUser));
      } catch (error) {
        console.error("Failed to load overview enrollments:", error);
      }
    };

    loadEnrollmentUsers();
    return () => {
      cancelled = true;
    };
  }, []);

  // ── Live activity SSE feed ───────────────────────────────────────
  const { items: feed, connectionStatus } = useEventStream({
    endpoint: buildSseUrl("admin/activity-logs/stream"),
    eventName: "activity",
    mapEvent: mapBackendLog,
    maxItems: 50,
  });

  const connMeta = {
    live: { dot: "bg-emerald-400 animate-pulse", text: "text-emerald-400", label: "Live" },
    connecting: { dot: "bg-slate-500", text: "text-slate-400", label: "Connecting…" },
    reconnecting: { dot: "bg-amber-400 animate-pulse", text: "text-amber-400", label: "Reconnecting…" },
  }[connectionStatus] ?? { dot: "bg-slate-500", text: "text-slate-400", label: "Connecting…" };

  const enrollmentSchemes = enrollmentUsers.flatMap((user) => user.schemes);
  const overviewSchemeNames = Array.from(
    new Set(enrollmentSchemes.map((scheme) => scheme.name)),
    //sort scheme by enrollement date, latest first
  ).sort((first, second) => second.localeCompare(first));
  const visibleEnrollmentSchemes = selectedOverviewScheme
    ? enrollmentSchemes.filter((scheme) => scheme.name === selectedOverviewScheme)
    : enrollmentSchemes;

  // ── Doughnut: scheme AUM ─────────────────────────────────────────
  const schemeAUM = stats?.schemeAUM ?? [];
  const doughnutData = {
    labels: schemeAUM.map((s) => s.schemeName),
    datasets: [{
      data: schemeAUM.map((s) => Number(s.aum)),
      backgroundColor: SCHEME_PALETTE.slice(0, schemeAUM.length),
      borderWidth: 0,
      hoverOffset: 8,
    }],
  };
  const doughnutOptions = {
    responsive: true, maintainAspectRatio: false, cutout: "70%",
    plugins: {
      legend: { display: false },
      tooltip: {
        backgroundColor: "#0f172a", borderColor: "#1e293b", borderWidth: 1,
        titleColor: "#e2e8f0", bodyColor: "#e2e8f0", padding: 10, cornerRadius: 12, displayColors: true,
        callbacks: { label: (i) => ` ${currency(i.parsed)}` },
      },
    },
  };

  // ── Bar: withdrawal status ───────────────────────────────────────
  const breakdown = stats?.statusBreakdown ?? {};
  const breakdownLabels = Object.keys(breakdown);
  const barData = {
    labels: breakdownLabels,
    datasets: [{
      label: "Count",
      data: breakdownLabels.map((k) => Number(breakdown[k])),
      backgroundColor: breakdownLabels.map((k) => STATUS_COLORS[k] ?? "#64748b"),
      borderRadius: 6,
      borderSkipped: false,
    }],
  };
  const barOptions = {
    responsive: true, maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: {
        backgroundColor: "#0f172a", borderColor: "#1e293b", borderWidth: 1,
        titleColor: "#e2e8f0", bodyColor: "#e2e8f0", padding: 10, cornerRadius: 12, displayColors: false,
      },
    },
    scales: {
      x: { grid: { display: false }, border: { display: false }, ticks: { color: "#64748b", font: { size: 10 } } },
      y: { grid: { color: "#1e293b" }, border: { display: false }, ticks: { color: "#64748b", font: { size: 10 }, stepSize: 1 } },
    },
  };

  if (loading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <div className="h-8 w-8 animate-spin rounded-full border-2 border-slate-700 border-t-teal-400" />
          <p className="text-xs text-slate-500">Loading overview…</p>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* ── Stat Cards ── */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          icon={Wallet}
          label="Total AUM"
          value={currency(Number(stats?.totalAUM ?? 0))}
          delta="All approved investments"
          deltaPositive
          accent="bg-emerald-500/15"
          textcolor="text-emerald-400"
        />
        <StatCard
          icon={Users}
          label="Active Investors"
          value={(stats?.activeInvestors ?? 0).toLocaleString("en-IN")}
          delta="Users with live scheme"
          deltaPositive
          accent="bg-indigo-500/15"
          textcolor="text-indigo-400"
        />
        <StatCard
          icon={Clock}
          label="Pending Withdrawals"
          value={`${currency(Number(stats?.pendingWithdrawalAmount ?? 0))}`}
          delta={`${stats?.pendingWithdrawalCount ?? 0} request(s) awaiting approval`}
          deltaPositive={false}
          accent="bg-amber-500/15"
          textcolor="text-amber-400"
        />
        <StatCard
          icon={AlertTriangle}
          label="Open Issues"
          value={stats?.openIssues ?? 0}
          delta="Unresolved support tickets"
          deltaPositive={false}
          accent="bg-rose-500/15"
          textcolor="text-rose-400"
        />
      </div>

      {/* ── Inflow Chart + Live Feed ── */}
      <div className="grid grid-cols-1 gap-4 xl:grid-cols-5">
        {/* Enrollment timeline */}
        <div className="space-y-3 xl:col-span-3">
          <div className="flex justify-end">
            <label className="sr-only" htmlFor="overview-scheme-select">Select scheme</label>
            <select
              id="overview-scheme-select"
              value={selectedOverviewScheme}
              onChange={(event) => setSelectedOverviewScheme(event.target.value)}
              className="max-w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-slate-200 outline-none focus:border-emerald-500"
            >
              <option value="">All schemes</option>
              {overviewSchemeNames.map((schemeName) => (
                <option key={schemeName} value={schemeName}>{schemeName}</option>
              ))}
            </select>
          </div>
          <EnrollmentChart
            schemes={visibleEnrollmentSchemes}
            view={selectedOverviewScheme ? "scheme" : "all"}
            selectedScheme={selectedOverviewScheme}
          />
        </div>

        {/* Live Activity feed */}
        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5 xl:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <h3 className="font-display text-sm font-semibold text-slate-200">Live Activity</h3>
            <span className={`flex items-center gap-1.5 text-xs font-body ${connMeta.text}`}>
              <span className={`h-1.5 w-1.5 rounded-full ${connMeta.dot}`} />
              {connMeta.label}
            </span>
          </div>
          <div className="scrollbar-thin max-h-56 space-y-3 overflow-y-auto pr-1">
            {feed.length === 0 && (
              <p className="py-8 text-center text-xs text-slate-600">Waiting for events…</p>
            )}
            {feed.map((event) => (
              <div key={event.id} className="animate-feed-in flex items-start gap-3 border-b border-slate-800/60 pb-3 last:border-0">
                <span className={`mt-1 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg ${event.type === "withdrawal" ? "bg-amber-500/10 text-amber-400"
                  : event.type === "deposit" ? "bg-emerald-500/10 text-emerald-400"
                    : "bg-indigo-500/10 text-indigo-400"}`}>
                  <span className={`h-2 w-2 rounded-full ${TYPE_DOT[event.type] ?? "bg-slate-500"}`} />
                </span>
                <div className="min-w-0 flex-1">
                  <p className="text-xs text-slate-300 font-body truncate">
                    <span className="font-medium text-slate-100">{event.name}</span>{" "}{event.text}
                    {event.amount && <span className="font-mono text-slate-200"> {event.amount}</span>}
                  </p>
                  <p className="text-[10px] text-slate-600 font-mono">{event.time}</p>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* ── Doughnut + Bar ── */}
      <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">
        {/* Doughnut: AUM by scheme */}
        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
  <div className="mb-4">
    <h3 className="font-display text-sm font-semibold text-slate-200">Investment by Scheme</h3>
    <p className="text-xs text-slate-500 font-body mt-0.5">AUM distribution across active plans</p>
  </div>

  {schemeAUM.length === 0 ? (
    <div className="flex h-48 items-center justify-center text-xs text-slate-600">
      No approved investments yet
    </div>
  ) : (
    <div className="flex flex-col items-center gap-8">
      {/* Chart centered */}
      <div className="mx-auto h-64 w-64 shrink-0">
        <Doughnut data={doughnutData} options={doughnutOptions} />
      </div>

      {/* Legend below, full width */}
      <ul className="grid w-full grid-cols-1 gap-x-10 gap-y-2.5 text-xs sm:grid-cols-2 xl:grid-cols-3">
        {schemeAUM.map((s, i) => (
          <li
            key={s.schemeName}
            className="flex min-w-0 items-center gap-2 border-b border-slate-800/60 pb-1.5"
          >
            <span
              className="h-2.5 w-2.5 shrink-0 rounded-full"
              style={{ backgroundColor: SCHEME_PALETTE[i % SCHEME_PALETTE.length] }}
            />
            <span className="min-w-0 flex-1 truncate text-slate-400" title={s.schemeName}>
              {s.schemeName}
            </span>
            <span className="shrink-0 font-mono text-slate-300">
              {currency(Number(s.aum))}
            </span>
          </li>
        ))}
      </ul>
    </div>
  )}
</div>

        {/* Bar: transaction status breakdown */}
        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
          <div className="mb-4">
            <h3 className="font-display text-sm font-semibold text-slate-200">Transaction Status Breakdown</h3>
            <p className="text-xs text-slate-500 font-body mt-0.5">All-time count by status</p>
          </div>
          <div className="h-48">
            {breakdownLabels.length === 0
              ? <div className="flex h-full items-center justify-center text-xs text-slate-600">No transactions yet</div>
              : <Bar data={barData} options={barOptions} />
            }
          </div>
        </div>
      </div>
    </div>
  );
}
