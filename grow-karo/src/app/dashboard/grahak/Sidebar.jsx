"use client";

import { ArrowLeft, LayoutDashboardIcon, Menu } from "lucide-react";
import { useState } from "react";

export default function Sidebar({ activeTab, setActiveTab, userEmail, name }) {
  const [isOpen, setIsOpen] = useState(false);

  const menuItems = [
    { id: "overview", label: "Overview", icon: "📊" },
    { id: "portfolio", label: "Portfolio", icon: "💼" },
    { id: "transactions", label: "Transactions", icon: "💳" },
    { id: "issue", label: "My Issues", icon: "💬" },
    // { id: "history", label: "History", icon: "⏱️" },
    { id: "settings", label: "Settings", icon: "⚙️" },
  ];

  const initials = name?.trim()?.slice(0, 2).toUpperCase() || "IN";
  const displayEmail = userEmail ?? "investor@growkaro.com";

  return (
    <>
      {/* Mobile Floating Toggle Button */}
      <button
        type="button"
        onClick={() => setIsOpen(!isOpen)}
        aria-expanded={isOpen}
        aria-controls="sidebar-navigation"
        aria-label={isOpen ? "Close menu" : "Open menu"}
        className="lg:hidden fixed top-4 left-4 z-50 flex items-center justify-center bg-linear-to-b from-emerald-800 to-emerald-950 text-emerald-50 border border-emerald-700/60 p-3 rounded-xl shadow-xl shadow-emerald-950/30 transition-all duration-300 active:scale-95 hover:from-emerald-700 hover:to-emerald-900"
      >
        {isOpen ? (
          <ArrowLeft className="w-5 h-5" strokeWidth={2.5} />
        ) : (
          <Menu className="w-5 h-5" strokeWidth={2.5} />
        )}
      </button>

      {/* Backdrop for mobile */}
      {isOpen && (
        <div
          onClick={() => setIsOpen(false)}
          className="fixed inset-0 bg-emerald-950/45 backdrop-blur-md z-40 lg:hidden transition-opacity duration-300"
        />
      )}

      {/* Sidebar Container */}
      <aside
        id="sidebar-navigation"
        className={`
          fixed top-0 bottom-0 left-0 z-40 w-64 bg-slate-50 border-r border-emerald-900/10 p-6 flex flex-col justify-between transition-transform duration-300 ease-in-out lg:translate-x-0 lg:max-h-screen
          ${isOpen ? "translate-x-0 shadow-2xl" : "-translate-x-full"}
        `}
      >
        {/* Top Branding & Nav Link area */}
        <div className="flex flex-col gap-8">
          {/* Logo Brand */}
          <div className="flex items-center gap-3 px-2 py-1">
            <div className="w-9 h-9 rounded-xl bg-linear-to-b from-emerald-800 to-emerald-950 flex items-center justify-center text-emerald-50 border border-emerald-700/60 shadow-md shadow-emerald-950/25">
              <LayoutDashboardIcon className="w-4 h-4" />
            </div>
            <div className="flex flex-col">
              <span className="font-bold tracking-tight text-slate-800 leading-none text-base">
                Dashboard
              </span>
              <span className="text-[10px] text-emerald-700 font-semibold tracking-wide mt-1">
                Premium Investor
              </span>
            </div>
          </div>

          {/* Navigation Links */}
          <nav className="flex flex-col gap-1.5" role="tablist">
            {menuItems.map((item) => {
              const isActive = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  role="tab"
                  aria-selected={isActive}
                  onClick={() => {
                    setActiveTab(item.id);
                    setIsOpen(false);
                  }}
                  className={`
                    group w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-semibold transition-all duration-200 relative
                    active:scale-[0.98] focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-600/40 cursor-pointer
                    ${
                      isActive
                        ? "bg-linear-to-b from-emerald-800 to-emerald-950 text-emerald-50 border border-emerald-700/60 shadow-md shadow-emerald-950/20 scale-105"
                        : "text-slate-600 hover:bg-emerald-950/6 hover:text-emerald-950 hover:scale-105"
                    }
                  `}
                >
                  <span
                    className={`text-base transition-transform group-hover:scale-110 ${
                      isActive
                        ? "opacity-100"
                        : "opacity-75 group-hover:opacity-100"
                    }`}
                  >
                    {item.icon}
                  </span>
                  <span>{item.label}</span>

                  {/* Persistent anchor indicator */}
                  {isActive && (
                    <span className="absolute right-3 w-1.5 h-1.5 rounded-full bg-emerald-300 animate-pulse" />
                  )}
                </button>
              );
            })}
          </nav>
        </div>

        {/* User Account Section Footer */}
        <div className="border-t border-emerald-900/10 pt-4 px-2 flex items-center gap-3">
          <div className="w-9 h-9 shrink-0 rounded-full bg-emerald-900/10 text-emerald-900 flex items-center justify-center font-bold text-xs select-none border border-emerald-800/20 animate-bounce">
            {initials}
          </div>
          <div className="flex flex-col min-w-0">
            <p className="text-[10px] font-bold text-emerald-800/70 uppercase tracking-wider leading-none">
              Investor Account
            </p>
            <p
              className="text-sm font-semibold text-slate-700 mt-1 truncate max-w-38.75"
              title={displayEmail}
            >
              {displayEmail}
            </p>
          </div>
        </div>
      </aside>
    </>
  );
}
