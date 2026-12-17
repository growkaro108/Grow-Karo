import dynamic from "next/dynamic";
import { useState } from "react";
import { useWithdrawals } from "./useWithdrawals";
import WithdrawalFilters from "./WithdrawalFilters";

const WithdrawalConfirmModal = dynamic(() => import("./WithdrawalConfirmModal"), { ssr: false, loading: () => <div className="flex items-center justify-center p-12 text-sm font-medium text-slate-400">Loading withdrawal modal...</div> });
const WithdrawalTable = dynamic(() => import("./WithdrawalTable"), {
  ssr: false,
  loading: () => (
    <div className="flex items-center justify-center h-7 w-full m-3 bg-slate-700 animate-pulse rounded-2xl" />
  ),
});
const SettlementForm = dynamic(
  () => import("../MaturingSchemesPanel/SettleByAdminForm"),
  { ssr: false },
);

export default function WithdrawalsTab({ onDecision }) {
  const [settlementRequest, setSettlementRequest] = useState(null);
  const {
    filter,
    setFilter,
    confirm,
    setConfirm,
    rows,
    loading,
    error,
    actionLoadingId,
    showFilters,
    setShowFilters,
    searchInput,
    setSearchInput,
    method,
    setMethod,
    startDate,
    setStartDate,
    endDate,
    setEndDate,
    minAmount,
    setMinAmount,
    maxAmount,
    setMaxAmount,
    currentPage,
    setCurrentPage,
    pageSize,
    setPageSize,
    totalElements,
    totalPages,
    reason,
    setReason,
    selectedRemitter,
    setSelectedRemitter,
    remitters,
    activeFilterCount,
    clearAllFilters,
    safePage,
    rangeStart,
    rangeEnd,
    pageButtons,
    handleConfirm,
    loadWithdrawals,
  } = useWithdrawals(onDecision);

  return (
    <div className="space-y-4">
      <WithdrawalFilters
        filter={filter}
        setFilter={setFilter}
        searchInput={searchInput}
        setSearchInput={setSearchInput}
        showFilters={showFilters}
        setShowFilters={setShowFilters}
        activeFilterCount={activeFilterCount}
        startDate={startDate}
        setStartDate={setStartDate}
        endDate={endDate}
        setEndDate={setEndDate}
        minAmount={minAmount}
        setMinAmount={setMinAmount}
        maxAmount={maxAmount}
        setMaxAmount={setMaxAmount}
        clearAllFilters={clearAllFilters}
      />

      <WithdrawalTable
        loading={loading}
        rows={rows}
        filter={filter}
        actionLoadingId={actionLoadingId}
        setConfirm={setConfirm}
        onSettle={(userScheme, transactionId) =>
          setSettlementRequest({ userScheme, transactionId })
        }
        totalElements={totalElements}
        pageSize={pageSize}
        setPageSize={setPageSize}
        safePage={safePage}
        rangeStart={rangeStart}
        rangeEnd={rangeEnd}
        totalPages={totalPages}
        pageButtons={pageButtons}
        setCurrentPage={setCurrentPage}
        loadWithdrawals={loadWithdrawals}
        error={error}
      />

      <WithdrawalConfirmModal
        confirm={confirm}
        setConfirm={setConfirm}
        actionLoadingId={actionLoadingId}
        reason={reason}
        setReason={setReason}
        selectedRemitter={selectedRemitter}
        setSelectedRemitter={setSelectedRemitter}
        remitters={remitters}
        handleConfirm={handleConfirm}
      />

      {settlementRequest && (
        <SettlementForm
          userScheme={settlementRequest.userScheme}
          transactionId={settlementRequest.transactionId}
          onClose={() => setSettlementRequest(null)}
          onSuccess={() => {
            setSettlementRequest(null);
            void loadWithdrawals({ silent: true });
          }}
        />
      )}
    </div>
  );
}
