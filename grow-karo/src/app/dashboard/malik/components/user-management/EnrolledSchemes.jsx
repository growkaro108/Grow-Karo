import { useState } from "react";
import dynamic from "next/dynamic";
import DailyDepositLedgerPanel from "./DailyDepositLedgerPanel";
import { keepLettersAndSpaces } from "./format";
import { ChevronDown } from "lucide-react";

const BondCard = dynamic(() => import("./BondCard"), {
  loading: () => (
    <div className="rounded-xl border border-dashed border-slate-700 px-4 py-8 text-center text-sm text-slate-500">
      Loading...
    </div>
  ),
  ssr: false,
});

const SIPCard = dynamic(() => import("./SIPCard"), {
  loading: () => (
    <div className="rounded-xl border border-dashed border-slate-700 px-4 py-8 text-center text-sm text-slate-500">
      Loading...
    </div>
  ),
  ssr: false,
});

// Hides the card by default; a button shows scheme type + bond no and toggles the card.
const STATUS_STYLES = {
  ACTIVE: {
    label: "Active",
    card: "border-emerald-500/30 bg-[#0b171b] hover:border-emerald-400/50",
    accent: "border-l-4 border-l-emerald-400",
    badge: "border-emerald-500/30 bg-emerald-500/15 text-emerald-300",
    dot: "bg-emerald-400",
  },
  WITHDRAWN: {
    label: "Withdrawn",
    card: "border-rose-500/25 bg-[#0e131d]/90 hover:border-rose-400/45",
    accent: "border-l-4 border-l-rose-400/80",
    badge: "border-rose-500/30 bg-rose-500/15 text-rose-300",
    dot: "bg-rose-400",
  },
  MATURED: {
    label: "Matured",
    card: "border-sky-500/30 bg-[#0b1520] hover:border-sky-400/50",
    accent: "border-l-4 border-l-sky-400",
    badge: "border-sky-500/30 bg-sky-500/15 text-sky-300",
    dot: "bg-sky-400",
  },
  PENDING: {
    label: "Pending",
    card: "border-amber-500/30 bg-[#151410] hover:border-amber-400/50",
    accent: "border-l-4 border-l-amber-400",
    badge: "border-amber-500/30 bg-amber-500/15 text-amber-300",
    dot: "bg-amber-400",
  },
  CLOSED: {
    label: "Closed",
    card: "border-slate-700/70 bg-slate-900/50 opacity-85 hover:border-slate-600",
    accent: "border-l-4 border-l-slate-500",
    badge: "border-slate-600/60 bg-slate-800 text-slate-300",
    dot: "bg-slate-400",
  },
  DEFAULT: {
    label: null,
    card: "border-slate-700/80 bg-slate-900/60 hover:border-slate-500",
    accent: "border-l-4 border-l-slate-600",
    badge: "border-slate-600/60 bg-slate-800 text-slate-300",
    dot: "bg-slate-400",
  },
};

function formatStatusLabel(rawStatus) {
  return String(rawStatus)
    .trim()
    .toLowerCase()
    .replace(/[_-]+/g, " ")
    .replace(/\b\w/g, (ch) => ch.toUpperCase());
}

function getStatusConfig(rawStatus) {
  if (!rawStatus) return STATUS_STYLES.DEFAULT;
  const key = String(rawStatus)
    .trim()
    .toUpperCase()
    .replace(/[\s-]+/g, "_");
  const matched = STATUS_STYLES[key] ?? STATUS_STYLES.DEFAULT;
  return {
    ...matched,
    label: matched.label ?? formatStatusLabel(rawStatus),
  };
}

function CollapsibleCard({ bond, children }) {
  const [open, setOpen] = useState(false);

  const schemeType = keepLettersAndSpaces(
    bond.schemeName ?? bond.schemeType ?? bond.planType ?? "Scheme",
  );
  const bondNo =
    bond.bondNo ?? bond.bondNumber ?? bond.bondId ?? bond.userSchemeId ?? "-";
  const statusInfo = getStatusConfig(bond.status ?? bond.state);

  return (
    <div className="space-y-2">
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        aria-expanded={open}
        title={open ? "Hide card" : "Show card"}
        className={`group flex w-full items-center justify-between gap-4 rounded-xl border px-4 py-3.5 text-left transition ${statusInfo.card} ${statusInfo.accent}`}
      >
        {/* Left: Scheme Name & Bond Number */}
        <div className="min-w-0 flex-1 space-y-1">
          <div className="flex items-center gap-1.5 min-w-0">
            <span className="shrink-0 text-xs font-medium text-slate-400">
              Scheme :
            </span>
            <span
              className="truncate text-sm font-semibold text-slate-100"
              title={schemeType}
            >
              {schemeType}
            </span>
          </div>

          <div className="flex flex-wrap items-center gap-1.5 text-xs">
            <span className="text-slate-400">Bond no:</span>
            <span className="font-mono text-xs font-semibold tracking-wide text-slate-200">
              {bondNo}
            </span>
          </div>
        </div>

        {/* Right: Status Badge + Expand/Collapse Chevron */}
        <div className="flex shrink-0 items-center gap-2.5">
          {statusInfo.label && (
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-medium ${statusInfo.badge}`}
            >
              <span className={`h-1.5 w-1.5 rounded-full ${statusInfo.dot}`} />
              {statusInfo.label}
            </span>
          )}

          <span className="flex h-8 w-8 items-center justify-center text-slate-400 transition group-hover:border-slate-500 group-hover:text-slate-100">
            <ChevronDown
              className={`h-4 w-4 transition-transform duration-200 ${
                open ? "rotate-180" : ""
              }`}
            />
          </span>
        </div>
      </button>

      {open && children}
    </div>
  );
}
export default function EnrolledSchemes({
  bonds,
  user,
  ledgerEdits,
  sipLedgerEdits = {},
  savingSipLedgerId,
  bondForms,
  nominees,
  onProfitFieldChange,
  onRedeemFieldChange,
  onAddProfitRow,
  onAddRedeemRow,
  onSaveLedgers,
  onStartEditingScheme,
  onBondFormChange,
  onSaveBond,
  onViewBond,
  savingBond,
  setSavingBond,
  viewUser,
  // SIP-specific
  onSipInstallmentChange,
  onAddSipInstallment,
  onSaveSipLedger,
  dailyDepositEdits = {},
  onDailyDepositChange,
  onAddDailyDeposit,
  onRemoveDailyDeposit,
  onSaveDailyDeposits,
  logoUrl,
  stampUrl,
}) {
  return (
    <section>
      <div className="mb-3 flex items-center justify-between">
        <h3 className="font-[Space_Grotesk] text-sm font-semibold uppercase tracking-wide text-slate-500">
          Joined schemes
        </h3>
        {bonds.length > 0 && (
          <span className="text-xs text-slate-500">{bonds.length} total</span>
        )}
      </div>
      {bonds.length === 0 ? (
        <div className="rounded-xl border border-dashed border-slate-700 px-4 py-8 text-center text-sm text-slate-500">
          No bonds issued yet.
        </div>
      ) : (
        <div className="space-y-4">
          {bonds.map((bond) => {
            const id = bond.userSchemeId;
            const isSip = bond.planType === "SIP" || bond.schemeType === "SIP";
            const isDailyDeposit = bond.planType === "DAILY_DEPOSIT";

            if (isSip) {
              return (
                <CollapsibleCard key={id} bond={bond}>
                  <SIPCard
                    bond={bond}
                    user={user}
                    viewUser={viewUser}
                    sipLedger={sipLedgerEdits[id] || bond.sipLedger || []}
                    onInstallmentChange={(index, field, value) =>
                      onSipInstallmentChange?.(id, index, field, value)
                    }
                    onAddInstallment={() => onAddSipInstallment?.(id)}
                    onSaveLedger={() => onSaveSipLedger?.(id)}
                    onViewBond={onViewBond}
                    savingLedger={savingSipLedgerId === id}
                    bondFormState={bondForms[id] ?? {}}
                    onBondFormChange={(field, value) =>
                      onBondFormChange(id, field, value)
                    }
                    onSaveBond={() => onSaveBond(bond)}
                    savingBond={savingBond}
                    onStartEditingScheme={() => onStartEditingScheme(bond)}
                    editingScheme={false}
                    schemeEditForm={{}}
                    onCancelEditingScheme={() => {}}
                    onSchemeEditFieldChange={() => {}}
                    onSaveSchemeDetails={() => {}}
                    savingSchemeDetails={false}
                    logoUrl={logoUrl}
                    stampUrl={stampUrl}
                  />
                </CollapsibleCard>
              );
            }

            const regularBondCard = (
              <BondCard
                bond={bond}
                user={user}
                profitRows={ledgerEdits[id]?.profitLedger ?? []}
                reedemRows={ledgerEdits[id]?.reedemLedger ?? []}
                bondFormState={bondForms[id] ?? {}}
                onProfitFieldChange={(index, field, value) =>
                  onProfitFieldChange(id, index, field, value)
                }
                onReedemFieldChange={(index, field, value) =>
                  onRedeemFieldChange(id, index, field, value)
                }
                onAddProfitRow={() => onAddProfitRow(id)}
                onAddReedemRow={() => onAddRedeemRow(id)}
                onSaveLedgers={() => onSaveLedgers(id)}
                nominees={nominees}
                onStartEditingScheme={() => onStartEditingScheme(bond)}
                onBondFormChange={(field, value) =>
                  onBondFormChange(id, field, value)
                }
                onSaveBond={() => onSaveBond(bond)}
                onViewBond={onViewBond}
                savingBond={savingBond}
                setSavingBond={setSavingBond}
                viewUser={viewUser}
              />
            );

            if (isDailyDeposit) {
              return (
                <CollapsibleCard key={id} bond={bond}>
                  <div className="space-y-2">
                    {regularBondCard}
                    <DailyDepositLedgerPanel
                      bond={bond}
                      user={user}
                      rows={
                        dailyDepositEdits[id] ?? bond.dailyDepositLedger ?? []
                      }
                      onChange={(index, field, value) =>
                        onDailyDepositChange?.(id, index, field, value)
                      }
                      onAdd={() => onAddDailyDeposit?.(id)}
                      onRemove={(index) => onRemoveDailyDeposit?.(id, index)}
                      onSave={() => onSaveDailyDeposits?.(id)}
                      saving={savingSipLedgerId === id}
                    />
                  </div>
                </CollapsibleCard>
              );
            }

            return (
              <CollapsibleCard key={id} bond={bond}>
                {regularBondCard}
              </CollapsibleCard>
            );
          })}
        </div>
      )}
    </section>
  );
}
