"use client";

import { useEffect, useState } from "react";
import { useEventStream } from "@/api/useEventStream";
import { apiRequest, buildSseUrl } from "@/api/apiClient";
import { fetchAllUsersApi } from "@/api/adminApi";
import { mapBackendLog } from "./Activity/activityLogShared";
import { normalizeUser, PAGE_SIZE } from "./Report/reportUtils";
import EnrollmentTimelinePanel from "./overview/EnrollmentTimelinePanel";
import LiveActivityPanel from "./overview/LiveActivityPanel";
import OverviewStatsGrid from "./overview/OverviewStatsGrid";
import { OverviewLoadingSkeleton } from "./overview/OverviewSkeletons";
import SchemeAumPanel from "./overview/SchemeAumPanel";
import SystemHealthPanel from "./overview/SystemHealthPanel";

export default function OverviewTab() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [healthItems, setHealthItems] = useState([]);
  const [healthUpdatedAt, setHealthUpdatedAt] = useState(null);
  const [healthConnection, setHealthConnection] = useState("connecting");
  const [enrollmentUsers, setEnrollmentUsers] = useState([]);
  const [enrollmentLoading, setEnrollmentLoading] = useState(true);

  useEffect(() => {
    let active = true;

    const loadOverview = async () => {
      try {
        const response = await apiRequest("/admin/overview", {
          method: "GET",
        });
        if (response?.status !== "success") {
          throw new Error(
            response?.message || "Overview API request failed.",
          );
        }
        if (active) {
          setStats(response.data);
          if (Array.isArray(response.data?.health)) {
            setHealthItems(response.data.health);
          }
        }
      } catch (error) {
        console.error("Failed to load overview:", error);
      } finally {
        if (active) setLoading(false);
      }
    };

    loadOverview();
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    const eventSource = new EventSource(
      buildSseUrl("admin/overview/health/stream"),
      { withCredentials: true },
    );
    const handleHealth = (event) => {
      try {
        const nextHealth = JSON.parse(event.data);
        if (!Array.isArray(nextHealth)) {
          throw new Error("Health stream returned an invalid payload.");
        }
        setHealthItems(nextHealth);
        setHealthUpdatedAt(new Date());
        setHealthConnection("live");
      } catch (error) {
        console.error("Failed to process backend health event:", error);
      }
    };
    const handleHealthError = () => setHealthConnection("delayed");

    eventSource.onerror = () => setHealthConnection("reconnecting");
    eventSource.addEventListener("health", handleHealth);
    eventSource.addEventListener("health-error", handleHealthError);

    return () => {
      eventSource.removeEventListener("health", handleHealth);
      eventSource.removeEventListener("health-error", handleHealthError);
      eventSource.close();
    };
  }, []);

  useEffect(() => {
    let cancelled = false;

    const loadEnrollmentUsers = async () => {
      try {
        const firstPage = await fetchAllUsersApi("", 1, PAGE_SIZE);
        if (
          firstPage?.status !== "success" ||
          !Array.isArray(firstPage.data?.content)
        ) {
          throw new Error(firstPage?.message || "Could not load enrollments.");
        }

        const totalUsers = Number(firstPage.data.totalElements);
        if (!Number.isSafeInteger(totalUsers) || totalUsers < 0) {
          throw new Error("The users API returned an invalid user count.");
        }

        const pages = [firstPage.data.content];
        const totalPages = Math.ceil(totalUsers / PAGE_SIZE);
        for (
          let firstPageInBatch = 2;
          firstPageInBatch <= totalPages;
          firstPageInBatch += 4
        ) {
          const lastPageInBatch = Math.min(firstPageInBatch + 3, totalPages);
          const batch = await Promise.all(
            Array.from(
              { length: lastPageInBatch - firstPageInBatch + 1 },
              (_, index) =>
                fetchAllUsersApi("", firstPageInBatch + index, PAGE_SIZE),
            ),
          );
          batch.forEach((response) => {
            if (
              response?.status !== "success" ||
              !Array.isArray(response.data?.content)
            ) {
              throw new Error(
                response?.message || "Could not load enrollments.",
              );
            }
            pages.push(response.data.content);
          });
        }

        const records = pages.flat();
        if (records.length !== totalUsers) {
          throw new Error(
            "The users API returned an incomplete enrollment list.",
          );
        }
        if (!cancelled) setEnrollmentUsers(records.map(normalizeUser));
      } catch (error) {
        console.error("Failed to load overview enrollments:", error);
      } finally {
        if (!cancelled) setEnrollmentLoading(false);
      }
    };

    loadEnrollmentUsers();
    return () => {
      cancelled = true;
    };
  }, []);

  const { items: feed, connectionStatus } = useEventStream({
    endpoint: buildSseUrl("admin/activity-logs/stream"),
    eventName: "activity",
    mapEvent: mapBackendLog,
    maxItems: 50,
  });

  if (loading) {
    return <OverviewLoadingSkeleton />;
  }

  return (
    <div className="space-y-6">
      <OverviewStatsGrid stats={stats} />

      <div className="grid grid-cols-1 gap-4 xl:grid-cols-5">
        <EnrollmentTimelinePanel
          users={enrollmentUsers}
          loading={enrollmentLoading}
        />
        <LiveActivityPanel
          feed={feed}
          connectionStatus={connectionStatus}
        />
      </div>

      <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">
        <SchemeAumPanel schemeAUM={stats?.schemeAUM ?? []} />
        <SystemHealthPanel
          healthItems={healthItems}
          healthUpdatedAt={healthUpdatedAt}
          healthConnection={healthConnection}
        />
      </div>
    </div>
  );
}
