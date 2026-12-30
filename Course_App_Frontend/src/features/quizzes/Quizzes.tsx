import { Link, Navigate, useLocation, useParams } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowLeft,
  ArrowRight,
  ArrowUpRight,
  LoaderCircle,
} from "lucide-react";
import { PublicFooter, PublicHeader } from "../../shared/layout/PublicLayout";
import { Print } from "../../shared/components/Print";
import { useSession } from "../../shared/session";
import {
  readList,
  readHistory,
  readPaper,
  useQuizData,
  type Result,
} from "./quizApi";
import QuizAttempt from "./QuizAttempt";
import "./quiz.css";

function Feedback({ error, reload }: { error: string; reload: () => void }) {
  return error ? (
    <div role="alert">
      {error}{" "}
      <button onClick={reload} className="underline">
        Try again
      </button>
    </div>
  ) : (
    <div className="action" role="status">
      <LoaderCircle className="motion-safe:animate-spin" />
      Loading…
    </div>
  );
}
function List({ base }: { base: string }) {
  const response = useQuizData(base, readList);
  return (
    <>
      <div className="quizBanner">
        <div>
          <div className="eyebrow">Classroom / Practice</div>
          <h1>
            Course quizzes<span>.</span>
          </h1>
          <p>Choose a quiz to see its rules and your previous scores.</p>
        </div>
        <Print n={3} />
      </div>
      {!response.data ? (
        <Feedback {...response} />
      ) : !response.data.length ? (
        <p role="status">No quizzes have been published for this course yet.</p>
      ) : (
        response.data.map((item, i) => (
          <Link key={item.id} to={base + "/" + item.id} className="quizRow">
            <div>
              <div className="eyebrow">
                Quiz {String(i + 1).padStart(2, "0")}
              </div>
              <h2>{item.title}</h2>
            </div>
            <span>
              Pass mark {item.passPercentage}% · {item.maxAttempts}{" "}
              {item.maxAttempts === 1 ? "attempt" : "attempts"}
            </span>
            <ArrowUpRight />
          </Link>
        ))
      )}
    </>
  );
}
function History({
  rows,
  path,
  active,
}: {
  rows: Result[];
  path: string;
  active?: number;
}) {
  return (
    <section className="quizHistory">
      <h2>Attempt history</h2>
      {!rows.length && <p>No attempts submitted yet.</p>}
      {rows
        .slice()
        .reverse()
        .map((r) => (
          <Link
            key={r.attemptId}
            className="quizRow"
            aria-current={active === r.attemptId ? "page" : undefined}
            to={path + "/results/" + r.attemptId}
          >
            <div>
              Attempt {r.attemptNumber}
              <time dateTime={r.submittedAt}>
                {new Date(r.submittedAt).toLocaleDateString(undefined, {
                  year: "numeric",
                  month: "short",
                  day: "numeric",
                })}
              </time>
            </div>
            <span>
              {r.correct} / {r.total} correct
            </span>
            <b>
              {r.percentage}% · {r.passed ? "Passed" : "Not passed"}
            </b>
            <ArrowUpRight />
          </Link>
        ))}
    </section>
  );
}
function Instructions({ path, attempt }: { path: string; attempt: boolean }) {
  const response = useQuizData(path, readPaper);
  if (!response.data) return <Feedback {...response} />;
  const paper = response.data;
  const { quiz, questions, attemptsUsed } = paper;
  const remaining = Math.max(0, quiz.maxAttempts - attemptsUsed);
  if (attempt && remaining) return <QuizAttempt path={path} paper={paper} />;
  return (
    <>
      <div className="quizBanner">
        <div>
          <div className="eyebrow">Quiz instructions</div>
          <h1>{quiz.title}</h1>
          <div className="quizFacts">
            <span>
              <b>{questions.length}</b>{" "}
              {questions.length === 1 ? "question" : "questions"}
            </span>
            <span>
              <b>{quiz.passPercentage}%</b> pass mark
            </span>
            <span>
              <b>
                {remaining} / {quiz.maxAttempts}
              </b>{" "}
              attempts left
            </span>
          </div>
          {remaining ? (
            <Link className="btn" to={path + "/attempt"}>
              {attemptsUsed ? "Try again" : "Start quiz"} <ArrowRight />
            </Link>
          ) : (
            <p role="status">You’ve used all your attempts.</p>
          )}
        </div>
        <Print n={0} />
      </div>
      <div className="quizIntro">
        <section>
          <h2>Before you begin</h2>
          <ol>
            <li>Choose one answer for each question.</li>
            <li>Skip ahead or change an answer before you submit.</li>
            <li>Keep this page open. Leaving clears unsaved answers.</li>
            <li>Only submission counts as an attempt.</li>
          </ol>
        </section>
        <Attempts path={path} />
      </div>
    </>
  );
}
function Attempts({ path }: { path: string }) {
  const response = useQuizData(path + "/attempts", readHistory);
  return response.data ? (
    <History rows={response.data} path={path} />
  ) : (
    <Feedback {...response} />
  );
}
function Results({
  path,
  id,
  base,
}: {
  path: string;
  id: number;
  base: string;
}) {
  const history = useQuizData(path + "/attempts", readHistory);
  const list = useQuizData(base, readList);
  const reduce = useReducedMotion();
  if (!history.data) return <Feedback {...history} />;
  const result = history.data.find((r) => r.attemptId === id);
  const quiz = list.data?.find((q) => base + "/" + q.id === path);
  return (
    <>
      {!result ? (
        <p role="alert">This result isn’t in your attempt history.</p>
      ) : (
        <div className="quizBanner">
          <div>
            <div className="eyebrow">
              Quiz results / Attempt {result.attemptNumber}
            </div>
            <h1>{result.passed ? "You passed." : "Not passed."}</h1>
            {quiz && <p>{quiz.title}</p>}
            <p>
              {result.correct} of {result.total} correct
              {quiz && " · " + quiz.passPercentage + "% to pass"}
            </p>
            {quiz && (
              <Link className="btn" to={path}>
                Quiz instructions <ArrowRight />
              </Link>
            )}
            {list.error && <Feedback {...list} />}
          </div>
          <div className="scoreWheel">
            <svg viewBox="0 0 120 120" aria-hidden="true">
              <circle cx="60" cy="60" r="52" stroke="#456254" />
              <motion.circle
                cx="60"
                cy="60"
                r="52"
                stroke="var(--yellow)"
                initial={{ pathLength: reduce ? result.percentage / 100 : 0 }}
                animate={{ pathLength: result.percentage / 100 }}
                transition={{ duration: 0.65 }}
              />
            </svg>
            <b>{result.percentage}%</b>
          </div>
        </div>
      )}
      {quiz && (
        <div className="quizActions">
          <span>
            {history.data.length} of {quiz.maxAttempts} attempts used
          </span>
          {history.data.length < quiz.maxAttempts ? (
            <Link className="btn" to={path + "/attempt"}>
              Retake quiz <ArrowRight />
            </Link>
          ) : (
            <b>Attempt limit reached</b>
          )}
        </div>
      )}
      <History path={path} rows={history.data} active={id} />
    </>
  );
}
export default function Quizzes() {
  const session = useSession();
  const { courseId, quizId, attemptId } = useParams();
  const { pathname, state } = useLocation();
  const reduce = useReducedMotion();
  if (!session)
    return (
      <Navigate
        replace
        state={state}
        to={"/login?learning=" + encodeURIComponent(pathname)}
      />
    );
  const base = "/my-learning/" + courseId + "/quizzes";
  const path = base + "/" + quizId;
  const valid = [courseId, quizId, attemptId].every(
    (x) =>
      x === undefined ||
      (/^[1-9]\d*$/.test(x) && Number.isSafeInteger(Number(x))),
  );
  return (
    <div className="landing quizPage" id="top">
      <PublicHeader />
      <motion.main
        className="wrap"
        key={pathname + session.email}
        initial={reduce ? false : { opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.35 }}
      >
        <Link
          className="action quizBack"
          to={quizId ? base : "/my-learning/" + courseId}
        >
          <ArrowLeft /> {quizId ? "Course quizzes" : "Classroom"}
        </Link>
        {!valid || !["STUDENT", "INSTRUCTOR"].includes(session.role) ? (
          <p role="alert">These quizzes aren’t available.</p>
        ) : !quizId ? (
          <List base={base} />
        ) : attemptId ? (
          <Results path={path} base={base} id={Number(attemptId)} />
        ) : (
          <Instructions
            path={path}
            attempt={pathname.replace(/\/$/, "").endsWith("/attempt")}
          />
        )}
      </motion.main>
      <PublicFooter />
    </div>
  );
}
