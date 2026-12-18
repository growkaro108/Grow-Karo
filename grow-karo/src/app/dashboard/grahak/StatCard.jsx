import MiniChartInstance from "./MiniChart";

export default function StatCard({
  title,
  value,
  label,
  trendData,
  trendColor,
  featured = false,
}) {
  return (
    <div
      className={`p-6 rounded-2xl flex items-center justify-between gap-4 transition-all duration-200 ${
        featured
          ? "bg-linear-to-b from-emerald-800 to-emerald-950 text-emerald-50 border border-emerald-700/60 shadow-lg shadow-emerald-950/25"
          : "bg-white text-slate-900 border border-emerald-900/10 shadow-sm hover:border-emerald-800/25 hover:shadow-md"
      }`}
    >
      <div className="flex flex-col items-start min-w-0">
        <p
          className={`text-xs font-bold uppercase tracking-wider truncate w-full ${
            featured ? "text-emerald-200/85" : "text-slate-400"
          }`}
        >
          {title}
        </p>

        <p
          className={`text-2xl sm:text-3xl font-semibold mt-2 tracking-tight truncate w-full ${
            featured ? "text-white" : "text-slate-900"
          }`}
        >
          {value}
        </p>

        <div className="mt-2">{label}</div>
      </div>

      <div
        className={`shrink-0 rounded-xl p-2 ${
          featured ? "bg-emerald-900/50" : "bg-emerald-950/3"
        }`}
      >
        <MiniChartInstance
          dataPoints={trendData}
          color={trendColor ?? (featured ? "#6ee7b7" : "#065f46")}
        />
      </div>
    </div>
  );
}
