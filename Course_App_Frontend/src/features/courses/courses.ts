import { useEffect, useState } from "react";
import { apiFetch } from "../../shared/session";
export type Course = {
  id: number;
  title: string;
  description: string;
  instructor?: string;
};
export function parse(data: unknown): Course[] {
  if (!Array.isArray(data)) throw Error();
  return data.map((item) => {
    if (
      !Number.isInteger(item?.id) ||
      typeof item.title !== "string" ||
      item.status !== "PUBLISHED"
    )
      throw Error();
    return {
      id: item.id,
      title: item.title,
      description: typeof item.description === "string" ? item.description : "",
      instructor:
        typeof item.instructor === "string" ? item.instructor : undefined,
    };
  });
}
type Result = { key: string; items?: Course[]; error?: string };
const cache = new Map<string, { expires: number; items: Course[] }>();
export function useCourses(query: string, id?: string) {
  const key = JSON.stringify([query, id]);
  const [result, set] = useState<Result>();
  const [attempt, retry] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    async function get() {
      const hit = cache.get(key);
      if (hit && hit.expires > Date.now()) {
        set({ key, items: hit.items });
        return;
      }
      if (id && !/^\d+$/.test(id)) {
        set({ key, error: "Course not found." });
        return;
      }
      try {
        const response = await apiFetch(
          id ? "/courses/" + id : query ? "/courses/search" : "/courses",
          { signal: AbortSignal.any([signal, AbortSignal.timeout(15000)]) },
          query ? new URLSearchParams({ query }) : undefined,
        );
        if (signal.aborted) return;
        if (response.status === 404 && id) {
          set({ key, error: "This course is no longer available." });
          return;
        }
        if (!response.ok) throw Error();
        const data = await response.json();
        if (signal.aborted) return;
        const items = parse(id ? [data] : data);
        if (cache.size >= 24) cache.delete(cache.keys().next().value!);
        cache.set(key, { items, expires: Date.now() + 30000 });
        set({ key, items });
      } catch {
        if (!signal.aborted)
          set({
            key,
            error:
              "We couldn’t load the library. Check your connection and try again.",
          });
      }
    }
    const timer = setTimeout(get, query ? 400 : 0);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [key, query, id, attempt]);
  return {
    ...(result?.key === key ? result : {}),
    reload: () => {
      cache.delete(key);
      set(undefined);
      retry((n) => n + 1);
    },
  };
}
