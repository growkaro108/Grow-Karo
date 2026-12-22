import { createElement } from "react";
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Cpu,
  Database,
  Gauge,
  HardDrive,
  Hourglass,
  MemoryStick,
  Network,
  Server,
  Timer,
  Zap,
} from "lucide-react";

const GROUPS = [
  { id: "database", title: "Database", icon: Database },
  { id: "api", title: "API", icon: Network },
  { id: "server", title: "Server", icon: Server },
];

// Metrics whose value starts with a percentage of a fixed capacity.
const METERED = ["pool load", "heap", "disk"];

const CONNECTION = {
  live: {
    label: "Live",
    text: "text-cyan-300",
    dot: "bg-cyan-400",
    pulse: true,
  },
  connecting: {
    label: "Connecting",
    text: "text-slate-400",
    dot: "bg-slate-400",
    pulse: true,
  },
  reconnecting: {
    label: "Reconnecting",
    text: "text-amber-300",
    dot: "bg-amber-400",
    pulse: true,
  },
  delayed: {
    label: "Update delayed",
    text: "text-amber-300",
    dot: "bg-amber-400",
    pulse: false,
  },
};

const TONES = {
  healthy: {
    title: "All systems operational",
    box: "border-emerald-500/20 bg-emerald-500/[0.06]",
    icon: "bg-emerald-500/15 text-emerald-400",
    Icon: CheckCircle2,
  },
  attention: {
    title: "Needs attention",
    box: "border-amber-500/25 bg-amber-500/[0.07]",
    icon: "bg-amber-500/15 text-amber-400",
    Icon: AlertTriangle,
  },
  stale: {
    title: "Showing last known status",
    box: "border-slate-700 bg-slate-800/40",
    icon: "bg-slate-700/60 text-slate-300",
    Icon: Hourglass,
  },
};

function getGroup(label) {
  const name = String(label).toLowerCase();
  if (name.startsWith("database") || name.startsWith("db ")) return "database";
  if (name.startsWith("api")) return "api";
  return "server";
}

function getHealthIcon(label) {
  const name = String(label).toLowerCase();
  if (name.includes("waiting")) return Hourglass;
  if (name.includes("database") || name.includes("db ")) return Database;
  if (name.includes("latency")) return Timer;
  if (name.includes("error")) return AlertTriangle;
  if (name.includes("requests")) return Zap;
  if (name.includes("heap") || name.includes("memory")) return MemoryStick;
  if (name.includes("disk")) return HardDrive;
  if (name.includes("cpu")) return Cpu;
  if (name.includes("uptime")) return Activity;
  return Gauge;
}

// createElement avoids declaring a component variable during render.
function HealthIcon({ label, ...props }) {
  return createElement(getHealthIcon(label), props);
}

// "45% (460 / 1024 MB)" -> ["45%", "460 / 1024 MB"]
function splitText(text) {
  const match = String(text).match(/^(.*?)\s*\((.*)\)$/);
  return match ? [match[1], match[2]] : [String(text), null];
}

function getPercent(label, value) {
  const name = String(label).toLowerCase();
  if (!METERED.some((key) => name.includes(key))) return null;
  const match = String(value).match(/^(\d+(?:\.\d+)?)%/);
  return match ? Math.min(100, Number(match[1])) : null;
}

function MetricRow({ label, value, status }) {
  const isWarn = status !== "ok";
  const isDown = String(value).toLowerCase() === "down";
  const [name, hint] = splitText(label);
  const [main, detail] = splitText(value);
  const percent = getPercent(label, value);
  const color = isDown
    ? "text-rose-300"
    : isWarn
      ? "text-amber-300"
      : "text-slate-100";

  return (
    <li
      className={`px-3 py-2 ${isDown ? "bg-rose-500/7" : isWarn ? "bg-amber-500/6" : ""}`}
    >
      <div className="flex items-center gap-2">
        <HealthIcon
          label={label}
          className={`h-3.5 w-3.5 shrink-0 ${isDown ? "text-rose-400" : isWarn ? "text-amber-400" : "text-slate-500"}`}
          aria-hidden="true"
        />
        <p
          className="min-w-0 flex-1 truncate text-xs text-slate-300"
          title={label}
        >
          {name}
        </p>
        <p
          className={`shrink-0 font-mono text-xs font-semibold tabular-nums ${color}`}
        >
          {main}
        </p>
        <span
          className={`h-1.5 w-1.5 shrink-0 rounded-full ${isDown ? "bg-rose-400" : isWarn ? "bg-amber-400" : "bg-emerald-400/70"}`}
          role="img"
          aria-label={isDown ? "Down" : isWarn ? "Warning" : "Healthy"}
        />
      </div>
      {(hint || detail) && (
        <div className="ml-5.5 mr-3.5 flex justify-between gap-2 text-[10px] leading-4 text-slate-500">
          <span className="truncate">{hint}</span>
          <span className="shrink-0 font-mono tabular-nums">{detail}</span>
        </div>
      )}
      {percent !== null && (
        <div
          className="ml-5.5 mr-3.5 mt-1.5 h-1 overflow-hidden rounded-full bg-slate-800"
          role="progressbar"
          aria-label={name}
          aria-valuenow={percent}
          aria-valuemin={0}
          aria-valuemax={100}
        >
          <div
            className={`h-full rounded-full transition-[width] duration-700 ${isWarn ? "bg-amber-400" : "bg-cyan-400/80"}`}
            style={{ width: `${percent}%` }}
          />
        </div>
      )}
    </li>
  );
}

export default function SystemHealthPanel({
  healthItems,
  healthUpdatedAt,
  healthConnection,
}) {
  const hasData = healthItems.length > 0;
  const isLoading = !hasData && healthConnection === "connecting";
  const warnings = healthItems.filter((item) => item.status === "warn");
  const healthyCount = healthItems.length - warnings.length;
  const connection = CONNECTION[healthConnection] ?? CONNECTION.connecting;

  // Old warnings stay visible; old "all good" is not presented as current.
  const tone =
    TONES[
      warnings.length > 0
        ? "attention"
        : healthConnection === "live"
          ? "healthy"
          : "stale"
    ];
  const ToneIcon = tone.Icon;

  return (
    <section
      className=" flex max-h-134 min-h-0 flex-col rounded-2xl border border-slate-800 bg-slate-900/60 p-4"
      aria-label="System Health"
    >
      <header className="mb-3 flex shrink-0 items-start justify-between gap-4">
        <div>
          <h3 className="font-display text-sm font-semibold text-slate-100">
            System Health
          </h3>
          <p className="mt-0.5 font-body text-[11px] text-slate-500">
            {healthUpdatedAt
              ? `Updated ${healthUpdatedAt.toLocaleTimeString("en-IN", {
                  hour: "2-digit",
                  minute: "2-digit",
                  second: "2-digit",
                })}`
              : "Awaiting live update"}
          </p>
        </div>
        <span
          className={`inline-flex shrink-0 items-center gap-1.5 rounded-full border border-slate-800 bg-slate-950/50 px-2.5 py-1.5 text-[10px] font-medium ${connection.text}`}
          aria-live="polite"
        >
          <span
            className={`h-1.5 w-1.5 rounded-full ${connection.dot} ${connection.pulse ? "animate-pulse" : ""}`}
          />
          {connection.label}
        </span>
      </header>

      {isLoading ? (
        <div className="animate-pulse space-y-3" aria-hidden="true">
          <div className="h-16 rounded-xl bg-slate-800/50" />
          {Array.from({ length: 3 }, (_, index) => (
            <div key={index} className="h-11 rounded-lg bg-slate-800/30" />
          ))}
        </div>
      ) : !hasData ? (
        <div className="flex min-h-48 flex-col items-center justify-center rounded-xl border border-dashed border-slate-800 bg-slate-950/30 px-6 text-center">
          <div className="mb-3 flex h-11 w-11 items-center justify-center rounded-xl border border-rose-500/20 bg-rose-500/10">
            <AlertTriangle className="h-5 w-5 text-rose-400" />
          </div>
          <p className="text-sm font-medium text-slate-300">
            Health data unavailable
          </p>
          <p className="mt-1 max-w-xs text-xs leading-5 text-slate-500">
            Waiting for the backend. Status will update automatically when the
            connection is restored.
          </p>
        </div>
      ) : (
        <>
          <div
            className={`flex items-center shrink-0 gap-3 rounded-xl border px-3 py-2 ${tone.box}`}
          >
            <div
              className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${tone.icon}`}
            >
              <ToneIcon className="h-4 w-4" aria-hidden="true" />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-semibold text-slate-100">
                {tone.title}
              </p>
              <p className="text-[11px] leading-4 text-slate-400">
                {warnings.length > 0
                  ? warnings.map((item) => splitText(item.label)[0]).join(", ")
                  : "No warnings reported"}
              </p>
            </div>
            <div className="flex shrink-0 items-baseline gap-1.5">
              <p className="font-mono text-base font-semibold tabular-nums text-slate-100">
                {healthyCount}
                <span className="text-slate-500">/{healthItems.length}</span>
              </p>
              <p className="text-[10px] text-slate-500">healthy</p>
            </div>
          </div>

          <div className="mt-3 grid min-h-0 grid-cols-2 items-start gap-3 overflow-y-auto @2xl:grid-cols-1">
            {GROUPS.map((group) => {
              const items = healthItems.filter(
                (item) => getGroup(item.label) === group.id,
              );
              if (items.length === 0) return null;
              const GroupIcon = group.icon;

              return (
                <div
                  key={group.id}
                  className={`min-w-0 ${group.id === "database" ? "col-span-2 @2xl:col-span-1 mt-0.5" : "mt-1.5"}`}
                >
                  <h4 className="mb-1.5 flex items-center gap-1.5 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
                    <GroupIcon className="h-3 w-3" aria-hidden="true" />
                    {group.title}
                  </h4>
                  <ul className="divide-y divide-slate-800/70 overflow-hidden rounded-xl border border-slate-800/80 bg-slate-950/30">
                    {items.map((item) => (
                      <MetricRow key={item.label} {...item} />
                    ))}
                  </ul>
                </div>
              );
            })}
          </div>
        </>
      )}
    </section>
  );
}
