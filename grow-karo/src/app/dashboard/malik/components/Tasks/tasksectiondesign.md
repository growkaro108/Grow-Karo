Feature Request: Role-Based Task Management, Verification & Escalation System

Build a Tasks tab in the Admin Dashboard with strict role-based access control (RBAC) between Super Admin and Admin (Employee) roles, including a structured discrepancy flagging and escalation loop.

1. Super Admin Capabilities (Task Creation, Tracking & Resolution):

Provide a "Create Task" form where the Super Admin can:

Select a Task Category from a dropdown:

User Scheme Enrollment Check

Daily Deposit Payment Entry Check

Select a specific Scheme Category or Scheme Name to scope the task.

Assign the task to a specific Admin / Employee.

Set a due date, priority level (Low, Medium, High), and task instructions.

Display a master Task Overview Table with status filters (Pending, In Progress, Escalated / Flagged, Completed), completion counters (e.g., 42 Verified / 3 Flagged / 50 Total), assignee details, and assigned scheme.

Escalation & Resolution Queue: Provide a dedicated "Flagged / Escalated Items" view where the Super Admin can review records flagged by Admins, inspect the mismatch details, apply corrections (e.g., remap the user's scheme or adjust/reject the deposit entry), and either Resolve & Close or Send Back for Re-verification.

2. Admin / Employee Capabilities (Scoped Verification & Flagging):

When an Admin opens the Tasks tab, they must only see tasks assigned to them.

Data Isolation Rule: Inside an assigned task, restrict data visibility strictly to the Scheme Category or Scheme Name linked to that task. The Admin must never be able to view, query, or access users or payment records from unassigned schemes.

Verification & Flagging Actions by Category:

For User Scheme Enrollment Check: Display users enrolled under the assigned scheme with user ID, name, contact details, enrollment date, and mapped scheme.

Verify: If the scheme is mapped to the right user account, click "Mark as Verified".

Flag Discrepancy: If the scheme is mapped to the wrong user, duplicate account, or incorrect tier, click "Flag Mismatch", select a reason (Wrong User Account, Duplicate Enrollment, Incorrect Scheme Tier, Other), and enter mandatory remarks.

For Daily Deposit Payment Entry Check: Display daily deposit payment entries filtered by the assigned scheme with user details, deposit amount, payment mode, transaction/UTR reference, and timestamp.

Verify: If the payment entry matches bank/remitter records, click "Mark as Verified".

Flag Discrepancy: If there is an amount mismatch, invalid/duplicate transaction ID, or wrong user credit, click "Flag Mismatch", select a reason (Amount Mismatch, Invalid / Duplicate UTR, Wrong User Credit, Missing Payment Proof, Other), enter mandatory remarks, and optionally attach a screenshot/proof.

3. Status Lifecycle & Escalation Rules:

Record-Level States: Unverified → Verified OR Flagged (Escalated) → Resolved by Super Admin → Re-verified.

Task-Level Rollup: A task cannot be marked Completed while any record inside it remains in Flagged (Escalated) status; the parent task automatically reflects Action Required / Escalated until the Super Admin resolves the flagged items.

Notifications: Trigger an in-app alert to the Super Admin immediately when an Admin flags a discrepancy, and notify the Admin once the Super Admin resolves it.

4. Technical & Security Expectations:

Enforce scheme-level filtering and role checks on all backend API endpoints so an Admin cannot bypass UI filters to read or mutate records outside their assigned task's scheme.

Maintain an immutable audit log (action_type, performed_by, role, timestamp, reason_code, remarks, and previous_value vs. updated_value) for every verification, flag, and Super Admin resolution.

Implementation and rollout:

- The Tasks dashboard is backed by `/api/admin/tasks`; employee reads and actions are authorized against the authenticated employee and the assigned task on the server.
- Apply `backend/database/migrations/20261208_create_verification_tasks.sql`, `backend/database/migrations/20261208_extend_daily_deposits_for_verification.sql`, and `backend/database/migrations/20261208_add_verification_task_date_range.sql` before deploying the backend. Hibernate schema validation is enabled, so the API will not start against a database missing these tables/columns.
- Deposit checks use the scheme's individual daily-deposit ledger rows, not unrelated account transactions. Each row has a stable ID and can retain payment mode, UTR/reference, and proof URL. Amount corrections recalculate the scheme's accepted deposit total; rejecting a row excludes it from that total; returning an item changes it to `REVERIFY`.
- Daily-deposit tasks require an inclusive payment date range and snapshot only accepted ledger rows in that range. Task record reads are searchable and paginated (50 by default, up to 100 per request); the date range is retained on the task for employee context.
- Task summaries are cached briefly per authenticated actor and invalidated by task changes; assignment options use a two-minute cache invalidated when employee permissions or schemes change. Paginated record details remain uncached and refresh on manual reload, task notifications, and the 30-second background refresh.