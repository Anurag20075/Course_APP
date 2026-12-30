import { useRef, useState } from "react";
import { Link } from "react-router-dom";
import { AnimatePresence, motion, useReducedMotion } from "motion/react";
import {
  ArrowRight,
  ArrowDown,
  ArrowUpRight,
  BookOpen,
  Layers,
  ChevronDown,
  CheckCircle2,
  LoaderCircle,
  LockKeyhole,
  PlayCircle,
} from "lucide-react";
import { Jacket } from "./LibraryArt";
import type { Course } from "./courses";
import { useSession } from "../../shared/session";
import { useMembership, usePreview, type Section } from "../learning/learning";
import "./details.css";

function count(n: number, label: string) {
  return n + " " + label + (n === 1 ? "" : "s");
}
function Chapter({
  section,
  index,
  start,
  member,
}: {
  section: Section;
  index: number;
  start: boolean;
  member: boolean;
}) {
  const [open, toggle] = useState(start);
  const reduced = useReducedMotion();
  const panel = "module-" + section.id;
  return (
    <div className="chapterRow">
      <h3>
        <button
          aria-expanded={open}
          aria-controls={panel}
          onClick={() => toggle(!open)}
        >
          <span className="chapterNo">
            {String(index + 1).padStart(2, "0")}
          </span>
          <span>
            {section.title}
            <span className="lessonCount">
              {count(section.lessons.length, "lesson")}
            </span>
          </span>
          <ChevronDown />
        </button>
      </h3>
      <div id={panel} aria-hidden={!open} inert={!open}>
        <AnimatePresence initial={false}>
          {open && (
            <motion.ol
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: "auto", opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              transition={{ duration: reduced ? 0 : 0.24 }}
            >
              {section.lessons.length === 0 && (
                <li>No lessons published yet.</li>
              )}
              {section.lessons.map((lesson) => (
                <li key={lesson.id}>
                  {lesson.completed ? (
                    <CheckCircle2 aria-label="Completed" />
                  ) : member ? (
                    <PlayCircle aria-hidden="true" />
                  ) : (
                    <LockKeyhole aria-label="Enrollment required" />
                  )}
                  <div>
                    {lesson.title}
                    {lesson.description && <p>{lesson.description}</p>}
                    {lesson.videoId && (
                      <a
                        target="_blank"
                        rel="noreferrer"
                        href={
                          "https://www.youtube.com/watch?v=" + lesson.videoId
                        }
                      >
                        Watch on YouTube <ArrowUpRight size={17} />
                      </a>
                    )}
                  </div>
                </li>
              ))}
            </motion.ol>
          )}
        </AnimatePresence>
      </div>
    </div>
  );
}
export default function CourseDetails({ course }: { course: Course }) {
  const session = useSession();
  return (
    <Overview
      key={JSON.stringify([course.id, session?.email, session?.role])}
      course={course}
      role={session?.role ?? ""}
    />
  );
}
function Overview({ course, role }: { course: Course; role: string }) {
  const { modules, reload } = usePreview(course.id);
  const {
    access,
    busy,
    notice,
    change,
    reload: check,
  } = useMembership(course.id, role);
  const dialog = useRef<HTMLDialogElement>(null);
  const member = access.kind === "member" ? access : null;
  const contents = member?.sections ?? modules;
  const lessons =
    contents?.reduce((total, m) => total + m.lessons.length, 0) ?? 0;
  const progress = member?.enrollment.progress;
  const next = member?.next;
  const initial = Math.max(
    0,
    contents?.findIndex((m) => m.lessons.some((l) => l.id === next)) ?? 0,
  );
  const reduced = useReducedMotion();
  return (
    <div className="detailsPage">
      <section className="spot">
        <div className="wrap">
          <motion.div
            initial={reduced ? false : { opacity: 0, y: 15 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45 }}
          >
            <div className="eyebrow">
              Course overview / {String(course.id).padStart(3, "0")}
            </div>
            <h1>{course.title}</h1>
            {course.instructor && (
              <a className="byline" href="#instructor">
                <span>{course.instructor.slice(0, 1).toUpperCase()}</span>By{" "}
                {course.instructor}
              </a>
            )}
            {contents && (
              <div className="totals">
                <span>
                  <Layers />
                  {count(contents.length, "module")}
                </span>
                <span>
                  <BookOpen />
                  {count(lessons, "lesson")}
                </span>
              </div>
            )}
            <div className="enrollActions" aria-busy={busy}>
              {!role ? (
                <Link className="btn" to={"/login?course=" + course.id}>
                  Sign in to enroll <ArrowRight />
                </Link>
              ) : busy || access.kind === "pending" ? (
                <span role="status">
                  <LoaderCircle className="motion-safe:animate-spin" />
                  {busy ? "Updating enrollment…" : "Checking enrollment…"}
                </span>
              ) : access.kind === "error" ? (
                <div role="alert">
                  We couldn’t confirm your enrollment.{" "}
                  <button className="underline" onClick={check}>
                    Check again
                  </button>
                </div>
              ) : access.kind === "available" ? (
                <button className="btn" onClick={() => change()}>
                  Enroll now <ArrowRight />
                </button>
              ) : member ? (
                <span>
                  <CheckCircle2 />
                  {member.enrollment.status === "COMPLETED"
                    ? "Course completed"
                    : "Enrolled"}
                </span>
              ) : (
                <span>New enrollments require a student account.</span>
              )}
              {member && lessons > 0 && (
                <Link className="btn" to={"/my-learning/" + course.id}>
                  {member.enrollment.status === "COMPLETED"
                    ? "Review course"
                    : member.enrollment.progress.completedLessons
                      ? "Resume course"
                      : "Start course"}
                  <ArrowRight />
                </Link>
              )}
              <a href="#curriculum">
                {member ? "Your lessons" : "View curriculum"}
                <ArrowDown size={19} />
              </a>
            </div>
            <div role="status" className="mt-4">
              {notice}
            </div>
          </motion.div>
          <div className="book">
            <Jacket course={course} />
          </div>
        </div>
      </section>
      <div className="wrap detailBody">
        <div>
          {course.description && (
            <section className="about">
              <h2>About this course</h2>
              <p>{course.description}</p>
            </section>
          )}
          <section id="curriculum">
            <div className="eyebrow">Course outline</div>
            <h2>Curriculum</h2>
            {progress && (
              <div className="learningProgress">
                <strong>{progress.percentage}% complete</strong>
                {progress.completedLessons} of {progress.totalLessons} lessons
                <progress
                  max="100"
                  value={progress.percentage}
                  aria-label="Course progress"
                />
              </div>
            )}
            <div className="chapters" key={member ? "learning" : "preview"}>
              {contents === undefined ? (
                <p role="status">Loading curriculum…</p>
              ) : contents === null ? (
                <p role="alert">
                  Curriculum unavailable.{" "}
                  <button onClick={reload} className="underline">
                    Try again
                  </button>
                </p>
              ) : !contents.length ? (
                <p>No modules have been published yet.</p>
              ) : (
                contents.map((section, i) => (
                  <Chapter
                    key={section.id}
                    section={section}
                    index={i}
                    member={!!member}
                    start={i === initial}
                  />
                ))
              )}
            </div>
            {member?.enrollment.status === "ACTIVE" && (
              <button
                className="underline mt-8"
                disabled={busy}
                onClick={() => dialog.current?.showModal()}
              >
                Cancel enrollment
              </button>
            )}
          </section>
        </div>
        {course.instructor && (
          <section id="instructor">
            <div className="eyebrow">Your instructor</div>
            <div className="portrait" aria-hidden="true">
              <span>{course.instructor.slice(0, 1).toUpperCase()}</span>
              <b>✳</b>
            </div>
            <h2>{course.instructor}</h2>
            <Link
              className="action"
              to={"/courses?query=" + encodeURIComponent(course.instructor)}
            >
              Search courses by name <ArrowRight />
            </Link>
          </section>
        )}
      </div>
      <dialog ref={dialog} aria-labelledby="cancelTitle">
        <h3 id="cancelTitle">Cancel enrollment?</h3>
        <p>
          You’ll lose access to the lessons in {course.title} until you enroll
          again.
        </p>
        <button className="btn" onClick={() => dialog.current?.close()}>
          Keep learning
        </button>
        <button
          className="block mt-5 underline"
          onClick={() => {
            dialog.current?.close();
            change(true);
          }}
        >
          Confirm cancellation
        </button>
      </dialog>
    </div>
  );
}
