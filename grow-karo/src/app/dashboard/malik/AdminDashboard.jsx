"use client";

import React, { useState, useEffect, useMemo, use } from "react";
import {
  LayoutDashboard,
  Activity,
  Wallet,
  Ticket,
  Settings2,
  ScrollText,
  ClipboardCheck,
  MessageCircleQuestionMark,
  ShieldQuestionMark,
  BarChart3,
  Timer,
  UserGroup,
  Users,
  ClipboardList,
} from "lucide-react";
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Filler,
  Tooltip as ChartJSTooltip,
  ArcElement,
  BarElement,
  Legend,
} from "chart.js";
import Sidebar from "./components/Sidebar";
import Topbar from "./components/Topbar";
import OverviewTab from "./components/OverviewTab";
import TabLoader from "../../../loader/TabLoader";
import dynamic from "next/dynamic";
import { adminContext } from "@/context/AdminContext";
import { userContext } from "@/context/UserContext";
const MaturingSchemesPanel = dynamic(
  () => import("./components/MaturingSchemesPanel"),
  {
    loading: () => <TabLoader message={"Loading Maturing Schemes..."} />,
    ssr: false,
  },
);
const Reports = dynamic(
  () => import("./components/Report/Report"),
  {
    loading: () => <TabLoader message={"Loading Reports..."} />,
    ssr: false,
  },
);
const UserManagement = dynamic(
  () => import("./components/user-management/UserManagement"),
  {
    loading: () => <TabLoader message={"Loading users..."} />,
    ssr: false,
  },
);
const WithdrawalsTab = dynamic(
  () => import("./components/Withdrawals/WithdrawalsTab"),
  {
    loading: () => <TabLoader message={"Loading withdrawals..."} />,
    ssr: false,
  },
);
const PlanTab = dynamic(() => import("./components/Scheme/PlanTab"), {
  loading: () => <TabLoader message={"Loading plans..."} />,
  ssr: false,
});
const SchemeUpdateHistory = dynamic(() => import("./components/SchemeAuditHistory"), {
  loading: () => <TabLoader message={"Loading scheme Update History..."} />,
  ssr: false,
});
const SchemeApproval = dynamic(
  () => import("./components/SchemeAproval/SchemeApprovals"),
  {
    loading: () => <TabLoader message={"Loading enrollment approvals..."} />,
    ssr: false,
  },
);
const IssuesTab = dynamic(() => import("./components/IssuesTab"), {
  loading: () => <TabLoader message={"Loading issues..."} />,
  ssr: false,
});
const Toast = dynamic(() => import("./components/Toast"), {
  loading: () => <TabLoader />,
  ssr: false,
});
const ActivityTab = dynamic(() => import("./components/Activity/main"), {
  loading: () => <TabLoader message={"Loading activity..."} />,
  ssr: false,
});
const AdminRemitterTrackersTab = dynamic(
  () => import("./components/Remitter/AdminRemitterTrackersTab"),
  {
    loading: () => <TabLoader message={"Loading remitters..."} />,
    ssr: false,
  },
);
const ContactsComponent = dynamic(() => import("./components/Contact"), {
  loading: () => <TabLoader message={"Loading contacts..."} />,
  ssr: false,
});
const EmployeeManagement = dynamic(() => import("./components/Employee/Index"), {
  loading: () => <TabLoader message={"Loading employees..."} />,
  ssr: false,
});
const TasksTab = dynamic(() => import("./components/Tasks"), {
  loading: () => <TabLoader message={"Loading tasks..."} />,
  ssr: false,
});
const Settings = dynamic(() => import("./components/Settings"), {
  loading: () => <TabLoader message={"Loading settings..."} />,
  ssr: false,
});
ChartJS.register(
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Filler,
  ChartJSTooltip,
  ArcElement,
  BarElement,
  Legend,
);

const NAV_ITEMS = [
  { id: "overview", label: "Overview", icon: LayoutDashboard },
  { id: "activity", label: "Activity Log", icon: Activity },
  { id: "maturity", label: "Near Maturity", icon: Timer },
  { id: "tasks", label: "Tasks", icon: ClipboardList },
  { id: "employee", label: "Employee", icon: Users },
  { id: "withdrawals", label: "Withdrawals", icon: Wallet },
  { id: "plans", label: "Schemes", icon: ScrollText },
  { id: "SchemeAuditHistory", label: "Scheme Audit History", icon: ShieldQuestionMark },
  { id: "approvals", label: "Enrollment Approvals", icon: ClipboardCheck },
  { id: "remitter", label: "Remitters", icon: Ticket },
  { id: "user", label: "User Management", icon: UserGroup },
  { id: "issues", label: "User Issues", icon: MessageCircleQuestionMark },
  { id: "reports", label: "Reports", icon: BarChart3 },
  // { id: "contacts", label: "Contacts⏱️", icon: Contact },
  { id: "settings", label: "Settings", icon: Settings2 },
];

export default function AdminPanel() {
  const { authUser } = use(userContext);
  const isEmployee = authUser?.role === "EMPLOYEE";
  const allowedTabs = useMemo(() => authUser?.allowedTabs ?? [], [authUser?.allowedTabs]);
  const navItems = useMemo(
    () => NAV_ITEMS.filter((item) =>
      isEmployee ? item.id !== "employee" && allowedTabs.includes(item.id) : true,
    ),
    [allowedTabs, isEmployee],
  );
  const initialTab = navItems[0]?.id ?? "overview";
  const [requestedTab, setRequestedTab] = useState(() => isEmployee ? initialTab : "withdrawals");
  const activeTab = isEmployee && !navItems.some((item) => item.id === requestedTab)
    ? initialTab
    : requestedTab;
  const [loading, setLoading] = useState(false);
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const { LoadCodes, toast, showToast } = use(adminContext);
  const shouldLoadCodes = !isEmployee || allowedTabs.includes("remitter");

  const [withdrawals, setWithdrawals] = useState([]);
  const [issues, setIssues] = useState([]);

  // const showToast = (message, type = "success") => {
  //   setToast({ message, type });
  //   setTimeout(() => setToast(null), 2600);
  // };

  const handleNavigate = (id) => {
    if (id === activeTab || !navItems.some((item) => item.id === id)) return;
    setLoading(true);
    setTimeout(() => {
      setRequestedTab(id);
      setLoading(false);
    }, 350);
  };

  //load esentaial data for each tab
  useEffect(() => {
    if (shouldLoadCodes) LoadCodes();
  }, [LoadCodes, shouldLoadCodes]);

  const handleWithdrawalDecision = (id, action) => {
    setWithdrawals((prev) =>
      prev.map((w) => (w.id === id ? { ...w, status: action } : w)),
    );
    showToast(
      `Withdrawal ${id} moved to ${action === "processed" ? "in progress" : "rejected"}.`,
      "success",
    );
  };

  const handleResolveIssue = (id) => {
    setIssues((prev) =>
      prev.map((i) => (i.id === id ? { ...i, status: "resolved" } : i)),
    );
    showToast(`Issue ${id} marked as resolved.`);
  };



  const counts = useMemo(
    () => ({
      withdrawals: withdrawals.filter((w) => w.status === "pending").length,
      issues: issues.filter((i) => i.status !== "resolved").length,
    }),
    [withdrawals, issues],
  );

  const titles = {
    overview: "Overview",
    activity: "Activity Log",
    plans: "Schemes Management",
    withdrawals: "Withdrawal Requests",
    issues: "User Issues",
    codes: "Remitters",
    reports: "Reports",
    maturity: "Maturing Schemes",
    settings: "Admin Settings",
    employee: "Employee Management",
    tasks: "Task Management",
    SchemeAuditHistory: "Scheme Audit History",
  };

  return (
    <div className="flex h-[87vh] w-full overflow-hidden bg-slate-950 font-body">
      <Sidebar
        active={activeTab}
        onNavigate={handleNavigate}
        counts={counts}
        mobileOpen={mobileNavOpen}
        onCloseMobile={() => setMobileNavOpen(false)}
        navItems={navItems}
      />

      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar
          title={titles[activeTab]}
          activeTab={activeTab}
          setActiveTab={setRequestedTab}
          onMenuClick={() => setMobileNavOpen(true)}
          // canShowNotifications={!isEmployee || allowedTabs.includes("overview")}
          canShowNotifications={true}
        />

        <main className="scrollbar-thin flex-1 overflow-y-auto px-4 py-6 sm:px-6">
          {loading ? (
            <TabLoader message="Fetching details..." />
          ) : (
            <div className="animate-fade-slide-in">
              {activeTab === "overview" && <OverviewTab />}
              {activeTab === "activity" && <ActivityTab />}
              {activeTab === "maturity" && <MaturingSchemesPanel />}
              {activeTab === "employee" && !isEmployee && <EmployeeManagement />}
              {activeTab === "tasks" && <TasksTab isEmployee={isEmployee} />}

              {activeTab === "withdrawals" && (
                <WithdrawalsTab
                  withdrawals={withdrawals}
                  onDecision={handleWithdrawalDecision}
                />
              )}
              {activeTab === "plans" && <PlanTab />}
              {activeTab === "SchemeAuditHistory" && <SchemeUpdateHistory />}

              {activeTab === "approvals" && <SchemeApproval />}
              {activeTab === "issues" && (
                <IssuesTab Admin={true} onResolve={handleResolveIssue} />
              )}
              {activeTab === "remitter" && <AdminRemitterTrackersTab />}
              {activeTab === "user" && <UserManagement />}
              {activeTab === "contacts" && <ContactsComponent />}
              {activeTab === "reports" && <Reports />}
              {activeTab === "settings" && <Settings />}
            </div>
          )}
        </main>
      </div>

      <Toast toast={toast} />
    </div>
  );
}
