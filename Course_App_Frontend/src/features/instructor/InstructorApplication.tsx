import { useEffect, useRef, useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  Clock3,
  PenLine,
  BookOpen,
  Users,
  Lightbulb,
} from "lucide-react";
import { PublicHeader, PublicFooter } from "../../shared/layout/PublicLayout";
import TeachingArt from "./TeachingArt";
import "./instructor.css";
import { useSession } from "../../shared/session";
import {
  applications,
  readApplications,
  submitApplication,
  useInstructorData,
} from "./instructorApi";
import { Feedback, Pager } from "./InstructorControls";

const prompts = [
  {
    Icon: BookOpen,
    title: "What would you teach?",
    text: "Choose a skill you use often and name one thing a learner could make with it.",
  },
  {
    Icon: Users,
    title: "Who would you help?",
    text: "Think of a person starting out. What do they already know, and where might they get stuck?",
  },
  {
    Icon: Lightbulb,
    title: "Why does it matter to you?",
    text: "Share a moment when learning this skill changed how you worked or solved a problem.",
  },
];
const intro = "/become-instructor",
  apply = "/instructor/apply",
  status = "/instructor/application-status";
function Start() {
  const session = useSession();
  return (
    <>
      <section className="teachHero wrap">
        <div>
          <div className="eyebrow">Teach on Learnspace</div>
          <h1>
            What could
            <br />
            you <em>teach?</em>
          </h1>
          <p>
            Turn the skill your friends ask you about into a course. Start by
            telling us what you’d love to share.
          </p>
          <div className="teachActions">
            {session?.role === "INSTRUCTOR" ? (
              <Link className="btn" to="/instructor/dashboard">
                Instructor dashboard <ArrowRight />
              </Link>
            ) : session?.role === "ADMIN" ? (
              <p>Applications are for student accounts.</p>
            ) : (
              <Link className="btn" to={apply}>
                {session ? "Start application" : "Sign in to apply"}{" "}
                <ArrowRight />
              </Link>
            )}
            {session?.role !== "ADMIN" && (
              <Link to={status}>Application status</Link>
            )}
          </div>
        </div>
        <TeachingArt />
      </section>
      <section className="teachGuide">
        <div className="wrap">
          <h2>Start with three questions.</h2>
          <div className="teachPrompts">
            {prompts.map(({ Icon, title, text }) => (
              <div key={title}>
                <Icon aria-hidden="true" />
                <h3>{title}</h3>
                <p>{text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>
    </>
  );
}

function Draft() {
  const [draft, write] = useState("");
  const [review, setReview] = useState(false);
  const [error, fail] = useState("");
  const [busy, wait] = useState(false);
  const field = useRef<HTMLTextAreaElement>(null);
  const heading = useRef<HTMLHeadingElement>(null);
  const request = useRef<AbortController | null>(null);
  const navigate = useNavigate();
  useEffect(() => () => request.current?.abort(), []);
  useEffect(() => heading.current?.focus({ preventScroll: true }), [review]);
  async function send() {
    if (request.current) return;
    const controller = new AbortController();
    request.current = controller;
    wait(true);
    fail("");
    try {
      const result = await submitApplication(draft.trim(), controller.signal);
      if (controller.signal.aborted) return;
      if (result === "forbidden") fail("Only student accounts can apply.");
      else navigate(status, { replace: true, state: { result } });
    } catch {
      if (!controller.signal.aborted)
        fail(
          "Submission could not be confirmed. Check your application status before trying again.",
        );
    } finally {
      request.current = null;
      if (!controller.signal.aborted) wait(false);
    }
  }
  return (
    <>
      <h1 ref={heading} tabIndex={-1}>
        {review ? "Review your draft" : "Why teach here?"}
        <em>.</em>
      </h1>
      {review ? (
        <>
          <p>
            Check your answer before sending it to the Learnspace review team.
            You can’t edit a pending application.
          </p>
          <div className="teachDraft">
            <h2>Teaching motivation</h2>
            <p>{draft.trim()}</p>
          </div>
          {error && (
            <p role="alert">
              {error}{" "}
              <Link className="underline" to={status}>
                Check status
              </Link>
            </p>
          )}
          <div className="teachActions">
            <button
              disabled={busy}
              onClick={() => {
                fail("");
                setReview(false);
              }}
            >
              <PenLine size={18} /> Edit answer
            </button>
            <button disabled={busy} className="btn" onClick={send}>
              {busy ? "Submitting…" : "Submit application"} <ArrowRight />
            </button>
          </div>
        </>
      ) : (
        <>
          <p>
            Describe what you want to teach, who it’s for, and why you’d like to
            be their instructor.
          </p>
          <form
            noValidate
            onSubmit={(e) => {
              e.preventDefault();
              if (!draft.trim()) {
                fail("Enter your teaching motivation to continue.");
                field.current?.focus();
                return;
              }
              setReview(true);
              window.scrollTo(0, 0);
            }}
          >
            <label htmlFor="motivation">Teaching motivation</label>
            <textarea
              id="motivation"
              name="motivation"
              ref={field}
              required
              maxLength={2000}
              value={draft}
              onChange={(e) => {
                write(e.target.value);
                fail("");
              }}
              aria-invalid={!!error}
              aria-describedby="draftError draftCount"
              placeholder="I’d like to teach beginners how to…"
              rows={8}
            />
            <div className="teachCounter">
              <span role="alert" id="draftError">
                {error}
              </span>
              <span id="draftCount">{draft.length} / 2000</span>
            </div>
            <button className="btn">
              Review application <ArrowRight />
            </button>
          </form>
          <small>Leaving this page clears your unsent draft.</small>
        </>
      )}
    </>
  );
}
const labels = {
  PENDING: "Awaiting review",
  APPROVED: "Approved",
  REJECTED: "Not approved",
};
const date = (value: string) =>
  new Date(value).toLocaleDateString(undefined, {
    year: "numeric",
    month: "short",
    day: "numeric",
  });
function Records({ editing, role }: { editing: boolean; role: string }) {
  const [page, change] = useState(0);
  const { state } = useLocation();
  const response = useInstructorData(
    applications,
    readApplications,
    "page=" + page + "&size=6",
  );
  if (!response.data) return <Feedback {...response} />;
  const [latest, ...previous] = response.data.items;
  if (editing) {
    if (role !== "STUDENT")
      return <Navigate to="/instructor/dashboard" replace />;
    if (latest && latest.status !== "REJECTED")
      return <Navigate replace to={status} />;
    return <Draft />;
  }
  const current = page === 0 ? latest : undefined;
  const rows = page === 0 ? previous : response.data.items;
  const Icon =
    current?.status === "PENDING"
      ? Clock3
      : current?.status === "APPROVED"
        ? CheckCircle2
        : PenLine;
  return (
    <>
      <h1>
        Application status<em>.</em>
      </h1>
      {current && (
        <div
          className={
            "outcome " +
            (current.status === "PENDING"
              ? "state0"
              : current.status === "APPROVED"
                ? "state1"
                : "state2")
          }
        >
          <Icon size={36} />
          <h2>{labels[current.status]}</h2>
          <p>
            {state?.result === "sent"
              ? "Application submitted"
              : state?.result === "pending"
                ? "An application is already pending"
                : "Submitted"}{" "}
            · {date(current.submittedAt)}
          </p>
          {current.reviewedAt && <p>Reviewed {date(current.reviewedAt)}</p>}
          {current.feedback && (
            <p className="whitespace-pre-wrap">
              <b>Reviewer feedback</b>
              <br />
              {current.feedback}
            </p>
          )}
          <details>
            <summary>View application</summary>
            <p className="whitespace-pre-wrap">{current.motivation}</p>
          </details>
        </div>
      )}
      {!response.data.total && <p>No applications yet.</p>}
      <div className="teachActions">
        {role === "INSTRUCTOR" ? (
          <Link className="btn" to="/instructor/dashboard">
            Instructor dashboard <ArrowRight />
          </Link>
        ) : page === 0 && (!current || current.status === "REJECTED") ? (
          <Link className="btn" to={apply}>
            {current ? "Apply again" : "Start application"} <ArrowRight />
          </Link>
        ) : current?.status === "APPROVED" ? (
          <p>Sign in again to access your dashboard.</p>
        ) : null}
        <button onClick={response.reload}>Refresh status</button>
      </div>
      {rows.length > 0 && (
        <div className="pastApplications">
          <h2>Earlier applications</h2>
          {rows.map((row) => (
            <details key={row.id}>
              <summary>
                {date(row.submittedAt)} · {labels[row.status]}
              </summary>
              <p>{row.motivation}</p>
              {row.feedback && <p>Feedback: {row.feedback}</p>}
            </details>
          ))}
        </div>
      )}
      <Pager {...response.data} change={change} />
    </>
  );
}
export default function InstructorApplication() {
  const { pathname, state } = useLocation();
  const session = useSession();
  const reduced = useReducedMotion();
  const route = pathname.replace(/\/$/, "");
  if (!session && route !== intro)
    return (
      <Navigate
        replace
        state={state}
        to={"/login?learning=" + encodeURIComponent(route)}
      />
    );
  return (
    <div className="landing teaching" id="top">
      <PublicHeader />
      <motion.main
        key={route + session?.email}
        initial={reduced ? false : { opacity: 0, y: 14 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.38 }}
      >
        {route === intro ? (
          <Start />
        ) : (
          <div className="wrap teachBody">
            <Link className="action" to={intro}>
              <ArrowLeft /> Become an instructor
            </Link>
            <div className="teachSplit">
              <section>
                <div className="eyebrow">Instructor application</div>
                {session?.role === "ADMIN" ? (
                  <p>Applications are for students.</p>
                ) : (
                  <Records editing={route === apply} role={session!.role} />
                )}
              </section>
              <div className="teachTip">
                {route === status ? (
                  <>
                    <TeachingArt />
                    <h2>Keep learning.</h2>
                    <Link className="action mt-5" to="/courses">
                      Explore courses <ArrowRight />
                    </Link>
                  </>
                ) : (
                  <>
                    <Lightbulb size={36} />
                    <h2>Make it specific.</h2>
                    <p>Describe your first lesson through a learner’s eyes.</p>
                    <blockquote>
                      “By the end of my first photography lesson, you’ll know
                      how to use window light to take a portrait with your
                      phone.”
                    </blockquote>
                    <div className="eyebrow">Example opening</div>
                  </>
                )}
              </div>
            </div>
          </div>
        )}
      </motion.main>
      <PublicFooter />
    </div>
  );
}
