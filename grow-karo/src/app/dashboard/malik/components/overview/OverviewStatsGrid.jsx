import { AlertTriangle, Clock, Users, Wallet } from "lucide-react";
import StatCard from "../StatCard";
import { currency } from "../../utils";

export default function OverviewStatsGrid({ stats }) {
  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <StatCard
        icon={Wallet}
        label="Total AUM"
        value={currency(Number(stats?.totalAUM ?? 0))}
        delta="All approved investments"
        deltaPositive
        accent="bg-emerald-500/15"
        textcolor="text-emerald-400"
      />
      <StatCard
        icon={Users}
        label="Active Investors"
        value={(stats?.activeInvestors ?? 0).toLocaleString("en-IN")}
        delta="Users with live scheme"
        deltaPositive
        accent="bg-indigo-500/15"
        textcolor="text-indigo-400"
      />
      <StatCard
        icon={Clock}
        label="Pending Withdrawals"
        value={currency(Number(stats?.pendingWithdrawalAmount ?? 0))}
        delta={`${stats?.pendingWithdrawalCount ?? 0} request(s) awaiting approval`}
        deltaPositive={false}
        accent="bg-amber-500/15"
        textcolor="text-amber-400"
      />
      <StatCard
        icon={AlertTriangle}
        label="Open Issues"
        value={stats?.openIssues ?? 0}
        delta="Unresolved support tickets"
        deltaPositive={false}
        accent="bg-rose-500/15"
        textcolor="text-rose-400"
      />
    </div>
  );
}
