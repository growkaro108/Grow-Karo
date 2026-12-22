export function OverviewLoadingSkeleton() {
  return (
    <div
      className="space-y-6"
      aria-busy="true"
      aria-live="polite"
      aria-label="Loading overview dashboard"
    >
      <span className="sr-only">Loading overview data…</span>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {Array.from({ length: 4 }, (_, index) => (
          <div
            key={index}
            className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5"
          >
            <div className="flex items-center justify-between">
              <div className="h-3.5 w-28 animate-pulse rounded bg-slate-800" />
              <div className="h-9 w-9 animate-pulse rounded-xl bg-slate-800" />
            </div>
            <div className="mt-4 h-7 w-36 animate-pulse rounded bg-slate-800/90" />
            <div className="mt-3 h-3 w-44 max-w-full animate-pulse rounded bg-slate-800/70" />
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 gap-4 xl:grid-cols-5">
        <div className="space-y-3 xl:col-span-3">
          <div className="flex justify-end">
            <div className="h-9 w-36 animate-pulse rounded-lg border border-slate-800 bg-slate-900/70" />
          </div>
          <EnrollmentChartSkeleton />
        </div>
        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5 xl:col-span-2">
          <div className="mb-5 flex items-center justify-between">
            <div className="h-4 w-28 animate-pulse rounded bg-slate-800" />
            <div className="h-3 w-12 animate-pulse rounded bg-slate-800/70" />
          </div>
          <div className="space-y-4">
            {Array.from({ length: 4 }, (_, index) => (
              <div key={index} className="flex items-start gap-3">
                <div className="h-7 w-7 animate-pulse rounded-lg bg-slate-800" />
                <div className="flex-1 space-y-2 pt-1">
                  <div className="h-3 w-4/5 animate-pulse rounded bg-slate-800" />
                  <div className="h-2.5 w-1/3 animate-pulse rounded bg-slate-800/70" />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">
        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
          <div className="mb-5 space-y-2">
            <div className="h-4 w-36 animate-pulse rounded bg-slate-800" />
            <div className="h-3 w-52 max-w-full animate-pulse rounded bg-slate-800/70" />
          </div>
          <div className="flex min-h-72 flex-col items-center justify-center gap-6">
            <div className="h-44 w-44 animate-pulse rounded-full border-18 border-slate-800 bg-slate-900" />
            <div className="grid w-full grid-cols-2 gap-3">
              {Array.from({ length: 4 }, (_, index) => (
                <div key={index} className="h-3 animate-pulse rounded bg-slate-800/80" />
              ))}
            </div>
          </div>
        </div>
        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
          <div className="mb-5 space-y-2">
            <div className="h-4 w-28 animate-pulse rounded bg-slate-800" />
            <div className="h-3 w-48 max-w-full animate-pulse rounded bg-slate-800/70" />
          </div>
          <div className="grid min-h-72 grid-cols-1 gap-2.5 sm:grid-cols-2">
            {Array.from({ length: 6 }, (_, index) => (
              <div
                key={index}
                className="flex min-h-20 animate-pulse items-center gap-3 rounded-xl border border-slate-800/80 bg-slate-950/30 p-3.5"
              >
                <div className="h-9 w-9 shrink-0 rounded-lg bg-slate-800" />
                <div className="min-w-0 flex-1 space-y-2">
                  <div className="h-2.5 w-2/3 rounded bg-slate-800" />
                  <div className="h-3.5 w-1/2 rounded bg-slate-700/80" />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export function EnrollmentChartSkeleton() {
  return (
    <div
      className="relative overflow-hidden rounded-2xl border border-white/10 bg-linear-to-br from-white/6 to-white/1 p-5"
      aria-hidden="true"
    >
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="space-y-2">
          <div className="h-4 w-40 animate-pulse rounded bg-slate-700/80" />
          <div className="h-3 w-56 max-w-full animate-pulse rounded bg-slate-800" />
        </div>
        <div className="h-7 w-36 animate-pulse rounded-xl bg-slate-800/80" />
      </div>
      <div className="relative mt-5 h-64 overflow-hidden rounded-xl border border-white/5 bg-slate-950/20 sm:h-72">
        <div className="absolute inset-5 flex flex-col justify-between">
          {Array.from({ length: 4 }, (_, index) => (
            <div key={index} className="h-px w-full bg-white/5" />
          ))}
        </div>
        <div className="absolute inset-x-8 bottom-5 top-8 flex items-end justify-around gap-3">
          {[36, 58, 44, 76, 52, 88, 64, 42].map((height, index) => (
            <div
              key={index}
              className="w-full max-w-7 animate-pulse rounded-t-md bg-emerald-500/15"
              style={{ height: `${height}%` }}
            />
          ))}
        </div>
      </div>
    </div>
  );
}
