import { useState } from "react";
import { CheckCircle2, Flag, RefreshCw, X } from "lucide-react";
import { FIELD_CLASS, REASONS } from "./taskConstants";

export default function TaskActionDialog({
  action,
  record,
  options,
  saving,
  onClose,
  onSubmit,
}) {
  const isFlag = action === "FLAG";
  const [reasonCode, setReasonCode] = useState(
    REASONS[record.recordType]?.[0]?.[0] ?? "OTHER",
  );
  const [remarks, setRemarks] = useState("");
  const [proof, setProof] = useState(null);
  const [decision, setDecision] = useState("RESOLVE");
  const [correctedSchemeId, setCorrectedSchemeId] = useState("");
  const [correctedAmount, setCorrectedAmount] = useState("");
  const schemeOptions = (options.schemes ?? []).filter(
    (scheme) => scheme.category === record.schemeCategory,
  );

  const submit = (event) => {
    event.preventDefault();
    onSubmit(
      isFlag
        ? { reasonCode, remarks, proof }
        : {
            decision,
            remarks,
            correctedSchemeId: correctedSchemeId || null,
            correctedAmount: correctedAmount ? Number(correctedAmount) : null,
          },
    );
  };

  return (
    <div
      className="fixed inset-0 z-[70] flex items-center justify-center bg-slate-950/80 p-4 backdrop-blur-sm"
      role="presentation"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <form
        role="dialog"
        aria-modal="true"
        aria-labelledby="task-action-title"
        onSubmit={submit}
        className="max-h-[90vh] w-full max-w-xl space-y-4 overflow-y-auto rounded-2xl border border-slate-700 bg-slate-900 p-5 shadow-2xl"
      >
        <div className="flex items-start justify-between gap-4">
          <div>
            <h3 id="task-action-title" className="font-semibold text-slate-100">
              {isFlag ? "Flag discrepancy" : "Review flagged record"}
            </h3>
            <p className="mt-1 text-sm text-slate-400">
              {record.userName} · {record.schemeName}
            </p>
            <p className="mt-1 text-xs text-slate-500">
              {record.recordType === "ENROLLMENT"
                ? "Scheme enrollment"
                : "Daily deposit"}
              {record.amount != null &&
                ` · ₹${Number(record.amount).toLocaleString("en-IN")}`}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="rounded-lg p-2 text-slate-400 hover:bg-slate-800"
          >
            <X size={18} />
          </button>
        </div>
        {isFlag ? (
          <>
            <label className="block text-sm text-slate-300">
              Discrepancy reason
              <select
                required
                className={FIELD_CLASS}
                value={reasonCode}
                onChange={(event) => setReasonCode(event.target.value)}
              >
                {(REASONS[record.recordType] ?? REASONS.DEPOSIT).map(
                  ([value, label]) => (
                    <option key={value} value={value}>
                      {label}
                    </option>
                  ),
                )}
              </select>
            </label>
            <label className="block text-sm text-slate-300">
              Mandatory remarks
              <textarea
                required
                minLength={2}
                maxLength={2000}
                rows={4}
                className={FIELD_CLASS}
                value={remarks}
                onChange={(event) => setRemarks(event.target.value)}
                placeholder="Explain what does not match."
              />
            </label>
            {record.recordType === "DEPOSIT" && (
              <label className="block text-sm text-slate-300">
                Proof / screenshot (optional)
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/webp"
                  className={`${FIELD_CLASS} file:mr-3 file:rounded-md file:border-0 file:bg-slate-800 file:px-3 file:py-1 file:text-xs`}
                  onChange={(event) =>
                    setProof(event.target.files?.[0] ?? null)
                  }
                />
                <span className="mt-1 block text-xs text-slate-500">
                  PNG, JPEG or WebP, max 5 MB.
                </span>
              </label>
            )}
          </>
        ) : (
          <>
            <label className="block text-sm text-slate-300">
              Resolution
              <select
                className={FIELD_CLASS}
                value={decision}
                onChange={(event) => setDecision(event.target.value)}
              >
                <option value="RESOLVE">Resolve &amp; close</option>
                <option value="RETURN">Send back for re-verification</option>
                {record.recordType === "DEPOSIT" && (
                  <option value="REJECT">Reject deposit entry</option>
                )}
              </select>
            </label>
            {record.recordType === "ENROLLMENT" && (
              <label className="block text-sm text-slate-300">
                Correct mapped scheme (optional)
                <select
                  className={FIELD_CLASS}
                  value={correctedSchemeId}
                  onChange={(event) => setCorrectedSchemeId(event.target.value)}
                >
                  <option value="">Keep current scheme mapping</option>
                  {schemeOptions.map((scheme) => (
                    <option key={scheme.id} value={scheme.id}>
                      {scheme.name}
                    </option>
                  ))}
                </select>
              </label>
            )}
            {record.recordType === "DEPOSIT" && decision !== "REJECT" && (
              <label className="block text-sm text-slate-300">
                Correct deposit amount (optional)
                <input
                  type="number"
                  min="0.01"
                  max="2000"
                  step="0.01"
                  className={FIELD_CLASS}
                  value={correctedAmount}
                  onChange={(event) => setCorrectedAmount(event.target.value)}
                  placeholder={`Current: ₹${Number(record.amount ?? 0).toLocaleString("en-IN")}`}
                />
              </label>
            )}
            {decision === "REJECT" && (
              <p className="rounded-lg border border-rose-900/70 bg-rose-950/40 p-3 text-xs leading-5 text-rose-200">
                This marks the daily-deposit ledger entry as rejected and
                excludes it from the accepted deposit total.
              </p>
            )}
            <p className="rounded-lg border border-amber-900/70 bg-amber-950/30 p-3 text-xs leading-5 text-amber-100">
              Any scheme or amount correction is written to the immutable task
              audit trail with before/after values.
            </p>
            <label className="block text-sm text-slate-300">
              Resolution remarks
              <textarea
                required
                minLength={2}
                maxLength={2000}
                rows={3}
                className={FIELD_CLASS}
                value={remarks}
                onChange={(event) => setRemarks(event.target.value)}
                placeholder="Explain the resolution or correction."
              />
            </label>
          </>
        )}
        <div className="flex justify-end gap-2 pt-1">
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg border border-slate-700 px-4 py-2 text-sm text-slate-300 hover:bg-slate-800"
          >
            Cancel
          </button>
          <button
            disabled={saving}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold disabled:opacity-50 ${isFlag ? "bg-rose-500 text-white" : "bg-emerald-500 text-slate-950"}`}
          >
            {saving ? (
              <RefreshCw size={15} className="animate-spin" />
            ) : isFlag ? (
              <Flag size={15} />
            ) : (
              <CheckCircle2 size={15} />
            )}
            {isFlag ? "Flag for review" : "Save resolution"}
          </button>
        </div>
      </form>
    </div>
  );
}
