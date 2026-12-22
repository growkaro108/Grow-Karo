"use client";

import { useState } from "react";
import EnrollmentChart from "../Report/EnrollmentChart";
import { EnrollmentChartSkeleton } from "./OverviewSkeletons";

export default function EnrollmentTimelinePanel({
  users,
  loading,
}) {
  const [selectedScheme, setSelectedScheme] = useState("");
  const schemes = users.flatMap((user) => user.schemes);
  const schemeNames = Array.from(
    new Set(schemes.map((scheme) => scheme.name)),
  ).sort((first, second) => second.localeCompare(first));
  const visibleSchemes = selectedScheme
    ? schemes.filter((scheme) => scheme.name === selectedScheme)
    : schemes;

  return (
    <div className="space-y-3 xl:col-span-3">
      <div className="flex justify-end">
        {loading ? (
          <div className="h-9 w-36 animate-pulse rounded-lg border border-slate-800 bg-slate-900/70" />
        ) : (
          <>
            <label className="sr-only" htmlFor="overview-scheme-select">
              Select scheme
            </label>
            <select
              id="overview-scheme-select"
              value={selectedScheme}
              onChange={(event) => setSelectedScheme(event.target.value)}
              className="max-w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2 text-xs text-slate-200 outline-none focus:border-emerald-500"
            >
              <option value="">All schemes</option>
              {schemeNames.map((schemeName) => (
                <option key={schemeName} value={schemeName}>
                  {schemeName}
                </option>
              ))}
            </select>
          </>
        )}
      </div>
      {loading ? (
        <EnrollmentChartSkeleton />
      ) : (
        <EnrollmentChart
          schemes={visibleSchemes}
          view={selectedScheme ? "scheme" : "all"}
          selectedScheme={selectedScheme}
        />
      )}
    </div>
  );
}
