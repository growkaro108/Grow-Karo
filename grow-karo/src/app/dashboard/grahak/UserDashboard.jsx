"use client";

import { useState, useEffect, use } from "react";
import Sidebar from "./Sidebar";
import dynamic from "next/dynamic";
import { fetchGrahakDashboardData } from "../../../../services/grahakService";
import { userContext } from "@/context/UserContext";
import TabLoader from "../../../loader/TabLoader";
import { useRouter } from "next/navigation";
import { Layers, RefreshCcw } from "lucide-react";
import NotificationPanel from "./Notification/NotificationPanel";

const Overview = dynamic(() => import("./Overview"), {
  loading: () => <TabLoader message={"Loading overview..."} />,
  ssr: false,
});
const WithDrawFormComponent = dynamic(() => import("./WithDrawFormComponent"), {
  loading: () => <TabLoader message={"Loading withdrawal form..."} />,
  ssr: false,
});
const Portfolio = dynamic(() => import("./Portfolio/index"), {
  loading: () => <TabLoader message={"Loading portfolio..."} />,
  ssr: false,
});
const Transactions = dynamic(() => import("./Transaction"), {
  loading: () => <TabLoader message={"Loading transactions..."} />,
  ssr: false,
});
const MyIssuesTab = dynamic(() => import("../malik/components/IssuesTab"), {
  loading: () => <TabLoader message={"Loading issues..."} />,
  ssr: false,
});
const Settings = dynamic(() => import("./Settings"), {
  loading: () => <TabLoader message={"Loading settings..."} />,
  ssr: false,
});

export default function DashboardPage() {
  const [activeTab, setActiveTab] = useState("overview");

  const [withdrawType, setWithdrawType] = useState("general");
  const {
    authUser,
    fetchPortfolio,
    isLoading,
    portfolio,
    hasPendingWithdrawal,
  } = use(userContext);
  const router = useRouter();

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  function openGeneralWithdrawModal() {
    // setWithdrawData(authUser);
    setWithdrawType("general");
    setActiveTab("withdraw");
  }

  useEffect(() => {
    try {
      if (!authUser) {
        router.replace("/auth");
        return;
      }
      fetchPortfolio();
    } catch (error) {
      console.error(error);
      // eslint-disable-next-line react-hooks/set-state-in-effect
      setError(error?.message ?? "Unable to load User data.");
    }
  }, [authUser, fetchPortfolio, router]);

  const handleRefresh = () => {
    setLoading(true);
    fetchPortfolio();
    setTimeout(() => {
      setLoading(false);
    }, 2000);
  };
  return (
    <div className="min-h-screen bg-slate-50 text-slate-950 flex flex-col lg:flex-row">
      <Sidebar
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        userEmail={authUser?.email}
        name={authUser?.name}
      />
      <div className="lg:ml-64 max-w-7xl w-full px-4 sm:px-6 lg:px-8 py-6 sm:pt-8 flex flex-col gap-5 grow">
        {(activeTab === "overview" || activeTab === "portfolio") && (
          <header className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 pb-2 border-b border-slate-200 ">
            <div className="flex flex-col gap-1">
              <span className="inline-flex w-fit items-center gap-1.5 rounded-full bg-emerald-950/6 px-2.5 py-0.5 text-[11px] font-semibold uppercase tracking-wider text-emerald-800 border border-emerald-800/15">
                <span className="h-1.5 w-1.5 rounded-full bg-emerald-600 animate-bounce" />
                Portfolio Overview
              </span>

              <h1 className="text-2xl sm:text-[29px] font-bold tracking-tight text-slate-900 mt-1">
                Welcome Back,{" "}
                <span className="bg-linear-to-r from-emerald-800 to-emerald-600 bg-clip-text text-transparent">
                  Investor
                </span>
              </h1>

              <p className="text-xs text-slate-500">
                Here is a summary of your financial portfolio.
              </p>
            </div>

            <div className="flex gap-3 w-full sm:w-auto">
              {/* <button
                onClick={() => openAggressiveWithdrawal()}
                className="flex-1 sm:flex-none text-center bg-red-600 text-white hover:bg-red-700 px-4 py-2.5 rounded-lg font-medium text-sm transition-colors shadow-sm cursor-pointer"
              >
                Agresive Withdraw
              </button> 
              {!hasPendingWithdrawal && (
                <button
                  type="button"
                  onClick={() => openGeneralWithdrawModal()}
                  className="flex-1 sm:flex-none text-center bg-green-500 text-white hover:bg-green-600 px-4 py-2.5 rounded-lg font-medium text-sm transition-colors shadow-sm cursor-pointer focus:cursor-wait"
                >
                  Withdraw
                </button>
              )}*/}
              {/* button for see enrolled scheme */}
              <button
                type="button"
                onClick={() => setActiveTab("portfolio")}
                disabled={loading}
                className="flex-1 sm:flex-none justify-center text-center bg-linear-to-b from-emerald-800 to-emerald-950 text-emerald-50 hover:from-emerald-700 hover:to-emerald-900 active:scale-[0.98] border border-emerald-700/60 px-5 py-2.5 rounded-lg font-medium text-sm tracking-wide transition-all duration-200 shadow-md shadow-emerald-950/30 hover:shadow-lg hover:shadow-emerald-950/40 cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed disabled:hover:from-emerald-800 disabled:hover:to-emerald-950 focus:outline-none focus:ring-2 focus:ring-emerald-500/50 focus:ring-offset-2 flex gap-2 items-center"
              >
                <Layers
                  size={15}
                  color="white"
                  className={loading ? "animate-spin" : "backdrop-opacity-80"}
                />
                My Schemes
              </button>

              {/* refresh dashboard button */}
              <button
                type="button"
                onClick={handleRefresh}
                disabled={loading}
                className="flex-1 sm:flex-none justify-center text-center bg-linear-to-b from-slate-700 to-slate-900 text-slate-50 hover:from-slate-600 hover:to-slate-800 active:scale-[0.98] border border-slate-600/60 px-5 py-2.5 rounded-lg font-medium text-sm tracking-wide transition-all duration-200 shadow-md shadow-slate-950/25 hover:shadow-lg hover:shadow-slate-950/35 cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed focus:outline-none focus:ring-2 focus:ring-slate-400/50 focus:ring-offset-2 flex gap-2 items-center"
              >
                <RefreshCcw
                  size={15}
                  className={
                    loading ? "animate-spin text-slate-200" : "text-slate-100"
                  }
                />
                {loading ? "Refreshing..." : "Refresh"}
              </button>

              <NotificationPanel />
            </div>
          </header>
        )}

        {isLoading ? (
          <div className="rounded-2xl border border-gray-200 bg-white shadow-sm p-8 flex items-center justify-center min-h-[60vh]">
            <TabLoader message="Fetching details..." />
          </div>
        ) : error ? (
          <div className="rounded-2xl border border-rose-200 bg-rose-50 text-rose-700 p-4 text-sm">
            {error}
          </div>
        ) : (
          <>
            {activeTab === "overview" && <Overview userData={authUser} />}
            {activeTab === "withdraw" && (
              <WithDrawFormComponent
                onCancel={() => setActiveTab("overview")}
                userData={authUser}
                withdrawType={withdrawType}
              />
            )}
            {activeTab === "portfolio" && (
              <Portfolio refresh={() => fetchPortfolio()} loading={loading} />
            )}
            {activeTab === "transactions" && <Transactions />}
            {activeTab === "issue" && (
              <MyIssuesTab darkMode={false} Admin={false} />
            )}
            {/* {activeTab === "notification" && <NotificationPanel />} */}
            {activeTab === "settings" && <Settings />}
          </>
        )}
      </div>
    </div>
  );
}
