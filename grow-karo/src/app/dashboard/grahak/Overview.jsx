import React, { use, useEffect } from "react";
import dynamic from "next/dynamic";
import Image from "next/image";
import TabLoader from "../../../loader/TabLoader";
import { userContext } from "@/context/UserContext";
import { currency } from "../malik/utils";

//dynamic import for Overview component to avoid SSR issues with Chart.js
const StockGraph = dynamic(() => import("./StockGraph"), {
  loading: () => <TabLoader message="Loading stock graph..." />,
  ssr: false,
});

const GRID_COLS_CLASS = {
  2: "lg:grid-cols-2",
  3: "lg:grid-cols-3",
  4: "lg:grid-cols-4",
};

const Overview = () => {
  const {
    authUser,
    portfolio,
    hasPendingWithdrawal,
    setHasPendingWithdrawal,
  } = use(userContext);
  const holding = portfolio?.holdings;
  const approvedSchemes = holding?.filter(
    (scheme) =>
      scheme.isApproved &&
      scheme.status !== "WITHDRAWN" &&
      scheme.reinvestedIntoUserSchemeId === null,
  );
  const totalPendingForInterestWithdrawal = approvedSchemes?.reduce(
    (sum, scheme) => sum + (scheme.pendingSchemeInterestRedeem || 0),
    0,
  );
  const totalPendingWithdrawal = portfolio?.holdings?.reduce(
    (sum, scheme) => sum + (scheme.pendingSchemeRedeem || 0),
    0,
  );

  useEffect(() => {
    if (totalPendingWithdrawal || totalPendingForInterestWithdrawal) {
      setHasPendingWithdrawal(true);
    } else {
      setHasPendingWithdrawal(false);
    }
  }, [
    holding,
    setHasPendingWithdrawal,
    totalPendingForInterestWithdrawal,
    totalPendingWithdrawal,
  ]);

  if (!authUser || !holding) {
    return (
      <div className="grid grid-cols-1 md:grid-cols-4 gap-5">
        {[1, 2, 3, 4].map((card) => (
          <div
            key={card}
            className="bg-white p-6 rounded-2xl border border-emerald-900/10 shadow-sm flex items-end justify-between gap-4 min-h-40"
          >
            <div className="flex flex-col items-start justify-between h-full flex-1 min-w-0">
              <div>
                <p className="text-xs font-bold text-emerald-900/50 uppercase tracking-wider truncate w-full">
                  Net Worth
                </p>
                <p className="text-xl sm:text-[27px] font-medium mt-2 text-slate-900 tracking-tight truncate w-full">
                  ₹ 0.00
                </p>
              </div>

              <span className="text-[11px] font-bold px-2.5 py-0.5 rounded-full inline-block mt-3 max-w-full text-emerald-800 bg-emerald-950/[0.06] border border-emerald-800/15">
                Loading...
              </span>
            </div>

            <div className="shrink-0 select-none pointer-events-none mb-1">
              <div className="w-14 h-14 bg-emerald-950/10 rounded-xl animate-pulse" />
            </div>
          </div>
        ))}
      </div>
    );
  }

  const totalInvestment = approvedSchemes?.reduce(
    (sum, scheme) => sum + (scheme.paidAmount || 0),
    0,
  );
  const totalProfit = approvedSchemes?.reduce(
    (sum, scheme) => sum + (scheme.profit || 0),
    0,
  );
  const totalProfitReedemed = approvedSchemes?.reduce(
    (sum, scheme) => sum + (scheme.profitReedemed || 0),
    0,
  );
  const totalSchemeWithdrawal = approvedSchemes?.reduce(
    (sum, scheme) => sum + (scheme.schemeRedeem || 0),
    0,
  );

  const now = new Date();
  const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);
  const today = new Date(
    now.getFullYear(),
    now.getMonth(),
    now.getDate(),
    23,
    59,
    59,
  );

  const profitFromMonthStartToToday = holding
    .filter((scheme) => scheme.isApproved)
    .reduce((total, scheme) => {
      const paidDate = new Date(scheme.paidDate || scheme.enrollmentDate);
      if (paidDate >= startOfMonth && paidDate <= today) {
        return total + (scheme.profit || 0);
      }
      return total;
    }, 0);

  const investmentSchemeCount = approvedSchemes?.length;
  const totalNetWorth = totalInvestment + totalProfit - totalProfitReedemed;
  const redeemBalance =
    totalProfit - totalProfitReedemed - totalPendingForInterestWithdrawal;
  const totalReedemedProfit = totalProfitReedemed + totalSchemeWithdrawal;

  const cardsData = [
    {
      id: "net-worth",
      title: "Total Net Worth",
      value: currency(totalNetWorth ?? 0),
      badge: `+ ${currency(profitFromMonthStartToToday)} this month`,
      isPositiveBadge: true,
      featured: true,
      imageSrc: "/muscle.png",
    },
    {
      id: "invested-stocks",
      title: "Invested in Stocks",
      value: currency(totalInvestment ?? 0),
      badge: `Allocated across ${investmentSchemeCount ?? 0} schemes`,
      isPositiveBadge: true,
      featured: false,
      imageSrc: "/money.png",
    },
    {
      id: "total-profit",
      title: "Available Balance",
      value: currency(redeemBalance),
      badge: `Total redeemed : ${currency(totalReedemedProfit)}`,
      isPositiveBadge: false,
      featured: false,
      imageSrc: "/profit.png",
    },
    {
      id: "cash-balance",
      title: totalPendingWithdrawal
        ? "Pending Scheme Withdrawals"
        : "Pending Withdrawals",
      value: currency(
        totalPendingWithdrawal || totalPendingForInterestWithdrawal,
      ),
      badge: "submit for approval",
      isPositiveBadge: true,
      featured: false,
      imageSrc: "/pending.png",
    },
  ];

  if (!hasPendingWithdrawal) cardsData.pop();
  if (redeemBalance == 0 && totalReedemedProfit == 0) cardsData.splice(2, 1);

  const gridCount = Math.min(4, Math.max(2, cardsData.length));

  return (
    <div className="flex flex-col gap-6">
      {/* Financial Overview Cards */}
      <div
        className={`grid grid-cols-1 sm:grid-cols-2 ${GRID_COLS_CLASS[gridCount]} gap-6`}
      >
        {cardsData.map((card) => (
          <div
            key={card.id}
            className={`p-6 rounded-2xl flex items-end justify-between gap-4 min-h-40 transition-all duration-200 ${
              card.featured
                ? "bg-gradient-to-b from-emerald-800 to-emerald-950 text-emerald-50 border border-emerald-700/60 shadow-lg shadow-emerald-950/25"
                : "bg-white text-slate-900 border border-emerald-900/10 shadow-sm hover:border-emerald-800/25 hover:shadow-md"
            }`}
          >
            {/* Left Side: Text Metric Area */}
            <div className="flex flex-col items-start justify-between h-full flex-1 min-w-0">
              <div className="w-full">
                <p
                  className={`text-xs font-bold uppercase tracking-wider truncate w-full ${
                    card.featured ? "text-emerald-200/85" : "text-slate-400"
                  }`}
                >
                  {card.title}
                </p>
                <p
                  className={`text-xl sm:text-[27px] font-semibold mt-2 tracking-tight truncate w-full ${
                    card.featured ? "text-white" : "text-slate-900"
                  }`}
                >
                  {card.value}
                </p>
              </div>

              <span
                className={`text-[11px] font-semibold px-2.5 py-0.5 rounded-full inline-block mt-3 max-w-full truncate ${
                  card.featured
                    ? "text-emerald-100 bg-emerald-900/70 border border-emerald-600/40"
                    : card.isPositiveBadge
                      ? "text-emerald-800 bg-emerald-950/[0.06] border border-emerald-800/15"
                      : "text-slate-600 bg-slate-100 border border-slate-200/70"
                }`}
              >
                {card.badge}
              </span>
            </div>

            {/* Right Side: Visual Asset Container */}
            {card.imageSrc && (
              <div
                className={`shrink-0 select-none pointer-events-none mb-1 rounded-xl p-1.5 ${
                  card.featured ? "bg-emerald-900/60" : "bg-emerald-950/[0.04]"
                }`}
              >
                <Image
                  src={card.imageSrc}
                  alt={`${card.title} Indicator`}
                  width={48}
                  height={48}
                  className="object-contain"
                />
              </div>
            )}
          </div>
        ))}
      </div>

      <StockGraph />
    </div>
  );
};

export default Overview;
