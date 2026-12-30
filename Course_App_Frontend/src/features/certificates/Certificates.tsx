import { useEffect, useRef, useState } from "react";
import {
  Link,
  Navigate,
  useLocation,
  useNavigate,
  useParams,
} from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowLeft,
  ArrowRight,
  ArrowUpRight,
  Award,
  BookOpen,
  Copy,
  Download,
  LoaderCircle,
  ShieldCheck,
  ShieldX,
} from "lucide-react";
import { PublicHeader, PublicFooter } from "../../shared/layout/PublicLayout";
import { useSession } from "../../shared/session";
import {
  CertificateError,
  certificates,
  completedCourses,
  claim,
  download,
  verify,
  extractCode,
  type Details,
  type Issued,
} from "./certificateApi";
import "./certificates.css";

const format = new Intl.DateTimeFormat("en", {
  day: "numeric",
  month: "long",
  year: "numeric",
});
function date(value: string) {
  return <time dateTime={value}>{format.format(new Date(value))}</time>;
}
function message(error: unknown) {
  return error instanceof CertificateError
    ? error.message
    : "We couldn’t reach the certificate service. Please try again.";
}
function useResource<T>(load: (signal: AbortSignal) => Promise<T>) {
  const [data, set] = useState<T>();
  const [error, fail] = useState("");
  const [version, change] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    load(controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) set(value);
      })
      .catch((e) => {
        if (!controller.signal.aborted) fail(message(e));
      });
    return () => controller.abort();
  }, [load, version]);
  return {
    data,
    error,
    retry() {
      set(undefined);
      fail("");
      change((n) => n + 1);
    },
  };
}
function Feedback({ error, retry }: { error: string; retry: () => void }) {
  return error ? (
    <div className="certNotice" role="alert">
      {error}{" "}
      <button className="underline" onClick={retry}>
        Try again
      </button>
    </div>
  ) : (
    <div className="action py-6" role="status">
      <LoaderCircle className="motion-safe:animate-spin" />
      Loading certificate records…
    </div>
  );
}
function Seal() {
  return (
    <svg
      className="certSeal"
      viewBox="0 0 200 210"
      aria-hidden="true"
      stroke="#20241f"
      strokeWidth="3"
      strokeLinejoin="round"
    >
      <path
        d="M63 105 24 187l35-9 16 26 36-90 29 89 12-29 33 10-42-94Z"
        fill="var(--orange)"
      />
      <polygon
        points={Array.from({ length: 32 }, (_, i) => {
          const r = i % 2 ? 68 : 80;
          return [
            100 + r * Math.cos((i * Math.PI) / 16),
            86 + r * Math.sin((i * Math.PI) / 16),
          ].join(",");
        }).join(" ")}
        fill="var(--yellow)"
      />
      <circle cx="100" cy="86" r="54" fill="var(--green)" />
      <circle
        cx="100"
        cy="86"
        r="46"
        stroke="var(--paper)"
        strokeDasharray="2 6"
        strokeWidth="2"
        fill="none"
      />
      <path
        d="M70 85l20 20 40-42"
        fill="none"
        stroke="var(--paper)"
        strokeWidth="10"
        strokeLinecap="round"
      />
    </svg>
  );
}
function Document({ item, code }: { item: Details; code: string }) {
  return (
    <article className="certPaper">
      <div className="certMark">
        <BookOpen /> learnspace.
      </div>
      <div className="eyebrow">Certificate of completion</div>
      <h2>{item.recipient}</h2>
      <p>Successfully completed</p>
      <h3>{item.courseTitle}</h3>
      <div className="certDates">
        <div>Completed{date(item.completedAt)}</div>
        <Seal />
        <div>Issued{date(item.issuedAt)}</div>
      </div>
      <code>{code}</code>
    </article>
  );
}
function Claim({ id }: { id: number }) {
  const navigate = useNavigate();
  const active = useRef<AbortController | null>(null);
  const [error, fail] = useState("");
  const [busy, wait] = useState(false);
  useEffect(() => () => active.current?.abort(), []);
  async function issue() {
    if (active.current) return;
    const controller = new AbortController();
    active.current = controller;
    wait(true);
    fail("");
    try {
      const item = await claim(id, controller.signal);
      if (!controller.signal.aborted)
        navigate("/certificates/" + item.verificationCode);
    } catch (e) {
      if (!controller.signal.aborted) fail(message(e));
    } finally {
      active.current = null;
      if (!controller.signal.aborted) wait(false);
    }
  }
  return (
    <div>
      <button className="btn" disabled={busy} onClick={issue}>
        {busy ? "Issuing…" : "Claim certificate"}
        <Award />
      </button>
      {error && <div role="alert">{error}</div>}
    </div>
  );
}
function Eligible({ items }: { items: Issued[] }) {
  const resource = useResource(completedCourses);
  if (!resource.data) return <Feedback {...resource} />;
  const pending = resource.data.filter(
    (c) => !items.some((item) => item.courseId === c.courseId),
  );
  if (!pending.length)
    return items.length ? null : (
      <div className="certNotice">
        <p>Complete a course to earn your first certificate.</p>
        <Link className="btn" to="/my-learning">
          My Learning <ArrowRight />
        </Link>
      </div>
    );
  return (
    <section className="claimList">
      <h2>Ready to claim</h2>
      {pending.map((course) => (
        <div className="claimRow" key={course.courseId}>
          <h3>{course.title}</h3>
          <Claim id={course.courseId} />
        </div>
      ))}
    </section>
  );
}
function Viewer({ item }: { item: Issued }) {
  const active = useRef<AbortController | null>(null);
  const [busy, wait] = useState(false);
  const [notice, say] = useState("");
  const [error, fail] = useState("");
  useEffect(() => () => active.current?.abort(), []);
  const path = "/verify/" + item.verificationCode;
  const link = window.location.origin + path;
  async function save() {
    if (active.current) return;
    const controller = new AbortController();
    active.current = controller;
    wait(true);
    fail("");
    say("");
    try {
      await download(item, controller.signal);
    } catch (e) {
      if (!controller.signal.aborted) fail(message(e));
    } finally {
      active.current = null;
      if (!controller.signal.aborted) wait(false);
    }
  }
  async function copy() {
    try {
      await navigator.clipboard.writeText(link);
      say("Verification link copied.");
    } catch {
      say("Copy this link manually: " + link);
    }
  }
  return (
    <>
      <Link className="action" to="/certificates">
        <ArrowLeft /> My Certificates
      </Link>
      <div className="certView">
        <div>
          <div className="eyebrow">Your certificate</div>
          <h1>{item.courseTitle}</h1>
          {item.status === "VALID" ? (
            <>
              <p>
                Share the verification link to let others confirm your name,
                course and dates.
              </p>
              <button className="btn" disabled={busy} onClick={save}>
                <Download />
                {busy ? "Downloading…" : "Download PDF"}
              </button>
              <button className="action mt-6" onClick={copy}>
                <Copy /> Copy verification link
              </button>
              <div role="status">{notice}</div>
              {error && <div role="alert">{error}</div>}
            </>
          ) : (
            <p role="alert">
              This certificate has been revoked. It cannot be downloaded.
            </p>
          )}
          <Link className="action mt-6" to={path}>
            Check public status <ArrowUpRight />
          </Link>
        </div>
        {item.status === "VALID" ? (
          <Document item={item} code={item.verificationCode} />
        ) : (
          <div className="certNotice">
            <ShieldX size={54} />
            Revoked
          </div>
        )}
      </div>
    </>
  );
}
function Collection({ code }: { code?: string }) {
  const resource = useResource(certificates);
  const reduce = useReducedMotion();
  if (!resource.data) return <Feedback {...resource} />;
  const items = resource.data;
  if (code) {
    const item = items.find((c) => c.verificationCode === code);
    return item ? (
      <Viewer item={item} />
    ) : (
      <div role="alert">
        This certificate isn’t in your collection.{" "}
        <Link className="underline" to="/certificates">
          My Certificates
        </Link>
      </div>
    );
  }
  return (
    <>
      <div className="certHero">
        <div>
          <div className="eyebrow">Student library / Achievements</div>
          <h1>
            My Certificates<span>.</span>
          </h1>
          <Link className="action" to="/verify">
            Verify a certificate <ArrowUpRight />
          </Link>
        </div>
        <Seal />
      </div>
      <Eligible items={items} />
      {items.length > 0 && (
        <section>
          <h2>Issued certificates</h2>
          <div className="certGrid">
            {items.map((item, i) => (
              <motion.div
                key={item.verificationCode}
                initial={reduce ? false : { opacity: 0, y: 12 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{
                  duration: 0.36,
                  delay: reduce ? 0 : Math.min(i, 4) * 0.06,
                }}
              >
                <Link
                  className="certCard"
                  to={"/certificates/" + item.verificationCode}
                >
                  <div className="eyebrow">
                    {item.status === "VALID" ? (
                      <>
                        <ShieldCheck /> Valid
                      </>
                    ) : (
                      <>
                        <ShieldX /> Revoked
                      </>
                    )}
                  </div>
                  <h3>{item.courseTitle}</h3>
                  <p>Issued {date(item.issuedAt)}</p>
                  <span className="action">
                    View certificate <ArrowRight />
                  </span>
                </Link>
              </motion.div>
            ))}
          </div>
        </section>
      )}
    </>
  );
}
function PublicResult({ code }: { code: string }) {
  const [loader] = useState(
    () => (signal: AbortSignal) => verify(code, signal),
  );
  const resource = useResource(loader);
  const item = resource.data;
  if (!item) return <Feedback {...resource} />;
  if (item.status !== "VALID")
    return (
      <div className="certNotice" role="alert">
        <ShieldX size={44} />
        <h2>
          {item.status === "REVOKED"
            ? "Certificate revoked"
            : "Certificate not found"}
        </h2>
        <p>
          {item.status === "REVOKED"
            ? "This credential is no longer valid."
            : "Check the verification code and try again."}
        </p>
      </div>
    );
  return (
    <section className="verifiedCert">
      <h2 role="status">
        <ShieldCheck /> Valid certificate
      </h2>
      <Document item={item} code={code} />
    </section>
  );
}
function Verify({ code }: { code?: string }) {
  const [value, set] = useState(code ?? "");
  const [error, fail] = useState(false);
  const [version, refresh] = useState(0);
  const navigate = useNavigate();
  return (
    <>
      <div className="certHero">
        <div>
          <div className="eyebrow">Public verification</div>
          <h1>
            Verify a certificate<span>.</span>
          </h1>
          <p>
            Enter the code printed on the certificate or paste its verification
            link.
          </p>
        </div>
        <ShieldCheck className="verifyIcon" />
      </div>
      <form
        className="certForm"
        onSubmit={(e) => {
          e.preventDefault();
          const next = extractCode(value);
          if (!next) {
            fail(true);
            return;
          }
          fail(false);
          if (next === code) {
            set(next);
            refresh((v) => v + 1);
          } else navigate("/verify/" + next);
        }}
      >
        <label htmlFor="certificateCode">Verification code or link</label>
        <div>
          <input
            id="certificateCode"
            value={value}
            onChange={(e) => {
              set(e.target.value);
              fail(false);
            }}
            placeholder="Paste code or link"
            autoComplete="off"
            maxLength={512}
            aria-invalid={error}
          />
          <button className="btn">
            Verify <ArrowRight />
          </button>
        </div>
        {error && (
          <div role="alert">
            Enter a full certificate code or verification link.
          </div>
        )}
      </form>
      {code && !error && value === code && (
        <PublicResult key={version} code={code} />
      )}
    </>
  );
}
export default function Certificates({
  publicView = false,
}: {
  publicView?: boolean;
}) {
  const { code } = useParams();
  const { pathname, state } = useLocation();
  const session = useSession();
  const reduced = useReducedMotion();
  if (!publicView && !session)
    return (
      <Navigate
        replace
        state={state}
        to={"/login?learning=" + encodeURIComponent(pathname)}
      />
    );
  return (
    <div className="landing credentials" id="top">
      <PublicHeader />
      <motion.main
        className="wrap"
        key={pathname + (session?.email ?? "")}
        initial={reduced ? false : { opacity: 0, y: 14 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.4 }}
      >
        {publicView ? (
          <Verify code={code?.toLowerCase()} />
        ) : session?.role === "ADMIN" ? (
          <p role="alert">
            Sign in with a student account to view your certificates.
          </p>
        ) : (
          <Collection code={code?.toLowerCase()} />
        )}
      </motion.main>
      <PublicFooter />
    </div>
  );
}
