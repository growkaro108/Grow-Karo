import { body } from "framer-motion/client";
import { apiRequest } from "./apiClient";

const END_POINT = "/admin/";

export async function fetchVerificationTasks() {
  return apiRequest(`${END_POINT}tasks`);
}

export async function fetchVerificationTaskOptions() {
  return apiRequest(`${END_POINT}tasks/options`);
}

export async function createVerificationTask(payload) {
  return apiRequest(`${END_POINT}tasks`, {
    method: "POST",
    body: payload,
  });
}

export async function updateVerificationTask(taskId, payload) {
  return apiRequest(`${END_POINT}tasks/${encodeURIComponent(taskId)}`, {
    method: "PUT",
    body: payload,
  });
}

export async function pauseVerificationTask(taskId) {
  return apiRequest(
    `${END_POINT}tasks/${encodeURIComponent(taskId)}/pause`,
    { method: "PATCH" },
  );
}

export async function resumeVerificationTask(taskId) {
  return apiRequest(
    `${END_POINT}tasks/${encodeURIComponent(taskId)}/resume`,
    { method: "PATCH" },
  );
}

export async function fetchVerificationTaskRecords(taskId, {
  page = 0,
  size = 50,
  search = "",
  state = "",
} = {}) {
  const query = new URLSearchParams({
    page: String(page),
    size: String(size),
    search,
  });
  if (state) query.set("state", state);
  return apiRequest(
    `${END_POINT}tasks/${encodeURIComponent(taskId)}/records?${query.toString()}`,
  );
}

export async function verifyVerificationTaskRecord(taskId, recordId) {
  return apiRequest(
    `${END_POINT}tasks/${encodeURIComponent(taskId)}/records/${encodeURIComponent(recordId)}/verify`,
    { method: "POST" },
  );
}

export async function flagVerificationTaskRecord(taskId, recordId, payload, proof) {
  const body = new FormData();
  body.append("payload", new Blob([JSON.stringify(payload)], { type: "application/json" }));
  if (proof) body.append("proof", proof);
  return apiRequest(
    `${END_POINT}tasks/${encodeURIComponent(taskId)}/records/${encodeURIComponent(recordId)}/flag`,
    { method: "POST", body },
  );
}

export async function resolveVerificationTaskRecord(taskId, recordId, payload) {
  return apiRequest(
    `${END_POINT}tasks/${encodeURIComponent(taskId)}/records/${encodeURIComponent(recordId)}/resolve`,
    { method: "POST", body: payload },
  );
}

export async function fetchVerificationTaskNotifications() {
  return apiRequest(`${END_POINT}tasks/notifications`);
}

export async function markVerificationTaskNotificationRead(notificationId) {
  return apiRequest(
    `${END_POINT}tasks/notifications/${encodeURIComponent(notificationId)}/read`,
    { method: "POST" },
  );
}

export async function getEmployeesApi() {
  return apiRequest(`${END_POINT}employees`);
}

export async function getEmployeeTabsApi() {
  return apiRequest(`${END_POINT}employees/tabs`);
}

export async function createEmployeeApi(payload) {
  return apiRequest(`${END_POINT}employees`, {
    method: "POST",
    body: payload,
  });
}

export async function updateEmployeeApi(id, payload) {
  return apiRequest(`${END_POINT}employees/${encodeURIComponent(id)}`, {
    method: "PUT",
    body: payload,
  });
}

export async function createScheme(payload) {
  return await apiRequest(`${END_POINT}scheme/create`, {
    method: "POST",
    body: payload,
  });
}
export async function updateScheme(payload) {
  // Appends ?id=YOUR_ID to the URL
  return await apiRequest(`${END_POINT}scheme/update`, {
    method: "PUT",
    body: payload,
  });
}
export async function deleteScheme(id) {
  return await apiRequest(`${END_POINT}scheme/delete/${id}`, {
    method: "DELETE",
  });
}
export async function activateScheme(payload) {
  return await apiRequest(`${END_POINT}scheme/activate`, {
    method: "PUT",
    body: payload,
  });
}
export async function deactivateScheme(payload) {
  return await apiRequest(`${END_POINT}scheme/deactivate`, {
    method: "PUT",
    body: payload,
  });
}

export async function getAllUsersRequests(params, signal) {
  return await apiRequest(`${END_POINT}user-scheme/all-users`, {
    method: "GET",
    params,
    signal,
  });
}

export async function approveUserSchemes(payload) {
  return await apiRequest(`${END_POINT}user-scheme/approve`, {
    method: "PUT",
    body: payload,
  });
}

export async function rejectUserSchemes(userSchemeId) {
  return await apiRequest(`${END_POINT}user-scheme/reject/${userSchemeId}`, {
    method: "PUT",
  });
}
export async function addManualUserScheme(payload) {
  return await apiRequest(`${END_POINT}user-scheme/add`, {
    method: "POST",
    body: payload,
  });
}
export async function updateUserSchemeDetails(userSchemeId, payload) {
  return await apiRequest(`${END_POINT}user-scheme/${userSchemeId}/details`, {
    method: "PUT",
    body: payload,
  });
}
export async function updateUserSchemeLedger(userSchemeId, payload) {
  return await apiRequest(`${END_POINT}user-scheme/${userSchemeId}/ledger`, {
    method: "PUT",
    body: payload,
  });
}
export async function getAdminUserNominees(userId) {
  return await apiRequest(`${END_POINT}user/${userId}/nominees`);
}
export async function addAdminUserNominee(userId, payload) {
  return await apiRequest(`${END_POINT}user/${userId}/nominees`, {
    method: "POST",
    body: payload,
  });
}
export async function updateAdminUserNomineeApi(userId, nomineeId, payload) {
  return await apiRequest(`${END_POINT}user/${userId}/nominees/${nomineeId}`, {
    method: "PUT",
    body: payload,
  });
}
export async function deleteAdminUserNomineeApi(userId, nomineeId) {
  return await apiRequest(`${END_POINT}user/${userId}/nominees/${nomineeId}`, {
    method: "DELETE",
  });
}
export async function addBonds(userId, userSchemeId, payload) {
  return await apiRequest(
    `${END_POINT}user_scheme/add-bond/${userId}/${userSchemeId}`,
    {
      method: "POST",
      body: payload, // payload is FormData — apiClient handles multipart automatically
    },
  );
}

export async function getAllActivityLogTypes() {
  return await apiRequest(`${END_POINT}activity-types`, {
    method: "GET",
  });
}

export async function getAllTransactions(params) {
  return await apiRequest(`${END_POINT}transactions?${params}`);
}

export async function approveUsersTransactions(txnId, remId) {
  return await apiRequest(
    `${END_POINT}transactions/${txnId}/approve/${remId}`,
    {
      method: "PATCH",
    },
  );
}

export async function rejectUsersTransactions(txnId, reason) {
  return await apiRequest(`${END_POINT}transactions/${txnId}/reject`, {
    method: "PATCH",
    body: reason,
  });
}

export async function searchUsers(query) {
  return await apiRequest(`${END_POINT}user/search/${query}`, {
    method: "GET",
  });
}

export async function createRemitterApi(remitterData) {
  return await apiRequest(`${END_POINT}remitter/add`, {
    method: "POST",
    body: remitterData,
  });
}

export async function getAllRemittersApi(page = 0, limit = 10) {
  return await apiRequest(`${END_POINT}remitters`, {
    method: "GET",
    params: { page, limit },
  });
}

export async function updateRemitterApi(id, data) {
  return await apiRequest(`${END_POINT}remitter/update/${id}`, {
    method: "PATCH",
    body: data,
  });
}

export async function removeRemitterApi(id) {
  return await apiRequest(`${END_POINT}remitter/delete/${id}`, {
    method: "DELETE",
  });
}

export async function sendCredentialsApi(payload) {
  return await apiRequest(`${END_POINT}remitter/send-crendentials`, {
    method: "POST",
    body: payload,
  });
}

export async function fetchAdminNotifications(page = 1, size = 20) {
  return await apiRequest(
    `${END_POINT}notifications?page=${page}&size=${size}`,
  );
}

export async function markAdminNotificationsAsRead(notificationIds = []) {
  return await apiRequest(`${END_POINT}notifications/read`, {
    method: "POST",
    body: notificationIds,
  });
}

export async function triggerEssentialNotification(payload) {
  return await apiRequest(`${END_POINT}notifications/send-essential`, {
    method: "POST",
    body: payload,
  });
}

export async function fetchAllUsersApi(
  query,
  page,
  size,
  schemeFilter = "all",
  newestFirst = true,
  type = "general",
  options = {},
) {
  return apiRequest(`${END_POINT}user/all`, {
    params: { page, size, query, schemeFilter, newestFirst, type },
    ...options,
  });
}

export async function getAllIssuesApi(status, page, size) {
  return await apiRequest(
    `${END_POINT}${status}/issues?page=${page}&limit=${size}`,
    {
      method: "GET",
    },
  );
}
export async function sendReplyApi(payload) {
  return await apiRequest(`${END_POINT}issues/send-reply`, {
    method: "PUT",
    body: payload,
  });
}
export async function markResolvedApi(id) {
  return await apiRequest(`${END_POINT}issues/${id}/mark-resolved`, {
    method: "PUT",
  });
}
export async function getAllSchemAuditHistoryApi() {
  return await apiRequest(`${END_POINT}schemes/history`);
}

export async function getSelectedHistoryApi(id) {
  return await apiRequest(`${END_POINT}schemes/history/${id}`);
}
export async function getAllMaturityUserSchemeApi(payload, options = {}) {
  return await apiRequest(`${END_POINT}maturity/user`, {
    method: "POST",
    body: payload,
    ...options,
  });
}
export async function getDuePensionProfitsApi(payload, options = {}) {
  return await apiRequest(`${END_POINT}maturity/profit-due`, {
    method: "POST",
    body: payload,
    ...options,
  });
}
export async function markPensionProfitPaidApi(ledgerId) {
  return await apiRequest(`${END_POINT}maturity/profit-due/${encodeURIComponent(ledgerId)}/paid`, {
    method: "PUT",
  });
}

export async function settleMaturedSchemeApi(userSchemeId, payload, proof) {
  const body = new FormData();
  body.append(
    "data",
    new Blob([JSON.stringify(payload)], { type: "application/json" }),
  );
  if (proof) body.append("proof", proof);

  return await apiRequest(
    `${END_POINT}maturity/user/${encodeURIComponent(userSchemeId)}/settlement`,
    {
      method: "POST",
      body,
    },
  );
}

export async function getUserProfileApi(userId) {
  return await apiRequest(`${END_POINT}userProfile/${userId}`, {
    method: "GET"
  });
}

export async function updateAdminUserProfileApi(userId, payload) {
  return await apiRequest(`${END_POINT}user/${userId}/profile`, {
    method: "PUT",
    body: payload,
  });
}
//pending----------------------------------------------------------------------

export async function fetchAdminDashboard(params) {
  return await apiRequest(`${END_POINT}dashboard`, { params });
}

export async function fetchWithdrawalRequests(params) {
  return await apiRequest(`${END_POINT}withdrawals`, { params });
}

export async function updateWithdrawalStatus(withdrawalId, status) {
  return await apiRequest(`${END_POINT}withdrawals/${withdrawalId}`, {
    method: "PUT",
    body: { status },
  });
}

export async function fetchIssues(params) {
  return await apiRequest(`${END_POINT}issues`, { params });
}

export async function resolveIssue(issueId) {
  return await apiRequest(`${END_POINT}issues/${issueId}/resolve`, {
    method: "PUT",
  });
}

export async function fetchRemitters(params) {
  return await apiRequest(`${END_POINT}remitters`, { params });
}

export async function fetchFundraiserCodes(params) {
  return await apiRequest(`${END_POINT}fundraiser-codes`, { params });
}

export async function createFundraiserCode(codeData) {
  return await apiRequest(`${END_POINT}fundraiser-codes`, {
    method: "POST",
    body: codeData,
  });
}

export async function addBulkUsersApi(payload) {
  return await apiRequest(`${END_POINT}user/bulk`, {
    method: "POST",
    body: payload,
  });
}

export async function addBulkUsersCsvApi(formData) {
  return await apiRequest(`${END_POINT}user/bulk-csv`, {
    method: "POST",
    body: formData,
    headers: {
      "Content-Type": "multipart/form-data",
    },
  });
}
