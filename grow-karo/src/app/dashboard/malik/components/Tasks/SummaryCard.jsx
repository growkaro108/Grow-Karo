export default function SummaryCard({
  label,
  value,
  icon: Icon,
  tone = "slate",
}) {
  const colors = {
    slate: "text-slate-300 bg-slate-800/70",
    emerald: "text-emerald-300 bg-emerald-950/60",
    rose: "text-rose-300 bg-rose-950/60",
    sky: "text-sky-300 bg-sky-950/60",
  };

  return (
    <div className="rounded-xl border border-slate-800 bg-slate-900/70 p-4">
      <div className="flex items-center justify-between gap-2">
        <p className="text-sm text-slate-400">{label}</p>
        <span className={`rounded-lg p-2 ${colors[tone]}`}>
          <Icon size={16} />
        </span>
      </div>
      <p className="mt-3 text-2xl font-semibold text-slate-100">{value}</p>
    </div>
  );
}
