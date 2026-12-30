import { authenticate } from "../../shared/session";
import { useNavigate } from "react-router-dom";
import { LoaderCircle } from "lucide-react";
import { useState, useRef, useEffect } from "react";
import { Link, useLocation } from "react-router-dom";
import { motion, MotionConfig, useReducedMotion } from "motion/react";
import {
  Mail,
  LockKeyhole,
  UserRound,
  Check,
  ArrowRight,
  ArrowLeft,
  Eye,
  EyeOff,
} from "lucide-react";
import Artwork from "../../shared/components/Artwork";
import Growth from "./Growth";
import { Logo } from "../../shared/layout/PublicLayout";
import "./auth.css";
const enter = { opacity: 0, y: 12 },
  show = { opacity: 1, y: 0 };
export default function Auth() {
  const { pathname } = useLocation();
  const signup = pathname === "/register";
  const reduced = useReducedMotion();
  return (
    <MotionConfig
      transition={{ duration: reduced ? 0 : 0.32, ease: "easeOut" }}
    >
      <main className={signup ? "auth signup" : "auth"}>
        <aside>
          <Logo />
          <motion.div
            key={pathname}
            className="story"
            initial={enter}
            animate={show}
          >
            <motion.div
              initial={{ rotate: signup ? -4 : 4, scale: 0.94 }}
              animate={{ rotate: 0, scale: 1 }}
              transition={{ duration: reduced ? 0 : 0.55, ease: "easeOut" }}
            >
              {signup ? <Growth /> : <Artwork />}
            </motion.div>
            <h2>
              {signup ? "Great things start" : "A little better,"}
              <br />
              <span>{signup ? "with curiosity." : "every day."}</span>
            </h2>
            <p>
              {signup
                ? "Take the first step towards something new."
                : "Your learning journey is waiting for you."}
            </p>
          </motion.div>
        </aside>
        <section>
          <Link className="back" to="/">
            <ArrowLeft size={19} /> Back to Home
          </Link>
          <AuthForm key={pathname} signup={signup} />
        </section>
      </main>
    </MotionConfig>
  );
}
function AuthForm({ signup }: { signup: boolean }) {
  const { search, state } = useLocation();
  const navigate = useNavigate();
  const request = useRef<AbortController | null>(null);
  const [busy, setBusy] = useState(false);
  useEffect(() => () => request.current?.abort(), []);
  const reduced = useReducedMotion();
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [visible, toggle] = useState<string[]>([]);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const heading = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    heading.current?.focus();
  }, []);
  const fields = signup
    ? ["username", "email", "password", "confirm"]
    : ["email", "password"];

  return (
    <motion.form
      initial={enter}
      animate={show}
      noValidate
      aria-busy={busy}
      onSubmit={async (e) => {
        e.preventDefault();
        if (request.current) return;
        const form = e.currentTarget;
        const data = new FormData(form);
        const issues: Record<string, string> = {};
        for (const key of fields) {
          const input = form.elements.namedItem(key) as HTMLInputElement;
          if (!input.value.trim()) issues[key] = "This field is required.";
          else if (!input.validity.valid)
            issues[key] = "Enter a valid email address.";
          else if (
            key === "password" &&
            ((signup && input.value.length < 8) ||
              new TextEncoder().encode(input.value).length > 72)
          )
            issues[key] = !signup
              ? "Use at most 72 bytes."
              : "Use at least 8 characters and at most 72 bytes.";
          else if (key === "confirm" && input.value !== data.get("password"))
            issues[key] = "Passwords do not match.";
        }
        const first = Object.keys(issues)[0];
        setErrors(issues);
        if (first) {
          (form.elements.namedItem(first) as HTMLInputElement).focus();
          return;
        }
        const controller = new AbortController();
        request.current = controller;
        setBusy(true);
        const failure = await authenticate(
          {
            email: String(data.get("email")).trim(),
            password: String(data.get("password")),
            ...(signup
              ? { username: String(data.get("username")).trim() }
              : {}),
          },
          controller.signal,
        );
        if (controller.signal.aborted) return;
        request.current = null;
        setBusy(false);
        if (failure) {
          setErrors(failure);
          const field = form.elements.namedItem(Object.keys(failure)[0]);
          if (field instanceof HTMLInputElement) field.focus();
        } else if (signup)
          navigate("/login" + search, {
            replace: true,
            state: { registered: true },
          });
      }}
    >
      <div className="chapter">
        <span aria-hidden="true">✳</span>
        {signup ? "Create account" : "Sign in"}
      </div>
      <h1 ref={heading} tabIndex={-1}>
        {signup ? "Your next chapter" : "Welcome back"}
        <span>.</span>
      </h1>
      <p>
        {signup
          ? "Create an account and start learning."
          : search.includes("intent=teach")
            ? "Sign in to return to the instructor section."
            : "Ready to pick up where you left off?"}
      </p>
      {!signup && !errors.notice && !busy && (
        <div role="status">
          {state?.passwordChanged
            ? "Password updated. Sign in with your new password."
            : state?.registered
              ? "Account created. Sign in to continue."
              : state?.expired
                ? "Your session expired. Sign in again."
                : null}
        </div>
      )}
      {fields.map((key, index) => {
        const secret = key === "password" || key === "confirm",
          seen = visible.includes(key);
        const Icon = secret ? LockKeyhole : key === "email" ? Mail : UserRound;
        const matches =
          key === "confirm" && confirm.length > 0 && confirm === password;
        const label =
          key === "confirm"
            ? "Confirm password"
            : key[0].toUpperCase() + key.slice(1);
        return (
          <motion.div
            key={key}
            className="field"
            initial={enter}
            animate={show}
            transition={{
              duration: reduced ? 0 : 0.3,
              delay: reduced ? 0 : index * 0.045,
            }}
          >
            <div className="fieldTitle">
              <label htmlFor={key}>{label}</label>
              {matches && (
                <motion.span initial={enter} animate={show} role="status">
                  <Check size={15} /> Matches
                </motion.span>
              )}
            </div>
            <div className="relative">
              <Icon className="fieldIcon" aria-hidden="true" size={20} />
              <input
                readOnly={busy}
                id={key}
                name={key}
                required
                maxLength={secret ? undefined : 255}
                type={
                  secret && !seen
                    ? "password"
                    : key === "email"
                      ? "email"
                      : "text"
                }
                autoComplete={
                  secret ? (signup ? "new-password" : "current-password") : key
                }
                placeholder={
                  key === "email"
                    ? "you@example.com"
                    : signup && key === "password"
                      ? "At least 8 characters"
                      : label
                }
                aria-invalid={!!errors[key]}
                aria-describedby={errors[key] ? key + "Error" : undefined}
                onChange={(e) => {
                  if (signup && key === "password") setPassword(e.target.value);
                  if (key === "confirm") setConfirm(e.target.value);
                  setErrors({
                    ...errors,
                    [key]: "",
                    notice: "",
                    ...(key === "password" ? { confirm: "" } : {}),
                  });
                }}
              />
              {secret && (
                <button
                  type="button"
                  className="absolute right-0 inset-y-0 px-4"
                  aria-label={(seen ? "Hide " : "Show ") + label}
                  onClick={() =>
                    toggle(
                      seen
                        ? visible.filter((v) => v !== key)
                        : [...visible, key],
                    )
                  }
                >
                  <motion.span
                    className="block"
                    key={String(seen)}
                    initial={{ opacity: 0, scale: 0.75 }}
                    animate={{ opacity: 1, scale: 1 }}
                  >
                    {seen ? <EyeOff size={20} /> : <Eye size={20} />}
                  </motion.span>
                </button>
              )}
            </div>
            {errors[key] && (
              <motion.small
                initial={enter}
                animate={show}
                id={key + "Error"}
                role="alert"
              >
                {errors[key]}
              </motion.small>
            )}
          </motion.div>
        );
      })}
      <button
        disabled={busy}
        className="btn w-full mt-2 disabled:opacity-70 disabled:cursor-wait"
      >
        {busy ? (
          <>
            {signup ? "Creating account…" : "Signing in…"}
            <LoaderCircle className="motion-safe:animate-spin" />
          </>
        ) : (
          <>
            {signup ? "Create Account" : "Sign In"} <ArrowRight />
          </>
        )}
      </button>
      {errors.notice && (
        <motion.small role="alert" initial={enter} animate={show}>
          {errors.notice}
        </motion.small>
      )}
      <div className="switchAuth">
        {signup ? "Already a member?" : "New to Learnspace?"}{" "}
        <Link
          className="underline"

          to={(signup ? "/login" : "/register") + search}
        >
          {signup ? "Sign in" : "Create an Account"}
        </Link>
      </div>
    </motion.form>
  );
}
