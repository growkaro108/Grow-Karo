import { TYPE_DOT } from "../Activity/activityLogShared";

const CONNECTION_META = {
  live: {
    dot: "bg-emerald-400 animate-pulse",
    text: "text-emerald-400",
    label: "Live",
  },
  connecting: {
    dot: "bg-slate-500",
    text: "text-slate-400",
    label: "Connecting…",
  },
  reconnecting: {
    dot: "bg-amber-400 animate-pulse",
    text: "text-amber-400",
    label: "Reconnecting…",
  },
};

export default function LiveActivityPanel({ feed, connectionStatus }) {
  const connection = CONNECTION_META[connectionStatus] ?? CONNECTION_META.connecting;

  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5 xl:col-span-2">
      <div className="mb-4 flex items-center justify-between">
        <h3 className="font-display text-sm font-semibold text-slate-200">
          Live Activity
        </h3>
        <span
          className={`flex items-center gap-1.5 text-xs font-body ${connection.text}`}
        >
          <span className={`h-1.5 w-1.5 rounded-full ${connection.dot}`} />
          {connection.label}
        </span>
      </div>
      <div className="scrollbar-thin max-h-56 space-y-3 overflow-y-auto pr-1">
        {feed.length === 0 && connectionStatus !== "live" && (
          <div className="space-y-3 py-1" aria-hidden="true">
            {Array.from({ length: 3 }, (_, index) => (
              <div
                key={index}
                className="flex items-start gap-3 border-b border-slate-800/60 pb-3 last:border-0"
              >
                <div className="h-7 w-7 shrink-0 animate-pulse rounded-lg bg-slate-800" />
                <div className="min-w-0 flex-1 space-y-2 pt-1">
                  <div className="h-3 w-4/5 animate-pulse rounded bg-slate-800" />
                  <div className="h-2.5 w-1/3 animate-pulse rounded bg-slate-800/70" />
                </div>
              </div>
            ))}
          </div>
        )}
        {feed.length === 0 && connectionStatus === "live" && (
          <p className="py-8 text-center text-xs text-slate-600">
            No recent activity yet
          </p>
        )}
        {feed.map((event) => (
          <div
            key={event.id}
            className="animate-feed-in flex items-start gap-3 border-b border-slate-800/60 pb-3 last:border-0"
          >
            <span
              className={`mt-1 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg ${
                event.type === "withdrawal"
                  ? "bg-amber-500/10 text-amber-400"
                  : event.type === "deposit"
                    ? "bg-emerald-500/10 text-emerald-400"
                    : "bg-indigo-500/10 text-indigo-400"
              }`}
            >
              <span
                className={`h-2 w-2 rounded-full ${TYPE_DOT[event.type] ?? "bg-slate-500"}`}
              />
            </span>
            <div className="min-w-0 flex-1">
              <p className="truncate text-xs text-slate-300 font-body">
                <span className="font-medium text-slate-100">{event.name}</span>{" "}
                {event.text}
                {event.amount && (
                  <span className="font-mono text-slate-200">
                    {" "}
                    {event.amount}
                  </span>
                )}
              </p>
              <p className="text-[10px] text-slate-600 font-mono">
                {event.time}
              </p>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
