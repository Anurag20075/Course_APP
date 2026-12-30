import { useEffect, useState } from "react";
import { apiFetch } from "../../shared/session";

export type Summary = {
  id: number;
  title: string;
  passPercentage: number;
  maxAttempts: number;
};
type Question = { id: number; prompt: string; options: string[] };
export type Paper = {
  quiz: Summary;
  questions: Question[];
  attemptsUsed: number;
};
export type Result = {
  attemptId: number;
  attemptNumber: number;
  correct: number;
  total: number;
  percentage: number;
  passed: boolean;
  submittedAt: string;
};
function positive(n: unknown): n is number {
  return typeof n === "number" && Number.isSafeInteger(n) && n > 0;
}
function record(x: unknown): x is Record<string, unknown> {
  return typeof x === "object" && x !== null;
}
function summary(x: unknown): x is Summary {
  return (
    record(x) &&
    positive(x.id) &&
    typeof x.title === "string" &&
    x.status === "PUBLISHED" &&
    positive(x.passPercentage) &&
    x.passPercentage <= 100 &&
    positive(x.maxAttempts) &&
    x.maxAttempts <= 100
  );
}
function question(q: unknown): q is Question {
  return (
    record(q) &&
    positive(q.id) &&
    typeof q.prompt === "string" &&
    Array.isArray(q.options) &&
    q.options.length >= 2 &&
    q.options.length <= 10 &&
    q.options.every((o) => typeof o === "string")
  );
}
function result(r: unknown): r is Result {
  return (
    record(r) &&
    positive(r.attemptId) &&
    positive(r.attemptNumber) &&
    positive(r.total) &&
    typeof r.correct === "number" &&
    Number.isInteger(r.correct) &&
    r.correct >= 0 &&
    r.correct <= r.total &&
    typeof r.percentage === "number" &&
    Number.isInteger(r.percentage) &&
    r.percentage >= 0 &&
    r.percentage <= 100 &&
    typeof r.passed === "boolean" &&
    typeof r.submittedAt === "string" &&
    Number.isFinite(Date.parse(r.submittedAt))
  );
}
export function readList(data: unknown): Summary[] {
  if (!Array.isArray(data) || !data.every(summary)) throw Error();
  return data;
}
export function readPaper(data: unknown): Paper {
  if (
    !record(data) ||
    !summary(data.quiz) ||
    typeof data.attemptsUsed !== "number" ||
    !Number.isSafeInteger(data.attemptsUsed) ||
    data.attemptsUsed < 0 ||
    !Array.isArray(data.questions) ||
    !data.questions.length ||
    data.questions.length > 100 ||
    !data.questions.every(question) ||
    new Set(data.questions.map((q) => q.id)).size !== data.questions.length
  )
    throw Error();
  return {
    quiz: data.quiz,
    questions: data.questions,
    attemptsUsed: data.attemptsUsed,
  };
}
export function readHistory(data: unknown): Result[] {
  if (!Array.isArray(data) || !data.every(result)) throw Error();
  return data;
}
export function useQuizData<T>(path: string, parse: (value: unknown) => T) {
  const [data, set] = useState<T>();
  const [error, fail] = useState("");
  const [version, retry] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    async function get() {
      try {
        const res = await apiFetch(path, {
          signal: AbortSignal.any([
            controller.signal,
            AbortSignal.timeout(15000),
          ]),
        });
        if (!res.ok)
          throw new Error(
            res.status === 403 || res.status === 404 ? "unavailable" : "failed",
          );
        const value = parse(await res.json());
        if (!controller.signal.aborted) set(value);
      } catch (e) {
        if (!controller.signal.aborted)
          fail(
            e instanceof Error && e.message === "unavailable"
              ? "This content is unavailable for your enrollment."
              : "We couldn’t load the quiz data. Please try again.",
          );
      }
    }
    get();
    return () => controller.abort();
  }, [path, parse, version]);
  return {
    data,
    error,
    reload() {
      fail("");
      set(undefined);
      retry((n) => n + 1);
    },
  };
}
export async function submitQuiz(
  path: string,
  paper: Paper,
  choices: Record<number, number>,
  signal: AbortSignal,
) {
  const attemptNumber = paper.attemptsUsed + 1;
  const answers = paper.questions.map((q) => ({
    questionId: q.id,
    optionIndex: choices[q.id],
  }));
  const res = await apiFetch(path + "/attempts", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ attemptNumber, answers }),
    signal: AbortSignal.any([signal, AbortSignal.timeout(20000)]),
  });
  if (res.status !== 201) return { status: res.status };
  const value = await res.json();
  if (
    !result(value) ||
    value.attemptNumber !== attemptNumber ||
    value.total !== answers.length
  )
    throw Error();
  return { status: 201, result: value };
}
