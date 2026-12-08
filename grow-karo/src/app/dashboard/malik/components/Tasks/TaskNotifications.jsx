import { AlertTriangle } from "lucide-react";
import { formatDate } from "./taskConstants";

export default function TaskNotifications({ notifications, onMarkRead }) {
  const unreadNotifications = notifications
    .filter((notification) => !notification.read)
    .slice(0, 4);
  if (!unreadNotifications.length) return null;

  return (
    <div className="rounded-xl border border-amber-900/60 bg-amber-950/20 p-4">
      <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-amber-200">
        <AlertTriangle size={16} /> New task updates
      </div>
      <div className="space-y-2">
        {unreadNotifications.map((notification) => (
          <div
            key={notification.id}
            className="flex flex-wrap items-center justify-between gap-3 rounded-lg bg-slate-900/70 px-3 py-2.5"
          >
            <div>
              <p className="text-sm text-slate-100">{notification.title}</p>
              <p className="mt-1 text-xs text-slate-400">
                {notification.message} · {formatDate(notification.createdAt)}
              </p>
            </div>
            <button
              type="button"
              onClick={() => onMarkRead(notification)}
              className="text-xs text-amber-200 hover:underline"
            >
              Mark read
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}
