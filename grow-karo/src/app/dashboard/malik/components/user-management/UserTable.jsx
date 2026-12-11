import React from "react";
import { ChevronRight } from "lucide-react";
import StatusPill from "./StatusPill";
import { currency, initials } from "./format";
import TablePagination from "@/components/TablePagination";
import { caluculateTotalInvestedAmount } from "../../utils";

export default function UserTable({
  users,
  onSelect,
  currentPage,
  pageSize,
  totalItems,
  onPageChange,
  onPageSizeChange,
  loading,
}) {
  return (
    <div
      className="hidden overflow-hidden rounded-2xl border border-slate-800 bg-[#111827] shadow-lg shadow-black/20 sm:block "
      title={loading ? "Loading users..." : ""}
    >
      <table className={`w-full text-left ${loading ? "cursor-wait" : ""}`}>
        <thead>
          <tr
            className={`border-b border-slate-800 bg-white/2 text-xs uppercase tracking-wide text-slate-500 ${loading ? "animate-pulse" : ""}`}
          >
            <th className="px-5 py-3 font-medium">User</th>
            <th className="px-5 py-3 font-medium">Scheme</th>
            <th className="px-5 py-3 font-medium">Bonds</th>
            <th className="px-5 py-3 font-medium">Status</th>
            <th className="px-5 py-3 font-medium">Register On</th>
            <th className="px-5 py-3 font-medium">Total invested</th>
            <th className="px-5 py-3" />
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-800">
          {users.map((u) => (
            <tr
              key={u.userId}
              onClick={() => onSelect(u)}
              className="cursor-pointer transition hover:bg-white/3"
            >
              <td className="px-5 py-3.5">
                <div className="flex items-center gap-3">
                  <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-teal-400/10 text-xs font-semibold text-teal-400">
                    {initials(u.name)}
                  </div>
                  <div>
                    <p className="text-sm font-medium text-slate-100">
                      {u.name}
                    </p>
                    <p className="text-xs text-slate-500">{u.email}</p>
                  </div>
                </div>
              </td>
              <td className="px-5 py-3.5 text-sm text-slate-300">
                {u.enrolledSchemes.length > 0
                  ? u.enrolledSchemes[u.enrolledSchemes.length - 1].schemeName
                  : "N/A"}
              </td>
              <td className="px-5 py-3.5 text-sm tabular-nums text-slate-300">
                {u.enrolledSchemes.length}
              </td>
              <td className="px-5 py-3.5">
                <StatusPill status={u.isActive ? "Active" : "Inactive"} />
              </td>
              <td className="px-5 py-3.5 text-sm text-slate-500">
                {u.joined ? u.joined : "N/A"}
                {/* {dateFmt(u.maturityDate)} */}
              </td>
              <td className="px-5 py-3.5 text-sm text-slate-500">
                {u.enrolledSchemes.length > 0
                  ? currency(caluculateTotalInvestedAmount(u))
                  : "0"}
                {/* {dateFmt(u.maturityDate)} */}
              </td>
              <td className="px-5 py-3.5 text-right">
                <ChevronRight className="ml-auto h-4 w-4 text-slate-600" />
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {users.length === 0 && (
        <div className="px-5 py-14 text-center text-sm text-slate-500">
          {/* {loading ? (
            <div className="flex items-center justify-center gap-2">
              <span className="inline-block animate-spin border-t-2 border-r-2 border-slate-300 h-4 w-4 rounded-full"></span>
              <span>Loading users...</span>
            </div>
          ) : ( */}
          {loading
            ? "Retrieving user records, please wait..."
            : "No users match the selected criteria. Please refine your search or filter settings."}
          {/* )} */}
        </div>
      )}

      {/* //pagination button */}
      <TablePagination
        currentPage={currentPage}
        pageSize={pageSize}
        totalItems={totalItems}
        onPageChange={onPageChange}
        onPageSizeChange={onPageSizeChange}
        darkMode={true}
      />
    </div>
  );
}
