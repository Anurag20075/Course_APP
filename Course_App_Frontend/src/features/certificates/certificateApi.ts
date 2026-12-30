import { apiFetch } from "../../shared/session";
import { parseEnrollment } from "../learning/learning";

export type Details = {
  recipient: string;
  courseTitle: string;
  completedAt: string;
  issuedAt: string;
};
export type Issued = Details & {
  courseId: number;
  verificationCode: string;
  status: "VALID" | "REVOKED";
};
export type Verification =
  | ({ status: "VALID" } & Details)
  | { status: "REVOKED" }
  | { status: "MISSING" };
export const codePattern = /^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i;
export function extractCode(value: string) {
  const input = value.trim();
  if (codePattern.test(input)) return input.toLowerCase();
  try {
    const url = new URL(input);
    const code = url.pathname.match(
      /^\/(?:certificates\/)?verify\/([^/]+)\/?$/,
    )?.[1];
    if (
      code &&
      codePattern.test(code) &&
      ["http:", "https:"].includes(url.protocol)
    )
      return code.toLowerCase();
  } catch {
    /* A malformed code and an unknown code use the same feedback. */
  }
  return "";
}
function details(item: unknown): Details {
  if (
    !item ||
    typeof item !== "object" ||
    !("recipient" in item) ||
    typeof item.recipient !== "string" ||
    !("courseTitle" in item) ||
    typeof item.courseTitle !== "string" ||
    !("completedAt" in item) ||
    typeof item.completedAt !== "string" ||
    !Number.isFinite(Date.parse(item.completedAt)) ||
    !("issuedAt" in item) ||
    typeof item.issuedAt !== "string" ||
    !Number.isFinite(Date.parse(item.issuedAt))
  )
    throw Error();
  const { recipient, courseTitle, completedAt, issuedAt } = item;
  return { recipient, courseTitle, completedAt, issuedAt };
}
function issued(value: unknown): Issued {
  if (
    !value ||
    typeof value !== "object" ||
    !("status" in value) ||
    (value.status !== "VALID" && value.status !== "REVOKED") ||
    !("courseId" in value) ||
    typeof value.courseId !== "number" ||
    !Number.isSafeInteger(value.courseId) ||
    value.courseId < 1 ||
    !("verificationCode" in value) ||
    typeof value.verificationCode !== "string" ||
    !codePattern.test(value.verificationCode)
  )
    throw Error();
  return {
    ...details(value),
    courseId: value.courseId,
    verificationCode: value.verificationCode.toLowerCase(),
    status: value.status,
  };
}
export class CertificateError extends Error {}
async function request(path: string, signal: AbortSignal, method = "GET") {
  const res = await apiFetch("/my-learning/" + path, {
    method,
    cache: "no-store",
    signal: AbortSignal.any([signal, AbortSignal.timeout(20000)]),
  });
  if (!res.ok) {
    const messages: Record<number, string> = {
      403: "This account cannot access student certificates.",
      404: "Certificate or enrollment not found.",
      409: "Complete the course before claiming your certificate.",
      410: "This certificate has been revoked.",
    };
    throw new CertificateError(
      messages[res.status] ??
        "The certificate service is unavailable. Please try again.",
    );
  }
  return res;
}
export async function certificates(signal: AbortSignal) {
  const rows = await (await request("certificates", signal)).json();
  if (!Array.isArray(rows)) throw Error();
  return rows.map(issued);
}
export async function completedCourses(signal: AbortSignal) {
  const res = await apiFetch("/my-learning", {
    cache: "no-store",
    signal: AbortSignal.any([signal, AbortSignal.timeout(15000)]),
  });
  if (!res.ok) throw Error();
  const rows = await res.json();
  if (!Array.isArray(rows)) throw Error();
  return rows.map(parseEnrollment).filter((c) => c.status === "COMPLETED");
}
export async function claim(id: number, signal: AbortSignal) {
  const item = issued(
    await (await request(id + "/certificate", signal, "PUT")).json(),
  );
  if (item.courseId !== id || item.status !== "VALID") throw Error();
  return item;
}
export async function download(item: Issued, signal: AbortSignal) {
  const res = await request(item.courseId + "/certificate/pdf", signal);
  const file = await res.blob();
  if (signal.aborted) return;
  if (file.type.split(";")[0] !== "application/pdf" || !file.size)
    throw Error();
  const href = URL.createObjectURL(file);
  const link = document.createElement("a");
  link.href = href;
  link.download = "certificate-" + item.verificationCode + ".pdf";
  link.click();
  setTimeout(() => URL.revokeObjectURL(href), 30000);
}
export async function verify(
  code: string,
  signal: AbortSignal,
): Promise<Verification> {
  if (!codePattern.test(code)) return { status: "MISSING" };
  // Public verification must not depend on a student's session.
  const res = await fetch("/api/certificates/verify/" + code, {
    cache: "no-store",
    credentials: "omit",
    redirect: "error",
    signal: AbortSignal.any([signal, AbortSignal.timeout(15000)]),
  });
  if (res.status === 404) return { status: "MISSING" };
  if (!res.ok) throw Error();
  const value = await res.json();
  if (value?.status === "REVOKED") return { status: "REVOKED" };
  if (value?.status !== "VALID") throw Error();
  return { ...details(value), status: "VALID" };
}
