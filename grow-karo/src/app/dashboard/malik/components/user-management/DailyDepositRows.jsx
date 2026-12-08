const inputClass =
  "w-full rounded-md border border-slate-700 bg-slate-900 px-2.5 py-2 text-sm text-slate-100 placeholder:text-slate-600 focus:outline-none focus:ring-1 focus:ring-teal-500 [color-scheme:dark]";

export default function DailyDepositRows({
  rows = [],
  onChange,
  onAdd,
  onRemove,
}) {
  return (
    <details className="space-y-2 rounded-xl border border-teal-900/60 bg-teal-950/15 p-3">
      <summary className="cursor-pointer text-sm font-medium text-teal-300">
        Show Deposits Ledger
      </summary>
      <div className="h-64 space-y-2 overflow-x-auto pr-2">
        <div>
          {/* <p className="text-xs font-semibold text-teal-300">Daily deposits</p> */}
          <p className="mt-1 text-[11px] text-slate-500">
            Each deposit must meet the scheme minimum. Deposits on the same
            calendar day cannot total more than ₹2,000.
          </p>
        </div>
        <div className="grid min-w-[760px] grid-cols-[2rem_repeat(5,minmax(8rem,1fr))_5rem_2rem] gap-2 px-1 text-[10px] text-slate-500">
          <span>No.</span>
          <span>Deposit date</span>
          <span>Amount (₹)</span>
          <span>Payment mode</span>
          <span>Transaction / UTR</span>
          <span>Proof URL</span>
          <span>State</span>
          <span />
        </div>
        {rows.map((row, index) => (
          <div
            key={row.depositId ?? row.id ?? index}
            className="grid min-w-[760px] grid-cols-[2rem_repeat(5,minmax(8rem,1fr))_5rem_2rem] items-center gap-2"
          >
            <span className="text-xs text-slate-500">{index + 1}.</span>
            <input
              aria-label={`Deposit ${index + 1} date`}
              type="date"
              value={row.depositDate ?? ""}
              onChange={(event) =>
                onChange(index, "depositDate", event.target.value)
              }
              className={inputClass}
            />
            <input
              aria-label={`Deposit ${index + 1} amount`}
              type="number"
              min="0.01"
              max="2000"
              step="0.01"
              value={row.depositAmount ?? ""}
              onChange={(event) =>
                onChange(index, "depositAmount", event.target.value)
              }
              className={inputClass}
            />
            <input
              aria-label={`Deposit ${index + 1} payment mode`}
              type="text"
              maxLength={30}
              value={row.paymentMode ?? ""}
              onChange={(event) =>
                onChange(index, "paymentMode", event.target.value)
              }
              className={inputClass}
              placeholder="UPI / cash"
            />
            <input
              aria-label={`Deposit ${index + 1} transaction reference`}
              type="text"
              maxLength={100}
              value={row.transactionReference ?? ""}
              onChange={(event) =>
                onChange(index, "transactionReference", event.target.value)
              }
              className={inputClass}
              placeholder="UTR / reference"
            />
            <input
              aria-label={`Deposit ${index + 1} proof URL`}
              type="url"
              maxLength={500}
              value={row.proofUrl ?? ""}
              onChange={(event) =>
                onChange(index, "proofUrl", event.target.value)
              }
              className={inputClass}
              placeholder="Optional proof URL"
            />
            <span
              className={`text-[10px] ${row.accepted === false ? "text-rose-400" : "text-emerald-500"}`}
            >
              {row.accepted === false ? "Rejected" : "Accepted"}
            </span>
            <button
              type="button"
              aria-label={`Remove deposit ${index + 1}`}
              onClick={() => onRemove(index)}
              disabled={row.accepted === false}
              title={
                row.accepted === false
                  ? "Rejected ledger entries must remain for audit."
                  : undefined
              }
              className="text-sm text-rose-400 hover:text-rose-300 disabled:cursor-not-allowed disabled:opacity-30"
            >
              ×
            </button>
          </div>
        ))}
        <button
          type="button"
          onClick={onAdd}
          className="text-xs font-medium text-teal-300 hover:text-teal-200"
        >
          + Add deposit
        </button>
      </div>
    </details>
  );
}
