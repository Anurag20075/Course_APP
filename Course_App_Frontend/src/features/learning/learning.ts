import { useEffect, useRef, useState } from "react";
import { apiFetch } from "../../shared/session";

type Lesson = {
  id: number;
  title: string;
  completed?: boolean;
  description?: string;
  videoId?: string;
};
export type Section = { id: number; title: string; lessons: Lesson[] };
export type Enrollment = {
  courseId: number;
  title: string;
  instructor: string;
  status: "ACTIVE" | "COMPLETED";
  progress: {
    completedLessons: number;
    totalLessons: number;
    percentage: number;
  };
};
type Access =
  | { kind: "pending" | "available" | "restricted" | "error" }
  | {
      kind: "member";
      enrollment: Enrollment;
      sections: Section[];
      next: number | null;
    };

function named(item: unknown): item is { id: number; title: string } {
  return (
    !!item &&
    typeof item === "object" &&
    "id" in item &&
    Number.isSafeInteger(item.id) &&
    "title" in item &&
    typeof item.title === "string"
  );
}
function sections(value: unknown, privateView = false): Section[] {
  if (!Array.isArray(value)) throw Error();
  return value.map((section) => {
    if (
      !named(section) ||
      !("lessons" in section) ||
      !Array.isArray(section.lessons)
    )
      throw Error();
    const lessons = section.lessons.map((item) => {
      if (!named(item)) throw Error();
      const base = { id: item.id, title: item.title };
      if (!privateView) return base;
      return {
        ...base,
        completed: "completed" in item && item.completed === true,
        description:
          "description" in item && typeof item.description === "string"
            ? item.description
            : undefined,
        videoId:
          "videoId" in item &&
          typeof item.videoId === "string" &&
          /^[\w-]{11}$/.test(item.videoId)
            ? item.videoId
            : undefined,
      };
    });
    return { id: section.id, title: section.title, lessons };
  });
}
function signal(controller: AbortController) {
  return AbortSignal.any([controller.signal, AbortSignal.timeout(15000)]);
}
export function usePreview(id: number) {
  const [modules, set] = useState<Section[] | null>();
  const [version, retry] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const res = await apiFetch("/courses/" + id + "/curriculum", {
          signal: signal(controller),
        });
        if (!res.ok) throw Error();
        const data = await res.json();
        if (data.courseId !== id) throw Error();
        if (!controller.signal.aborted) set(sections(data.modules));
      } catch {
        if (!controller.signal.aborted) set(null);
      }
    }
    load();
    return () => controller.abort();
  }, [id, version]);
  return {
    modules,
    reload: () => {
      set(undefined);
      retry((v) => v + 1);
    },
  };
}
async function membership(
  id: number,
  role: string,
  controller: AbortController,
): Promise<Access> {
  if (role !== "STUDENT" && role !== "INSTRUCTOR")
    return { kind: "restricted" };
  const res = await apiFetch("/my-learning/" + id, {
    signal: signal(controller),
  });
  if (res.status === 403) return { kind: "restricted" };
  if (res.status === 404)
    return { kind: role === "STUDENT" ? "available" : "restricted" };
  if (!res.ok) throw Error();
  const data = await res.json();
  const enrollment = parseEnrollment(data.enrollment);
  if (enrollment.courseId !== id) throw Error();
  return {
    kind: "member",
    enrollment,
    sections: sections(data.modules, true),
    next: data.nextLessonId ?? null,
  };
}
export function useMembership(id: number, role: string) {
  const [access, set] = useState<Access>({ kind: "pending" });
  const [busy, wait] = useState(false);
  const [notice, notify] = useState("");
  const [version, retry] = useState(0);
  const operation = useRef<AbortController | null>(null);
  useEffect(() => {
    const controller = new AbortController();
    membership(id, role, controller)
      .then((value) => {
        if (!controller.signal.aborted) set(value);
      })
      .catch(() => {
        if (!controller.signal.aborted) set({ kind: "error" });
      });
    return () => {
      controller.abort();
      operation.current?.abort();
    };
  }, [id, role, version]);
  async function change(cancel = false) {
    if (
      operation.current ||
      (cancel
        ? access.kind !== "member" || access.enrollment.status !== "ACTIVE"
        : access.kind !== "available")
    )
      return;
    const controller = new AbortController();
    operation.current = controller;
    wait(true);
    notify("");
    try {
      const response = await apiFetch("/courses/" + id + "/enroll", {
        method: cancel ? "DELETE" : "POST",
        signal: signal(controller),
      });
      if (controller.signal.aborted) return;
      if (response.status === 403) {
        set({ kind: "restricted" });
        return;
      }
      if (response.status !== (cancel ? 204 : 201) && response.status !== 409)
        throw Error();
      // Reconcile a duplicate request or stale tab against the authenticated course view.
      const updated = await membership(id, role, controller);
      if (controller.signal.aborted) return;
      set(updated);
      if (updated.kind === "member")
        notify(
          cancel
            ? "This enrollment could not be cancelled."
            : response.status === 409
              ? "You’re already enrolled."
              : "You’re enrolled. Your lessons are ready below.",
        );
      else if (updated.kind === "available")
        notify(
          cancel
            ? "Enrollment cancelled."
            : "Enrollment could not be confirmed. Please try again.",
        );
    } catch {
      if (!controller.signal.aborted) set({ kind: "error" });
    } finally {
      operation.current = null;
      if (!controller.signal.aborted) wait(false);
    }
  }
  return {
    access,
    busy,
    notice,
    change,
    reload: () => {
      set({ kind: "pending" });
      notify("");
      retry((v) => v + 1);
    },
  };
}
export function parseEnrollment(value: unknown): Enrollment {
  if (!value || typeof value !== "object") throw Error();
  const row = value as Partial<Enrollment>;
  const progress = row.progress;
  if (
    !Number.isSafeInteger(row.courseId) ||
    typeof row.title !== "string" ||
    typeof row.instructor !== "string" ||
    (row.status !== "ACTIVE" && row.status !== "COMPLETED") ||
    !progress ||
    ![
      progress.completedLessons,
      progress.totalLessons,
      progress.percentage,
    ].every(Number.isSafeInteger) ||
    progress.completedLessons < 0 ||
    progress.totalLessons < progress.completedLessons ||
    progress.percentage < 0 ||
    progress.percentage > 100
  )
    throw Error();
  return {
    courseId: row.courseId!,
    title: row.title,
    instructor: row.instructor,
    status: row.status,
    progress,
  };
}
