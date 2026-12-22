import { Doughnut } from "react-chartjs-2";
import { currency } from "../../utils";

const SCHEME_PALETTE = [
  "#10b981",
  "#6366f1",
  "#f59e0b",
  "#ef4444",
  "#3b82f6",
  "#8b5cf6",
  "#14b8a6",
  "#f97316",
];

export default function SchemeAumPanel({ schemeAUM = [] }) {
  const data = {
    labels: schemeAUM.map((scheme) => scheme.schemeName),
    datasets: [
      {
        data: schemeAUM.map((scheme) => Number(scheme.aum)),
        backgroundColor: SCHEME_PALETTE.slice(0, schemeAUM.length),
        borderWidth: 0,
        hoverOffset: 8,
      },
    ],
  };
  const options = {
    responsive: true,
    maintainAspectRatio: false,
    cutout: "70%",
    plugins: {
      legend: { display: false },
      tooltip: {
        backgroundColor: "#0f172a",
        borderColor: "#1e293b",
        borderWidth: 1,
        titleColor: "#e2e8f0",
        bodyColor: "#e2e8f0",
        padding: 10,
        cornerRadius: 12,
        displayColors: true,
        callbacks: { label: (item) => ` ${currency(item.parsed)}` },
      },
    },
  };

  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
      <div className="mb-4">
        <h3 className="font-display text-sm font-semibold text-slate-200">
          Investment by Scheme
        </h3>
        <p className="text-xs text-slate-500 font-body mt-0.5">
          AUM distribution across active plans
        </p>
      </div>

      {schemeAUM.length === 0 ? (
        <div className="flex h-48 items-center justify-center text-xs text-slate-600">
          No approved investments yet
        </div>
      ) : (
        <div className="flex flex-col items-center gap-8">
          <div className="mx-auto h-64 w-64 shrink-0">
            <Doughnut data={data} options={options} />
          </div>
          <ul className="grid w-full grid-cols-1 gap-x-10 gap-y-2.5 text-xs sm:grid-cols-2 xl:grid-cols-3">
            {schemeAUM.map((scheme, index) => (
              <li
                key={scheme.schemeName}
                className="flex min-w-0 items-center gap-2 border-b border-slate-800/60 pb-1.5"
              >
                <span
                  className="h-2.5 w-2.5 shrink-0 rounded-full"
                  style={{
                    backgroundColor:
                      SCHEME_PALETTE[index % SCHEME_PALETTE.length],
                  }}
                />
                <span
                  className="min-w-0 flex-1 truncate text-slate-400"
                  title={scheme.schemeName}
                >
                  {scheme.schemeName}
                </span>
                <span className="shrink-0 font-mono text-slate-300">
                  {currency(Number(scheme.aum))}
                </span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
