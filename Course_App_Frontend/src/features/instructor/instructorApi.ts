import { useState, useEffect } from "react";
import { apiFetch } from "../../shared/session";
export const applications = "/me/instructor-applications";
type Page<T> = { items: T[]; total: number; page: number; totalPages: number };
type Application = {
  id: number;
  motivation: string;
  status: "PENDING" | "APPROVED" | "REJECTED";
  submittedAt: string;
  reviewedAt?: string | null;
  feedback?: string | null;
};
type Course = {
  id: number;
  title: string;
  description: string;
  status: "PUBLISHED" | "DRAFT";
  studentCount: number;
  moduleCount: number;
  lessonCount: number;
};
const fields = [
  "totalCourses",
  "publishedCourses",
  "draftCourses",
  "uniqueStudents",
  "activeEnrollments",
  "completedEnrollments",
  "totalLessons",
  "totalQuizzes",
  "totalCertificatesIssued",
] as const;
export type Stats = Record<(typeof fields)[number], number>;
function record(x: unknown): x is Record<string, unknown> {
  return !!x && typeof x === "object";
}
function count(n: unknown): n is number {
  return typeof n === "number" && Number.isSafeInteger(n) && n >= 0;
}
function date(s: unknown) {
  return typeof s === "string" && Number.isFinite(Date.parse(s));
}
function application(x: unknown): x is Application {
  return (
    record(x) &&
    count(x.id) &&
    typeof x.motivation === "string" &&
    ["PENDING", "APPROVED", "REJECTED"].some((v) => x.status === v) &&
    date(x.submittedAt) &&
    (x.reviewedAt == null || date(x.reviewedAt)) &&
    (x.feedback == null || typeof x.feedback === "string")
  );
}
function course(x: unknown): x is Course {
  return (
    record(x) &&
    count(x.id) &&
    typeof x.title === "string" &&
    typeof x.description === "string" &&
    (x.status === "PUBLISHED" || x.status === "DRAFT") &&
    [x.studentCount, x.lessonCount, x.moduleCount].every(count)
  );
}
function page<T>(valid: (item: unknown) => item is T) {
  return (x: unknown): Page<T> => {
    if (
      !record(x) ||
      !Array.isArray(x.items) ||
      !x.items.every(valid) ||
      ![x.page, x.total, x.totalPages].every(count)
    )
      throw Error();
    return x as Page<T>;
  };
}
export const readApplications = page(application);
export const readCourses = page(course);
export function readStats(x: unknown): Stats {
  if (!record(x) || !fields.every((key) => count(x[key]))) throw Error();
  return x as Stats;
}
export function useInstructorData<T>(
  path: string,
  parse: (x: unknown) => T,
  query = "",
) {
  const [result, set] = useState<{ key: string; data?: T; error?: string }>();
  const [version, refresh] = useState(0);
  const key = path + "?" + query + "#" + version;
  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const res = await apiFetch(
          path,
          {
            cache: "no-store",
            signal: AbortSignal.any([
              controller.signal,
              AbortSignal.timeout(15000),
            ]),
          },
          new URLSearchParams(query),
        );
        if (!res.ok) throw Error(String(res.status));
        const data = parse(await res.json());
        if (!controller.signal.aborted) set({ key, data });
      } catch (e) {
        if (!controller.signal.aborted)
          set({
            key,
            error:
              e instanceof Error && e.message === "403"
                ? "This account doesn’t have access."
                : "Couldn’t load the data. Check your connection and try again.",
          });
      }
    }
    load();
    return () => controller.abort();
  }, [key, path, parse, query]);
  return {
    data: result?.key === key ? result.data : undefined,
    error: result?.key === key ? result.error : undefined,
    reload: () => refresh((n) => n + 1),
  };
}
export async function submitApplication(
  motivation: string,
  signal: AbortSignal,
) {
  const res = await apiFetch(applications, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ motivation }),
    signal: AbortSignal.any([signal, AbortSignal.timeout(20000)]),
  });
  if (res.status === 409) return "pending";
  if (res.status === 403) return "forbidden";
  if (res.status !== 201 || !application(await res.json())) throw Error();
  return "sent";
}
