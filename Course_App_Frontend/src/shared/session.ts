import { useSyncExternalStore } from "react";
type Session = { token: string; email: string; role: string; expires: number };
let current: Session | null = null;
let timer: number | undefined;
const listeners = new Set<() => void>();
function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}
export function useSession() {
  return useSyncExternalStore(subscribe, () => current);
}
function update(value: Session | null) {
  current = value;
  clearTimeout(timer);
  if (value)
    timer = window.setTimeout(() => logout(true), value.expires - Date.now());
  listeners.forEach((listener) => listener());
}
export function logout(expired = false) {
  update(null);
  if (expired) window.dispatchEvent(new Event("session-expired"));
}
function readSession(data: unknown): Session | null {
  if (
    !data ||
    typeof data !== "object" ||
    !("token" in data) ||
    !("email" in data) ||
    !("role" in data)
  )
    return null;
  const { token, email, role } = data;
  if (
    typeof token !== "string" ||
    typeof email !== "string" ||
    !email ||
    typeof role !== "string" ||
    !role ||
    !/^[-_A-Za-z0-9]+\.[-_A-Za-z0-9]+\.[-_A-Za-z0-9]+$/.test(token)
  )
    return null;
  try {
    // Only schedule local expiry. Spring validates signatures and permissions.
    const { exp } = JSON.parse(
      atob(token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")),
    );
    const expires = exp * 1000;
    if (!Number.isSafeInteger(exp) || expires <= Date.now()) return null;
    return { token, email, role, expires };
  } catch {
    return null;
  }
}
type Credentials = { email: string; password: string; username?: string };
export async function authenticate(
  credentials: Credentials,
  signal: AbortSignal,
): Promise<Record<string, string> | null> {
  const signup = credentials.username !== undefined;
  const timeout = AbortSignal.timeout(15000);
  const invalid = { notice: "Unexpected server response. Please try again." };
  try {
    const res = await fetch(signup ? "/api/auth/register" : "/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(credentials),
      signal: AbortSignal.any([signal, timeout]),
      redirect: "error",
    });
    const body = await res.json().catch(() => null);
    if (signal.aborted) return null;
    if (res.status === 409 && signup) {
      if (body?.message === "Username already taken")
        return { username: "This username is taken. Choose another." };
      if (
        typeof body?.message === "string" &&
        body.message.startsWith("An account with the email")
      )
        return { email: "This email is already registered. Try signing in." };
      return { notice: "That email or username may already be in use." };
    }
    if (!res.ok) {
      const messages: Record<number, string> = {
        400: "Check your details and try again.",
        401: "Incorrect email or password.",
        403: "Access denied. Please check your account.",
        429: "Too many attempts. Wait a moment and try again.",
      };
      return {
        notice:
          messages[res.status] ??
          "The service is unavailable. Please try again later.",
      };
    }
    if (body?.success !== true || res.status !== (signup ? 201 : 200))
      return invalid;
    if (!signup) {
      const session = readSession(body.data);
      if (!session) return invalid;
      update(session);
    }
    return null;
  } catch {
    return {
      notice: timeout.aborted
        ? "Request timed out. Please try again."
        : "Unable to connect. Check your connection and try again.",
    };
  }
}
export async function apiFetch(
  path: string,
  options: RequestInit = {},
  params?: URLSearchParams,
) {
  if (!/^\/[a-zA-Z0-9_-]+(?:\/[a-zA-Z0-9_-]+)*$/.test(path))
    throw new Error("Invalid API path");
  if (current && current.expires <= Date.now()) logout(true);
  const active = current;
  const headers = new Headers(options.headers);
  if (active) headers.set("Authorization", "Bearer " + active.token);
  const response = await fetch(
    "/api" + path + (params ? "?" + params.toString() : ""),
    {
      ...options,
      headers,
      redirect: "error",
    },
  );
  if (response.status === 401 && active && current === active) logout(true);
  return response;
}
