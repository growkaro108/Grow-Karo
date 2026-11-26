import { apiRequest } from "./apiClient";

export async function employeeLogin(payload) {
  return apiRequest("/employee/login", {
    method: "POST",
    body: payload,
  });
}

export async function employeeLogout() {
  return apiRequest("/employee/logout", {
    method: "POST",
  });
}
