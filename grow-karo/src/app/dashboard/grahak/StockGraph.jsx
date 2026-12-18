"use client";

import { formatDateTime } from "@/app/plan/utils/planUtils";
import { userContext } from "@/context/UserContext";
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Title,
  Tooltip,
  Filler,
  Legend,
} from "chart.js";
import { use, useMemo } from "react";
import { Line } from "react-chartjs-2";

ChartJS.register(
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Title,
  Tooltip,
  Filler,
  Legend,
);

export const options = {
  responsive: true,
  maintainAspectRatio: false,
  interaction: {
    mode: "index", // find nearest data point across the x-axis
    intersect: false, // don't require the cursor to be exactly on the point
  },
  plugins: {
    legend: {
      display: false,
    },
    tooltip: {
      enabled: true, // make sure this isn't accidentally false somewhere
      backgroundColor: "#0f172a",
      titleFont: { size: 11, weight: "600" },
      bodyFont: { size: 13, weight: "700" },
      padding: 12,
      cornerRadius: 12,
      displayColors: false,
      callbacks: {
        label: function (context) {
          return `₹${context.raw.toLocaleString("en-IN")}`;
        },
      },
    },
  },
  scales: {
    x: {
      grid: { display: false },
      ticks: { color: "#94a3b8", font: { size: 11, weight: "500" } },
      border: { display: false },
    },
    y: {
      grid: { color: "#f1f5f9" },
      ticks: { color: "#94a3b8", font: { size: 11, weight: "500" } },
      border: { display: false },
    },
  },
};

export default function StockGraph() {
  const { portfolio } = use(userContext);

  // Build [{ date, paidAmount }] from real portfolio holdings
  const dataset1 = useMemo(() => {
    if (!portfolio) return [];
    return (
      portfolio.holdings
        ?.filter((item) => item?.enrollmentDate != null)
        .map((item) => ({
          date: formatDateTime(item?.enrollmentDate).slice(0, 6),
          paidAmount: item?.paidAmount ?? 0,
        })) ?? []
    );
  }, [portfolio]);

  // Transform dataset1 into Chart.js's { labels, datasets } shape
  const chartData = useMemo(() => {
    const labels = dataset1.map((d) => d.date);
    const values = dataset1.map((d) => d.paidAmount);

    return {
      labels,
      datasets: [
        {
          fill: true,
          label: "Paid Amount",
          data: values,
          borderColor: "#0f172a",
          borderWidth: 2.5,
          pointRadius: 0,
          pointHoverRadius: 5,
          pointHoverBackgroundColor: "#0f172a",
          pointHoverBorderColor: "#fff",
          pointHoverBorderWidth: 2,
          tension: 0.35,
          backgroundColor: (context) => {
            const ctx = context.chart.ctx;
            const gradient = ctx.createLinearGradient(0, 0, 0, 200);
            gradient.addColorStop(0, "rgba(15, 23, 42, 0.12)");
            gradient.addColorStop(1, "rgba(15, 23, 42, 0)");
            return gradient;
          },
        },
      ],
    };
  }, [dataset1]);

  if (!portfolio) {
    return (
      <div className="w-full h-72 mt-2 p-6 bg-white border border-slate-200/60 rounded-2xl shadow-sm flex items-center justify-center text-sm text-slate-400">
        Loading portfolio data...
      </div>
    );
  }

  return (
    <div className="w-full h-80 mt-2 p-6 bg-white border border-emerald-900/10 rounded-2xl shadow-sm hover:border-emerald-800/25 hover:shadow-md transition-all duration-200 flex flex-col">
      <div className="flex items-start sm:items-center justify-between gap-4 mb-5 shrink-0">
        <div>
          <h3 className="text-sm font-bold text-slate-900 tracking-tight flex items-center gap-2">
            <span className="h-2 w-2 rounded-full bg-emerald-700" />
            Stock Performance
          </h3>
          <p className="text-xs text-slate-500 font-medium mt-0.5 pl-4">
            Holdings over time
          </p>
        </div>

        <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-800 bg-emerald-950/[0.06] border border-emerald-800/15 px-3 py-1 rounded-full whitespace-nowrap">
          <span className="h-1.5 w-1.5 rounded-full bg-emerald-600" />
          +26.3% This Month
        </span>
      </div>

      <div className="w-full flex-1 min-h-0">
        <Line options={options} data={chartData} />
      </div>
    </div>
  );
}
