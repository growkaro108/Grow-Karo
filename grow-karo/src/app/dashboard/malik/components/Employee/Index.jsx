"use client";

import { useCallback, useEffect, useState } from "react";
import dynamic from "next/dynamic";
import { UserPlus, Pencil, RefreshCw } from "lucide-react";
import {
  createEmployeeApi,
  getEmployeeTabsApi,
  getEmployeesApi,
  updateEmployeeApi,
} from "@/api/adminApi";

function EmployeeFormSkeleton() {
  return (
    <div
      aria-label="Loading employee form"
      aria-busy="true"
      className="animate-pulse space-y-5 rounded-2xl border border-slate-800 bg-slate-900/60 p-5  perspective-distant md:zoom-[0.85]"
    >
      <div className="h-5 w-40 rounded bg-slate-800" />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {Array.from({ length: 6 }, (_, index) => (
          <div key={index} className="space-y-2">
            <div className="h-3 w-24 rounded bg-slate-800" />
            <div className="h-10 rounded-lg bg-slate-800" />
          </div>
        ))}
      </div>
      <div className="h-4 w-44 rounded bg-slate-800" />
      <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
        {Array.from({ length: 6 }, (_, index) => (
          <div key={index} className="h-9 rounded-lg bg-slate-800" />
        ))}
      </div>
      <div className="h-10 w-36 rounded-lg bg-slate-800" />
    </div>
  );
}

const EmployeeForm = dynamic(() => import("./EmployeeForm"), {
  loading: EmployeeFormSkeleton,
});

function localDateTimeValue(value) {
  const date = value ? new Date(value) : new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);
  const offset = date.getTimezoneOffset() * 60000;
  return new Date(date.getTime() - offset).toISOString().slice(0, 16);
}

function emptyForm() {
  return {
    name: "",
    email: "",
    password: "",
    phone: "",
    title: "",
    enabled: true,
    expiresAt: localDateTimeValue(),
    allowedTabs: [],
  };
}

export default function EmployeeManagement() {
  const [employees, setEmployees] = useState([]);
  const [tabs, setTabs] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [formOpen, setFormOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const fetchData = useCallback(
    () => Promise.all([getEmployeesApi(), getEmployeeTabsApi()]),
    [],
  );

  const loadData = useCallback(async () => {
    try {
      const [employeeData, tabData] = await fetchData();
      setEmployees(employeeData);
      setTabs(tabData);
    } catch (loadError) {
      setError(loadError.message || "Could not load employee information.");
    } finally {
      setLoading(false);
    }
  }, [fetchData]);

  useEffect(() => {
    let active = true;
    fetchData()
      .then(([employeeData, tabData]) => {
        if (active) {
          setEmployees(employeeData);
          setTabs(tabData);
        }
      })
      .catch((loadError) => {
        if (active) setError(loadError.message || "Could not load employee information.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [fetchData]);

  const resetForm = () => {
    setEditingId(null);
    setFormOpen(false);
    setForm(emptyForm());
    setError("");
    setSuccess("");
  };

  const editEmployee = (employee) => {
    setEditingId(employee.id);
    setFormOpen(true);
    setForm({
      name: employee.name ?? "",
      email: employee.email ?? "",
      password: "",
      phone: employee.phone ?? "",
      title: employee.title ?? "",
      enabled: employee.enabled,
      expiresAt: localDateTimeValue(employee.expiresAt),
      allowedTabs: employee.allowedTabs ?? [],
    });
    setError("");
    setSuccess("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const toggleTab = (tabId) => {
    setForm((current) => ({
      ...current,
      allowedTabs: current.allowedTabs.includes(tabId)
        ? current.allowedTabs.filter((id) => id !== tabId)
        : [...current.allowedTabs, tabId],
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");
    setSuccess("");
    if (!form.allowedTabs.length) {
      setError("Select at least one dashboard tab.");
      return;
    }
    if (!editingId && form.password.length < 8) {
      setError("Use a password with at least 8 characters.");
      return;
    }
    if (form.password && form.password.length < 8) {
      setError("Use a password with at least 8 characters.");
      return;
    }

    setSaving(true);
    try {
      const payload = {
        ...form,
        email: form.email.trim().toLowerCase(),
        expiresAt: new Date(form.expiresAt).toISOString(),
        password: form.password || null,
      };
      if (editingId) {
        await updateEmployeeApi(editingId, payload);
        setSuccess("Employee details and permissions updated.");
      } else {
        await createEmployeeApi(payload);
        setSuccess("Employee account created.");
      }
      setEditingId(null);
      setFormOpen(false);
      setForm(emptyForm());
      await loadData();
    } catch (saveError) {
      setError(saveError.message || "Could not save this employee.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <section className="space-y-6 text-slate-100 md:mx-9">
      <div>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-xl font-semibold">Employee accounts</h2>
            <p className="mt-1 text-sm text-slate-400">
              Create dashboard logins, limit access by tab, and set account expiry.
            </p>
          </div>
          {!formOpen && (
            <button
              type="button"
              onClick={() => {
                setEditingId(null);
                setForm(emptyForm());
                setError("");
                setSuccess("");
                setFormOpen(true);
              }}
              className="inline-flex items-center gap-2 rounded-lg bg-emerald-500 px-4 py-2 font-semibold text-slate-950"
            >
              <UserPlus size={16} /> Add employee
            </button>
          )}
        </div>
      </div>

      {formOpen && (
        <EmployeeForm
          form={form}
          setForm={setForm}
          tabs={tabs}
          editingId={editingId}
          saving={saving}
          error={error}
          onCancel={resetForm}
          onSubmit={handleSubmit}
          onToggleTab={toggleTab}
        />
      )}
        {success && <p role="status" className="text-sm text-emerald-400">{success}</p>}

      <div className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/60">
        <div className="flex items-center justify-between border-b border-slate-800 px-5 py-4">
          <h3 className="font-semibold">Employees ({employees.length})</h3>
          <button type="button" onClick={() => { setLoading(true); loadData(); }} disabled={loading} aria-label="Refresh employees" className="text-slate-400 hover:text-white disabled:opacity-50">
            <RefreshCw size={17} className={loading ? "animate-spin" : ""} />
          </button>
        </div>
        {loading ? (
          <p className="p-5 text-sm text-slate-400">Loading employees...</p>
        ) : employees.length === 0 ? (
          <p className="p-5 text-sm text-slate-400">No employee accounts yet.</p>
        ) : (
          <div className="divide-y divide-slate-800">
            {employees.map((employee) => (
              <div key={employee.id} className="flex flex-col gap-3 p-5 sm:flex-row sm:items-center sm:justify-between">
                <div className="min-w-0">
                  <p className="font-medium">{employee.name} <span className={`ml-2 text-xs ${employee.enabled ? "text-emerald-400" : "text-rose-400"}`}>{employee.enabled ? "Enabled" : "Disabled"}</span></p>
                  <p className="truncate text-sm text-slate-400">{employee.email}{employee.title ? ` · ${employee.title}` : ""}</p>
                  <p className="mt-1 text-xs text-slate-500">
                    Expires {new Date(employee.expiresAt).toLocaleString()} · {employee.allowedTabs.map((id) => tabs.find((tab) => tab.id === id)?.label ?? id).join(", ")}
                  </p>
                </div>
                <button type="button" onClick={() => editEmployee(employee)} className="inline-flex shrink-0 items-center gap-2 self-start rounded-lg border border-slate-700 px-3 py-2 text-sm hover:bg-slate-800 sm:self-center">
                  <Pencil size={14} /> Edit
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </section>
  );
}