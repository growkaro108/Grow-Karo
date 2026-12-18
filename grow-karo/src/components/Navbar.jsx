"use client";

import { use, useContext, useEffect, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { usePathname } from "next/navigation";
import {
  MoveRight,
  UserRoundKey,
  Menu,
  X,
  Home,
  LayoutDashboardIcon,
  NotebookPen,
  Send,
  LogOut,
  ScrollText,
} from "lucide-react";
import { userContext } from "@/context/UserContext";
import { remitterContext } from "@/context/RemitterContext";
import { adminContext } from "@/context/AdminContext";

export default function Navbar() {
  const [isOpen, setIsOpen] = useState(false);
  const pathname = usePathname();
  const { authUser, logout, getUserDataFromContext } = useContext(userContext);
  const { authRemitter, logoutRemitter } = useContext(remitterContext);
  const { malik } = use(adminContext);

  const darkTheme = Boolean(malik);

  useEffect(() => {
    const getUser = async () => {
      if (!authUser) {
        await getUserDataFromContext();
      }
    };
    getUser();
  }, [authUser, getUserDataFromContext]);

  const navLinks = [
    { href: "/", label: "Home", icon: Home },
    {
      href: authUser || authRemitter ? "/dashboard" : "/about",
      label: authUser || authRemitter ? "Dashboard" : "About Us",
      icon: authUser || authRemitter ? LayoutDashboardIcon : NotebookPen,
    },
    { href: "/plan", label: "Scheme", icon: ScrollText },
    { href: "/solution", label: "Solutions", icon: Send },
  ];

  const userInitial =
    authRemitter?.organizationName?.charAt(0).toUpperCase() ||
    authUser?.name?.charAt(0).toUpperCase();

  const userLabel = authRemitter
    ? authRemitter?.organizationName
    : `Hi, ${authUser?.name?.split(" ")[0]}`;

    return (
      <header
        className={`sticky -top-1 z-50 border p-4 sm:p-5 backdrop-blur-md transition-colors duration-300 ${
          darkTheme
            ? "border-slate-800 bg-slate-950 shadow-[0_8px_30px_rgb(0,0,0,0.35)]"
            : "border-slate-100 bg-white/95 shadow-[0_8px_30px_rgb(0,0,0,0.02)]"
        }`}
      >
        <div className="flex items-center justify-between">
          {/* Logo */}
          <Link href="/" className="flex items-center gap-3 group">
            <div
              className={`flex h-10 w-10 items-center justify-center rounded-full overflow-hidden border shadow-sm transition group-hover:opacity-90 ${
                darkTheme
                  ? "bg-slate-100 border-slate-200"
                  : "bg-slate-100 border-slate-200/60"
              }`}
            >
              <Image
                src="https://lh3.googleusercontent.com/d/1eezaPOLSSuTVlPV6sKiCBxpnNXbRo-Ft"
                alt="LOGO"
                width={40}
                height={40}
                className="object-contain h-full w-full"
              />
            </div>
            <div>
              <p
                className={`text-sm font-semibold uppercase tracking-[0.25em] ${
                  darkTheme ? "text-slate-100" : "text-slate-700"
                }`}
              >
                Groww Karo
              </p>
              <p
                className={`text-xs ${
                  darkTheme ? "text-slate-400" : "text-slate-500"
                }`}
              >
                Premium investment platform
              </p>
            </div>
          </Link>

          {/* Desktop Navigation */}
          <nav className="hidden md:flex items-center gap-8 text-sm font-medium">
            {navLinks.map((link) => {
              const isActive = pathname === link.href;
              return (
                <a
                  key={link.href}
                  href={link.href}
                  className={`relative flex items-center gap-1 py-1 transition-colors ${
                    darkTheme
                      ? isActive
                        ? "text-blue-400 font-semibold"
                        : "text-slate-300 hover:text-blue-400"
                      : isActive
                        ? "text-blue-600 font-semibold"
                        : "text-slate-600 hover:text-blue-600"
                  }`}
                >
                  <span>
                    {link.icon && (
                      <link.icon className="h-5 w-5 lg:h-4 lg:w-4" />
                    )}
                  </span>{" "}
                  <span className="lg:block hidden">{link.label}</span>
                  {isActive && (
                    <span
                      className={`absolute bottom-0 left-0 h-0.5 w-full rounded-full transition-all ${
                        darkTheme ? "bg-blue-400" : "bg-blue-600"
                      }`}
                    />
                  )}
                </a>
              );
            })}
          </nav>

          {/* Desktop CTA */}
          {authUser || authRemitter ? (
            <div className="hidden md:flex items-center gap-3 text-sm">
              <div
                className={`flex items-center gap-2 border px-3 py-2 rounded-lg ${
                  darkTheme
                    ? "border-slate-700 bg-slate-900/60"
                    : "border-slate-200 bg-transparent"
                }`}
              >
                <div
                  className={`flex h-8 w-8 items-center justify-center rounded-full text-xs font-semibold ${
                    darkTheme
                      ? "bg-emerald-500/15 ring-1 ring-emerald-500/30 text-emerald-400"
                      : "bg-slate-950 text-white"
                  }`}
                >
                  {userInitial}
                </div>
                <span
                  className={`font-medium capitalize ${
                    darkTheme ? "text-slate-200" : "text-slate-700"
                  }`}
                >
                  {userLabel}
                </span>
              </div>

              <button
                onClick={authRemitter ? logoutRemitter : logout}
                className={`inline-flex h-11 items-center justify-center gap-2 rounded-full border px-5 font-semibold transition duration-300 ${
                  darkTheme
                    ? "border-slate-700 text-slate-300 hover:bg-rose-500/10 hover:text-rose-400 hover:border-rose-500/30"
                    : "border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-600 hover:border-rose-100"
                }`}
              >
                Logout <LogOut className="h-4 w-4" />
              </button>
            </div>
          ) : (
            <div className="hidden md:flex items-center gap-5 text-sm">
              <Link
                href="/auth"
                className={`flex font-medium transition align-middle border px-4 py-2 rounded-lg ${
                  darkTheme
                    ? "border-slate-700 text-slate-200 hover:text-white hover:bg-slate-900"
                    : "border-slate-200 text-slate-600 hover:text-slate-900 hover:bg-slate-50"
                }`}
              >
                Log In <UserRoundKey className="ml-2 h-5 w-5" />
              </Link>
              <Link
                href="/auth?mode=signup"
                className={`inline-flex h-11 items-center justify-center rounded-full px-6 font-semibold transition duration-300 hover:shadow-lg ${
                  darkTheme
                    ? "bg-emerald-500/15 ring-1 ring-emerald-500/30 text-emerald-400 hover:bg-blue-400 hover:shadow-blue-500/25"
                    : "bg-slate-950 text-white hover:bg-blue-600 hover:shadow-blue-500/20"
                }`}
              >
                Get Started <MoveRight className="ml-2 h-4 w-4" />
              </Link>
            </div>
          )}

          {/* Mobile Toggle Button */}
          <button
            onClick={() => setIsOpen(!isOpen)}
            className={`flex h-10 w-10 items-center justify-center rounded-xl border transition md:hidden ${
              darkTheme
                ? "border-slate-800 text-slate-300 hover:bg-slate-900"
                : "border-slate-100 text-slate-600 hover:bg-slate-50"
            }`}
            aria-label="Toggle navigation"
          >
            {isOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>

        {/* Mobile Menu Dropdown */}
        {isOpen && (
          <div
            className={`mt-4 border-t pt-4 flex flex-col gap-1 md:hidden ${
              darkTheme ? "border-slate-800" : "border-slate-50"
            }`}
          >
            {navLinks.map((link) => {
              const isActive = pathname === link.href;
              return (
                <a
                  key={link.href}
                  href={link.href}
                  onClick={() => setIsOpen(false)}
                  className={`flex items-center justify-between rounded-xl px-4 py-2.5 text-sm font-medium transition-all ${
                    darkTheme
                      ? isActive
                        ? "bg-emerald-500/15/15 text-blue-400 font-semibold"
                        : "text-slate-300 hover:bg-slate-900 hover:text-blue-400"
                      : isActive
                        ? "bg-blue-50/60 text-blue-600 font-semibold"
                        : "text-slate-600 hover:bg-slate-50 hover:text-blue-600"
                  }`}
                >
                  <span>{link.label}</span>
                  {isActive && (
                    <span
                      className={`h-1.5 w-1.5 rounded-full ${
                        darkTheme ? "bg-blue-400" : "bg-blue-600"
                      }`}
                    />
                  )}
                </a>
              );
            })}

            <hr
              className={`my-2 mx-2 ${
                darkTheme ? "border-slate-800" : "border-slate-100"
              }`}
            />

            {authUser || authRemitter ? (
              <div className="flex flex-col gap-2 px-2 pb-2">
                <div
                  className={`flex items-center gap-3 h-11 px-3 rounded-xl border ${
                    darkTheme
                      ? "border-slate-800 bg-slate-900/60"
                      : "border-slate-200"
                  }`}
                >
                  <div
                    className={`flex h-7 w-7 items-center justify-center rounded-full text-xs font-semibold ${
                      darkTheme
                        ? "bg-emerald-500/15 ring-1 ring-emerald-500/30 text-emerald-400"
                        : "bg-slate-950 text-white"
                    }`}
                  >
                    {userInitial}
                  </div>
                  <span
                    className={`text-sm font-medium capitalize ${
                      darkTheme ? "text-slate-200" : "text-slate-700"
                    }`}
                  >
                    {userLabel}
                  </span>
                </div>

                <button
                  onClick={() => {
                    setIsOpen(false);
                    authRemitter ? logoutRemitter() : logout();
                  }}
                  className={`flex h-11 items-center justify-center gap-2 rounded-xl border text-sm font-medium transition ${
                    darkTheme
                      ? "border-slate-800 text-slate-300 hover:bg-rose-500/10 hover:text-rose-400 hover:border-rose-500/30"
                      : "border-slate-200 text-slate-600 hover:bg-rose-50 hover:text-rose-600 hover:border-rose-100"
                  }`}
                >
                  Logout <LogOut className="h-4 w-4" />
                </button>
              </div>
            ) : (
              <div className="flex flex-col gap-2 px-2 pb-2">
                <Link
                  href="/auth"
                  onClick={() => setIsOpen(false)}
                  className={`flex h-11 items-center justify-center rounded-xl border text-sm font-medium transition ${
                    darkTheme
                      ? "border-slate-800 text-slate-200 hover:bg-slate-900"
                      : "border-slate-200 text-slate-700 hover:bg-slate-50"
                  }`}
                >
                  Log In
                </Link>
                <Link
                  href="/auth?mode=signup"
                  onClick={() => setIsOpen(false)}
                  className={`flex h-11 items-center justify-center rounded-xl text-sm font-semibold transition ${
                    darkTheme
                      ? "bg-emerald-500/15 ring-1 ring-emerald-500/30 text-emerald-400 hover:bg-blue-400"
                      : "bg-slate-950 text-white hover:bg-blue-600"
                  }`}
                >
                  Get Started
                </Link>
              </div>
            )}
          </div>
        )}
      </header>
    );
}
