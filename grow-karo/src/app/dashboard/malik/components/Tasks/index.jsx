"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { CheckCircle2, ClipboardCheck, Clock3, Flag } from "lucide-react";
import { buildSseUrl } from "@/api/apiClient";
import {
  createVerificationTask,
  fetchVerificationTaskOptions,
  fetchVerificationTaskRecords,
  fetchVerificationTasks,
  flagVerificationTaskRecord,
  pauseVerificationTask,
  resolveVerificationTaskRecord,
  resumeVerificationTask,
  updateVerificationTask,
  verifyVerificationTaskRecord,
} from "@/api/adminApi";
import dynamic from "next/dynamic";
import { errorMessage, successMessage } from "@/components/Message";
import { settleMaturedScheme } from "../../../../../../services/malikService";
import { sanitizeQuery } from "../user-management/format";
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
const UpdateTaskForm = dynamic(() => import("./UpdateTaskForm"), {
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
  const [updateOpen, setUpdateOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [recordsLoading, setRecordsLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [savingId, setSavingId] = useState("");
  const [taskActionSaving, setTaskActionSaving] = useState(false);
  const [error, setError] = useState("");
  const selectedTaskIdRef = useRef(selectedTaskId);

  useEffect(() => {
    selectedTaskIdRef.current = selectedTaskId;
  }, [selectedTaskId]);

  const loadData = useCallback(
    async (showSpinner = true, refreshOptions = true) => {
      if (showSpinner) setLoading(true);
      setError("");
      try {
        const [taskData, optionData] = await Promise.all([
          fetchVerificationTasks(),
          !refreshOptions || isEmployee
            ? Promise.resolve(null)
            : fetchVerificationTaskOptions(),
        ]);
        setTasks(taskData);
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
      loadData(false, false);
      if (selectedTaskIdRef.current) setRecordRefresh((current) => current + 1);
    });
    Promise.all([
      fetchVerificationTasks(),
      isEmployee ? Promise.resolve(null) : fetchVerificationTaskOptions(),
    ])
      .then(([taskData, optionData]) => {
        if (!active) return;
        setTasks(taskData);
        if (optionData) setOptions(optionData);
      })
      .catch((loadError) => {
        if (active)
          setError(loadError.message || "Could not load task information.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
      source.close();
    };
  }, [isEmployee, loadData]);

  useEffect(() => {
    if (!selectedTaskId) return undefined;

    let active = true;
    const search = sanitizeQuery(recordSearch);
    const state = recordFilter === "ALL" ? "" : recordFilter;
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
            setError(
              loadError.message || "Could not load this task's records.",
            );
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
    try {
      const task = await createVerificationTask(payload);
      setCreateOpen(false);
      await loadData(false);
      setRecordFilter("ALL");
      setRecordSearch("");
      setRecordPage(0);
      setRecords(EMPTY_RECORD_PAGE);
      setSelectedTaskId(task.id);
      successMessage("Task created successfully.");
    } catch (saveError) {
      setError(saveError.message || "Could not create the task.");
      errorMessage(saveError.message || "Could not create the task.");
    } finally {
      setSaving(false);
    }
  };

  const submitUpdate = async (payload) => {
    if (!selectedTask) return;
    setTaskActionSaving(true);
    setError("");
    try {
      await updateVerificationTask(selectedTask.id, payload);
      setUpdateOpen(false);
      await loadData(false, false);
      successMessage("Task updated successfully.");
    } catch (saveError) {
      setError(saveError.message || "Could not update this task.");
      errorMessage(saveError.message || "Could not update this task.");
    } finally {
      setTaskActionSaving(false);
    }
  };

  const toggleTaskPause = async () => {
    if (!selectedTask) return;
    setTaskActionSaving(true);
    setError("");
    try {
      if (selectedTask.status === "PAUSED") {
        await resumeVerificationTask(selectedTask.id);
        successMessage("Task resumed.");
      } else {
        await pauseVerificationTask(selectedTask.id);
        successMessage("Task paused.");
      }
      await loadData(false, false);
    } catch (saveError) {
      setError(saveError.message || "Could not change this task's status.");
      errorMessage(saveError.message || "Could not change this task's status.");
    } finally {
      setTaskActionSaving(false);
    }
  };

  const submitAction = async (payload) => {
    if (!dialog || !selectedTask) return;
    setSavingId(dialog.record.id);
    setError("");
    try {
      if (dialog.type === "FLAG") {
        await flagVerificationTaskRecord(
          selectedTask.id,
          dialog.record.id,
          { reasonCode: payload.reasonCode, remarks: payload.remarks },
          payload.proof,
        );
      } else {
        await resolveVerificationTaskRecord(
          selectedTask.id,
          dialog.record.id,
          payload,
        );
      }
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
    try {
      await verifyVerificationTaskRecord(selectedTask.id, record.id);
      await refreshSelected();
    } catch (saveError) {
      setError(saveError.message || "Could not verify this record.");
    } finally {
      setSavingId("");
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
            onSearch={setTimeout(() => setTaskSearch(sanitizeQuery(taskSearch)), 500)}
            onOpenTask={openTask}
          />
        </>
      )}

      {selectedTask && (
        <div className="space-y-4">
          <TaskDetailHeader
            task={selectedTask}
            isEmployee={isEmployee}
            onEdit={() => setUpdateOpen(true)}
            onTogglePause={toggleTaskPause}
            taskActionSaving={taskActionSaving}
            onBack={() => {
              setSelectedTaskId("");
              setRecords(EMPTY_RECORD_PAGE);
              setRecordsLoading(false);
              setUpdateOpen(false);
            }}
          />
          {!isEmployee && updateOpen && (
            <UpdateTaskForm
              key={selectedTask.id}
              task={selectedTask}
              options={options}
              saving={taskActionSaving}
              onCancel={() => setUpdateOpen(false)}
              onSubmit={submitUpdate}
            />
          )}
          {dialog && (
            <TaskActionDialog
              action={dialog.type}
              record={dialog.record}
              options={options}
              saving={savingId === dialog.record.id}
              onClose={() => setDialog(null)}
              onSubmit={submitAction}
            />
          )}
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

      {!isEmployee && !tasks.length && !loading && (
        <p className="flex items-center gap-2 text-xs text-slate-600">
          <ClipboardCheck size={14} /> Enrollment and deposit corrections are
          Super Admin-only and captured in the task audit trail.
        </p>
      )}
    </section>
  );
}
