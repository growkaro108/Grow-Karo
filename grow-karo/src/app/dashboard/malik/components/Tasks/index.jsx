"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  CheckCircle2,
  ClipboardCheck,
  Clock3,
  Flag,
} from "lucide-react";
import { buildSseUrl } from "@/api/apiClient";
import {
  createVerificationTask,
  fetchVerificationTaskNotifications,
  fetchVerificationTaskOptions,
  fetchVerificationTaskRecords,
  fetchVerificationTasks,
  flagVerificationTaskRecord,
  markVerificationTaskNotificationRead,
  resolveVerificationTaskRecord,
  verifyVerificationTaskRecord,
} from "@/api/adminApi";
import dynamic from "next/dynamic";
// import CreateTaskForm from "./CreateTaskForm";
//lazy load the createtaskFor with proper skeleton
const CreateTaskForm = dynamic(() => import("./CreateTaskForm"), {
  loading: () => (
    <div className="rounded-lg border border-slate-700/50 bg-slate-950/50 p-4 text-sm text-slate-400">
      <div className="h-4 w-full animate-pulse rounded bg-slate-800" />
      <div className="mt-2 h-4 w-3/4 animate-pulse rounded bg-slate-800" />
    </div>
  ),
});
// import SummaryCard from "./SummaryCard";
//lazy load the SummaryCard with proper skeleton
const SummaryCard = dynamic(() => import("./SummaryCard"), {
  loading: () => (
    <div className="rounded-lg border border-slate-700/50 bg-slate-950/50 p-4 text-sm text-slate-400">
      <div className="h-4 w-full animate-pulse rounded bg-slate-800" />
      <div className="mt-2 h-4 w-3/4 animate-pulse rounded bg-slate-800" />
    </div>
  ),
});

// import TaskActionDialog from "./TaskActionDialog";
const TaskActionDialog = dynamic(() => import("./TaskActionDialog"), {
  loading: () => (
    <div className="rounded-lg border border-slate-700/50 bg-slate-950/50 p-4 text-sm text-slate-400">
      <div className="h-4 w-full animate-pulse rounded bg-slate-800" />
      <div className="mt-2 h-4 w-3/4 animate-pulse rounded bg-slate-800" />
    </div>
  ),
});
// import TaskDetailHeader from "./TaskDetailHeader";
const TaskDetailHeader = dynamic(() => import("./TaskDetailHeader"), {
  loading: () => (
    <div className="rounded-lg border border-slate-700/50 bg-slate-950/50 p-4 text-sm text-slate-400">
        <div className="h-4 w-full animate-pulse rounded bg-slate-800" />
        <div className="mt-2 h-4 w-3/4 animate-pulse rounded bg-slate-800" />
    </div>
  ),
});
// import TaskNotifications from "./TaskNotifications";
const TaskNotifications = dynamic(() => import("./TaskNotifications"), {
  loading: () => (
    <div className="rounded-lg border border-slate-700/50 bg-slate-950/50 p-4 text-sm text-slate-400">
      <div className="h-4 w-full animate-pulse rounded bg-slate-800" />
      <div className="mt-2 h-4 w-3/4 animate-pulse rounded bg-slate-800" />
    </div>
  ),
});
// import TaskOverview from "./TaskOverview";
const TaskOverview = dynamic(() => import("./TaskOverview"), {
  loading: () => (
    <div className="rounded-lg border border-slate-700/50 bg-slate-950/50 p-4 text-sm text-slate-400">
      <div className="h-4 w-full animate-pulse rounded bg-slate-800" />
      <div className="mt-2 h-4 w-3/4 animate-pulse rounded bg-slate-800" />
    </div>
  ),
});
// import TaskPageHeader from "./TaskPageHeader";
const TaskPageHeader = dynamic(() => import("./TaskPageHeader"), {
  loading: () => (
    <div className="rounded-lg border border-slate-700/50 bg-slate-950/50 p-4 text-sm text-slate-400">
      <div className="h-4 w-full animate-pulse rounded bg-slate-800" />
      <div className="mt-2 h-4 w-3/4 animate-pulse rounded bg-slate-800" />
    </div>
  ),
});
// import TaskRecords from "./TaskRecords";
const TaskRecords = dynamic(() => import("./TaskRecords"), {
  loading: () => (
    <div className="rounded-lg border border-slate-700/50 bg-slate-950/50 p-4 text-sm text-slate-400">
      <div className="h-4 w-full animate-pulse rounded bg-slate-800" />
      <div className="mt-2 h-4 w-3/4 animate-pulse rounded bg-slate-800" />
    </div>
  ),
});

const EMPTY_RECORD_PAGE = {
  content: [],
  totalElements: 0,
  totalPages: 0,
  offset: 0,
  limit: 50,
  hasNext: false,
  hasPrevious: false,
};

export default function TasksTab({ isEmployee = false }) {
  const [tasks, setTasks] = useState([]);
  const [options, setOptions] = useState({
    employees: [],
    schemes: [],
    schemeCategories: [],
  });
  const [notifications, setNotifications] = useState([]);
  const [selectedTaskId, setSelectedTaskId] = useState("");
  const [records, setRecords] = useState(EMPTY_RECORD_PAGE);
  const [recordPage, setRecordPage] = useState(0);
  const [recordPageSize, setRecordPageSize] = useState(5);
  const [recordSearch, setRecordSearch] = useState("");
  const [recordFilter, setRecordFilter] = useState("ALL");
  const [recordRefresh, setRecordRefresh] = useState(0);
  const [taskSearch, setTaskSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [dialog, setDialog] = useState(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [recordsLoading, setRecordsLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [savingId, setSavingId] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const selectedTaskIdRef = useRef(selectedTaskId);

  useEffect(() => {
    selectedTaskIdRef.current = selectedTaskId;
  }, [selectedTaskId]);

  const loadData = useCallback(
    async (showSpinner = true) => {
      if (showSpinner) setLoading(true);
      setError("");
      try {
        const [taskData, notificationData, optionData] = await Promise.all([
          fetchVerificationTasks(),
          fetchVerificationTaskNotifications(),
          isEmployee ? Promise.resolve(null) : fetchVerificationTaskOptions(),
        ]);
        setTasks(taskData);
        setNotifications(notificationData);
        if (optionData) setOptions(optionData);
      } catch (loadError) {
        setError(loadError.message || "Could not load task information.");
      } finally {
        if (showSpinner) setLoading(false);
      }
    },
    [isEmployee],
  );

  useEffect(() => {
    let active = true;
    const source = new EventSource(
      buildSseUrl("admin/tasks/notifications/stream"),
      { withCredentials: true },
    );
    source.addEventListener("notification", () => {
      loadData(false);
      if (selectedTaskIdRef.current)
        setRecordRefresh((current) => current + 1);
    });
    Promise.all([
      fetchVerificationTasks(),
      fetchVerificationTaskNotifications(),
      isEmployee ? Promise.resolve(null) : fetchVerificationTaskOptions(),
    ])
      .then(([taskData, notificationData, optionData]) => {
        if (!active) return;
        setTasks(taskData);
        setNotifications(notificationData);
        if (optionData) setOptions(optionData);
      })
      .catch((loadError) => {
        if (active)
          setError(loadError.message || "Could not load task information.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    const timer = window.setInterval(() => {
      loadData(false);
      if (selectedTaskIdRef.current)
        setRecordRefresh((current) => current + 1);
    }, 30000);
    return () => {
      active = false;
      source.close();
      window.clearInterval(timer);
    };
  }, [isEmployee, loadData]);

  useEffect(() => {
    if (!selectedTaskId) return undefined;

    let active = true;
    const search = recordSearch.trim();
    const state = recordFilter === "FLAGGED" ? "FLAGGED" : "";
    const timer = window.setTimeout(
      async () => {
        setRecordsLoading(true);
        try {
          const result = await fetchVerificationTaskRecords(selectedTaskId, {
            page: recordPage,
            size: recordPageSize,
            search,
            state,
          });
          if (!active) return;
          const lastPage = Math.max(0, result.totalPages - 1);
          if (recordPage > lastPage) {
            setRecordPage(lastPage);
            return;
          }
          //check if result is different from current records, if yes then setRecords else do nothing
          if (JSON.stringify(result) !== JSON.stringify(records)) {
          //  console.log("Updating records state with new data.");
           setRecords(result);
          }
          
        } catch (loadError) {
          if (active)
            setError(loadError.message || "Could not load this task's records.");
        } finally {
          if (active) setRecordsLoading(false);
        }
      },
      search ? 300 : 0,
    );

    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [
    selectedTaskId,
    recordPage,
    recordPageSize,
    recordSearch,
    recordFilter,
    recordRefresh,
  ]);

  const selectedTask = useMemo(
    () => tasks.find((task) => task.id === selectedTaskId) ?? null,
    [tasks, selectedTaskId],
  );
  const counters = useMemo(
    () => ({
      total: tasks.reduce((sum, task) => sum + task.totalRecords, 0),
      verified: tasks.reduce((sum, task) => sum + task.verifiedCount, 0),
      flagged: tasks.reduce((sum, task) => sum + task.flaggedCount, 0),
      pending: tasks.reduce((sum, task) => sum + task.pendingCount, 0),
    }),
    [tasks],
  );

  const openTask = (task) => {
    setSelectedTaskId(task.id);
    setRecordFilter(
      task.status === "ESCALATED" && !isEmployee ? "FLAGGED" : "ALL",
    );
    setRecordSearch("");
    setRecordPage(0);
    setRecords(EMPTY_RECORD_PAGE);
    setError("");
  };

  const refreshSelected = async () => {
    await loadData(false);
    if (selectedTaskId) setRecordRefresh((current) => current + 1);
  };

  const refreshAll = () => {
    const pending = loadData();
    if (selectedTaskId) setRecordRefresh((current) => current + 1);
    return pending;
  };

  const submitCreate = async (payload) => {
    setSaving(true);
    setError("");
    setSuccess("");
    try {
      const task = await createVerificationTask(payload);
      setCreateOpen(false);
      setSuccess(
        `Task assigned to ${task.assigneeName}. ${task.totalRecords} records are ready for verification.`,
      );
      await loadData(false);
      setRecordFilter("ALL");
      setRecordSearch("");
      setRecordPage(0);
      setRecords(EMPTY_RECORD_PAGE);
      setSelectedTaskId(task.id);
    } catch (saveError) {
      setError(saveError.message || "Could not create the task.");
    } finally {
      setSaving(false);
    }
  };

  const submitAction = async (payload) => {
    if (!dialog || !selectedTask) return;
    setSavingId(dialog.record.id);
    setError("");
    setSuccess("");
    try {
      if (dialog.type === "FLAG") {
        await flagVerificationTaskRecord(
          selectedTask.id,
          dialog.record.id,
          { reasonCode: payload.reasonCode, remarks: payload.remarks },
          payload.proof,
        );
        setSuccess("Discrepancy flagged and sent to Super Admin.");
      } else {
        await resolveVerificationTaskRecord(
          selectedTask.id,
          dialog.record.id,
          payload,
        );
        setSuccess(
          payload.decision === "RETURN"
            ? "Record sent back for re-verification."
            : "Flagged record resolved.",
        );
      }
      setTimeout(() => setSuccess(""), 3000);
      setDialog(null);
      await refreshSelected();
    } catch (saveError) {
      setError(saveError.message || "Could not save this task action.");
    } finally {
      setSavingId("");
    }
  };

  const verifyRecord = async (record) => {
    if (!selectedTask) return;
    setSavingId(record.id);
    setError("");
    setSuccess("");
    try {
      await verifyVerificationTaskRecord(selectedTask.id, record.id);
      setSuccess("Record marked as verified.");
      await refreshSelected();
      setTimeout(() => setSuccess(""), 3000);
    } catch (saveError) {
      setError(saveError.message || "Could not verify this record.");
    } finally {
      setSavingId("");
    }
  };

  const markNotificationRead = async (notification) => {
    try {
      await markVerificationTaskNotificationRead(notification.id);
      setNotifications((current) =>
        current.map((item) =>
          item.id === notification.id ? { ...item, read: true } : item,
        ),
      );
    } catch (notificationError) {
      setError(
        notificationError.message || "Could not update notification status.",
      );
    }
  };

  return (
    <section className="mx-auto max-w-375 space-y-6 text-slate-100 perspective-distant md:zoom-[0.85]">
      <TaskPageHeader
        isEmployee={isEmployee}
        loading={loading}
        createOpen={createOpen}
        onRefresh={refreshAll}
        onCreate={() => setCreateOpen(true)}
      />

      {error && (
        <div
          role="alert"
          className="rounded-lg border border-rose-800 bg-rose-950/50 px-4 py-3 text-sm text-rose-200"
        >
          {error}
        </div>
      )}
      {success && (
        <div
          role="status"
          className="rounded-lg border border-emerald-800 bg-emerald-950/40 px-4 py-3 text-sm text-emerald-200"
        >
          {success}
        </div>
      )}

      <TaskNotifications
        notifications={notifications}
        onMarkRead={markNotificationRead}
      />

      {!isEmployee && createOpen && (
        <CreateTaskForm
          options={options}
          saving={saving}
          onCancel={() => setCreateOpen(false)}
          onSubmit={submitCreate}
        />
      )}

      {!selectedTask && (
        <>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
            <SummaryCard
              label="Total records"
              value={counters.total}
              icon={ClipboardCheck}
            />
            <SummaryCard
              label="Verified"
              value={counters.verified}
              icon={CheckCircle2}
              tone="emerald"
            />
            <SummaryCard
              label="Flagged / escalated"
              value={counters.flagged}
              icon={Flag}
              tone="rose"
            />
            <SummaryCard
              label="Awaiting review"
              value={counters.pending}
              icon={Clock3}
              tone="sky"
            />
          </div>
          <TaskOverview
            tasks={tasks}
            isEmployee={isEmployee}
            loading={loading}
            statusFilter={statusFilter}
            onStatusFilter={setStatusFilter}
            search={taskSearch}
            onSearch={setTaskSearch}
            onOpenTask={openTask}
          />
        </>
      )}

      {selectedTask && (
        <div className="space-y-4">
          <TaskDetailHeader
            task={selectedTask}
            isEmployee={isEmployee}
            onBack={() => {
              setSelectedTaskId("");
              setRecords(EMPTY_RECORD_PAGE);
              setRecordsLoading(false);
            }}
          />
          <TaskRecords
            task={selectedTask}
            result={records}
            isEmployee={isEmployee}
            loading={recordsLoading}
            recordFilter={recordFilter}
            onRecordFilter={(filter) => {
              setRecordFilter(filter);
              setRecordPage(0);
            }}
            search={recordSearch}
            onSearch={(search) => {
              setRecordSearch(search);
              setRecordPage(0);
            }}
            page={recordPage}
            pageSize={recordPageSize}
            onPageChange={setRecordPage}
            onPageSizeChange={(size) => {
              setRecordPageSize(size);
              setRecordPage(0);
            }}
            onVerify={verifyRecord}
            onFlag={(record) => setDialog({ type: "FLAG", record })}
            onResolve={(record) => setDialog({ type: "RESOLVE", record })}
            savingId={savingId}
          />
        </div>
      )}

      {dialog && selectedTask && (
        <TaskActionDialog
          action={dialog.type}
          record={dialog.record}
          options={options}
          saving={savingId === dialog.record.id}
          onClose={() => setDialog(null)}
          onSubmit={submitAction}
        />
      )}
      {!isEmployee && !tasks.length && !loading && (
        <p className="flex items-center gap-2 text-xs text-slate-600">
          <ClipboardCheck size={14} /> Enrollment and deposit corrections are
          Super Admin-only and captured in the task audit trail.
        </p>
      )}
    </section>
  );
}
