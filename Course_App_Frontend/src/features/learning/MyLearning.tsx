import VideoPlayer from "./VideoPlayer";
import { useEffect, useRef, useState } from "react";
import {
  Link,
  Navigate,
  useNavigate,
  useLocation,
  useParams,
} from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowLeft,
  ArrowRight,
  ArrowUpRight,
  CheckCircle2,
  Circle,
  LoaderCircle,
  ChevronDown,
  PanelRight,
} from "lucide-react";
import { PublicHeader, PublicFooter } from "../../shared/layout/PublicLayout";
import { Jacket, LibraryArt } from "../courses/LibraryArt";
import { apiFetch, useSession } from "../../shared/session";
import { useMembership, parseEnrollment, type Enrollment } from "./learning";
import "./dashboard.css";

function Loading() {
  return (
    <div role="status" className="wrap feedback action">
      <LoaderCircle className="motion-safe:animate-spin" />
      Loading your learning…
    </div>
  );
}
function Unavailable({ retry }: { retry?: () => void }) {
  return (
    <div role="alert" className="wrap feedback">
      {retry ? (
        <>
          <p>We couldn’t load your learning.</p>
          <button className="btn" onClick={retry}>
            Try again
          </button>
        </>
      ) : (
        <>
          <p>This learning content isn’t available to your account.</p>
          <Link className="btn" to="/courses">
            Explore courses <ArrowRight />
          </Link>
        </>
      )}
    </div>
  );
}
function Meter({ course }: { course: Enrollment }) {
  const { completedLessons, totalLessons, percentage } = course.progress;
  const reduced = useReducedMotion();
  return (
    <div className="studyMeter">
      <div>
        <span>
          {totalLessons
            ? completedLessons + " of " + totalLessons + " lessons"
            : "No lessons yet"}
        </span>
        <b>{percentage}%</b>
      </div>
      <div
        role="progressbar"
        aria-label={course.title + " progress"}
        aria-valuenow={percentage}
      >
        <motion.div
          initial={reduced ? false : { scaleX: 0 }}
          animate={{ scaleX: percentage / 100 }}
          transition={{ duration: 0.5 }}
        />
      </div>
    </div>
  );
}
function Cover({ course }: { course: Enrollment }) {
  return (
    <Jacket
      course={{ id: course.courseId, title: course.title, description: "" }}
    />
  );
}
function action(course: Enrollment) {
  return course.status === "COMPLETED"
    ? "Review course"
    : !course.progress.totalLessons
      ? "Course details"
      : course.progress.completedLessons
        ? "Resume course"
        : "Start course";
}
function destination(course: Enrollment) {
  return (
    (course.progress.totalLessons ? "/my-learning/" : "/courses/") +
    course.courseId
  );
}
function Dashboard() {
  const [items, set] = useState<Enrollment[] | null>();
  const [version, retry] = useState(0);
  const [denied, restrict] = useState(false);
  const [filter, select] = useState("All");
  const reduced = useReducedMotion();
  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const res = await apiFetch("/my-learning", {
          signal: AbortSignal.any([
            controller.signal,
            AbortSignal.timeout(15000),
          ]),
        });
        if (controller.signal.aborted) return;
        if (res.status === 403) {
          restrict(true);
          return;
        }
        if (!res.ok) throw Error();
        const data = await res.json();
        if (!Array.isArray(data)) throw Error();
        if (!controller.signal.aborted) set(data.map(parseEnrollment));
      } catch {
        if (!controller.signal.aborted) set(null);
      }
    }
    load();
    return () => controller.abort();
  }, [version]);
  if (denied) return <Unavailable />;
  if (items === undefined) return <Loading />;
  if (!items)
    return (
      <Unavailable
        retry={() => {
          set(undefined);
          retry((n) => n + 1);
        }}
      />
    );
  const active = items.filter((c) => c.status === "ACTIVE");
  const focus =
    active.find(
      (c) =>
        c.progress.completedLessons > 0 &&
        c.progress.completedLessons < c.progress.totalLessons,
    ) ?? active.find((c) => c.progress.totalLessons);
  const done = items.filter((c) => c.status === "COMPLETED");
  const groups: Record<string, Enrollment[]> = {
    All: items,
    "In progress": active.filter((c) => c.progress.completedLessons),
    "Not started": active.filter((c) => !c.progress.completedLessons),
    Completed: done,
  };
  return (
    <div className="wrap studyHome">
      <div className="studyTitle">
        <div>
          <div className="eyebrow">Student library</div>
          <h1>
            My Learning<span>.</span>
          </h1>
        </div>
        <Link className="action" to="/certificates">
          My Certificates <ArrowUpRight />
        </Link>
        <Link className="action" to="/courses">
          Explore courses <ArrowUpRight />
        </Link>
      </div>
      {focus ? (
        <motion.section
          className="studyFeature"
          initial={reduced ? false : { opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.42 }}
        >
          <div>
            <div className="eyebrow">
              {focus.progress.completedLessons ? "Keep going" : "Start here"}
            </div>
            <h2>{focus.title}</h2>
            <p>By {focus.instructor}</p>
            <Meter course={focus} />
            <Link className="btn" to={destination(focus)}>
              {action(focus)} <ArrowRight />
            </Link>
          </div>
          <div className="studyBook">
            <Cover course={focus} />
          </div>
        </motion.section>
      ) : !items.length ? (
        <section className="studyFeature emptyShelf">
          <div>
            <h2>What will you learn first?</h2>
            <p>Enroll in a course to see your lessons and progress here.</p>
            <Link className="btn" to="/courses">
              Browse courses <ArrowRight />
            </Link>
          </div>
          <LibraryArt />
        </section>
      ) : null}
      {items.length > 0 && (
        <section>
          <div className="studyTitle">
            <h2>Your courses</h2>
            <span>
              {done.length} of {items.length} completed
            </span>
          </div>
          <div
            className="studyFilters"
            role="group"
            aria-label="Filter courses"
          >
            {Object.entries(groups).map(([label, rows]) => (
              <button
                key={label}
                aria-pressed={label === filter}
                onClick={() => select(label)}
              >
                {label} <span>{rows.length}</span>
              </button>
            ))}
          </div>
          {!groups[filter].length && (
            <p role="status">No courses in this view yet.</p>
          )}
          <div className="studyGrid">
            {groups[filter].map((course, i) => (
              <motion.article
                layout={reduced ? false : "position"}
                key={course.courseId}
                initial={reduced ? false : { opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{
                  delay: reduced ? 0 : Math.min(i, 4) * 0.05,
                  duration: 0.3,
                }}
              >
                <div className="miniCover">
                  <Cover course={course} />
                </div>
                <div className="studyInfo">
                  <div className="eyebrow">
                    {course.status === "COMPLETED"
                      ? "Completed"
                      : course.progress.completedLessons
                        ? "In progress"
                        : "Not started"}
                  </div>
                  <h3>
                    <Link to={"/courses/" + course.courseId}>
                      {course.title}
                    </Link>
                  </h3>
                  <p>By {course.instructor}</p>
                  <Meter course={course} />
                  {course.status === "COMPLETED" && (
                    <Link className="action" to="/certificates">
                      My Certificates <ArrowRight />
                    </Link>
                  )}
                  <Link className="action" to={destination(course)}>
                    {action(course)} <ArrowRight />
                  </Link>
                  <Link
                    className="action"
                    to={"/my-learning/" + course.courseId + "/quizzes"}
                  >
                    Course quizzes <ArrowRight />
                  </Link>
                </div>
              </motion.article>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}

function Classroom({ id, role }: { id: number; role: string }) {
  const { access, reload } = useMembership(id, role);
  const { lessonId: routeLesson } = useParams();
  const navigate = useNavigate();
  const [wide, setWide] = useState(false);
  const [collapsed, collapse] = useState<number[]>([]);
  const [busy, wait] = useState(false);
  const [message, say] = useState("");
  const operation = useRef<AbortController | null>(null);
  const heading = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    if (routeLesson) heading.current?.focus({ preventScroll: true });
  }, [routeLesson, access.kind]);
  const reduced = useReducedMotion();
  useEffect(() => () => operation.current?.abort(), []);
  if (access.kind === "pending") return <Loading />;
  if (access.kind !== "member")
    return <Unavailable retry={access.kind === "error" ? reload : undefined} />;
  const course = access.enrollment;
  const lessons = access.sections.flatMap((section) =>
    section.lessons.map((lesson) => ({ ...lesson, section })),
  );
  const target = lessons.find((l) => l.id === access.next) ?? lessons[0];
  const lesson = routeLesson
    ? lessons.find((l) => String(l.id) === routeLesson)
    : target;
  const path = (lessonId: number) => "/learn/" + id + "/" + lessonId;
  if (!routeLesson && target) return <Navigate replace to={path(target.id)} />;
  if (!lesson)
    return (
      <div className="wrap feedback">
        <h1>{course.title}</h1>
        <p>
          {target
            ? "This lesson is not in your curriculum."
            : "No lessons have been published yet."}
        </p>
        {target && (
          <Link className="btn" to={path(target.id)}>
            Return to course
          </Link>
        )}
      </div>
    );
  const index = lessons.indexOf(lesson);
  function choose(lessonId: number) {
    if (operation.current) return;
    say("");
    collapse([]);
    navigate(path(lessonId));
  }
  async function complete(lessonId: number) {
    if (operation.current) return;
    const controller = new AbortController();
    operation.current = controller;
    wait(true);
    say("");
    try {
      const response = await apiFetch(
        "/my-learning/" + id + "/lessons/" + lessonId + "/complete",
        {
          method: "PUT",
          signal: AbortSignal.any([
            controller.signal,
            AbortSignal.timeout(15000),
          ]),
        },
      );
      if (!response.ok) throw Error();
      const updated = parseEnrollment(await response.json());
      if (controller.signal.aborted) return;
      if (updated.courseId !== id) throw Error();
      say(
        updated.status === "COMPLETED"
          ? "Course completed!"
          : "Lesson completed. Progress saved.",
      );
      if (updated.status !== "COMPLETED")
        navigate("/my-learning/" + id, { replace: true });
      collapse([]);
      reload();
    } catch {
      if (!controller.signal.aborted)
        say(
          "We couldn’t confirm your progress. Try marking the lesson complete again.",
        );
    } finally {
      operation.current = null;
      if (!controller.signal.aborted) wait(false);
    }
  }
  return (
    <div className={"wrap lessonPage" + (wide ? " focusMode" : "")}>
      <div className="classTitle">
        <div>
          <div className="eyebrow">Classroom</div>
          <h1>{course.title}</h1>
        </div>
        <button
          className="action"
          aria-pressed={wide}
          onClick={() => setWide(!wide)}
        >
          <PanelRight size={19} />
          {wide ? "Show curriculum" : "Focus mode"}
        </button>
      </div>
      <div className="lessonLayout">
        <section className="lessonPanel">
          <VideoPlayer
            key={lesson.id}
            title={lesson.title}
            videoId={lesson.videoId}
            index={index}
          />
          <div className="eyebrow">
            {lesson.section.title} · Lesson {index + 1} of {lessons.length}
          </div>
          <h2 ref={heading} tabIndex={-1}>
            {lesson.title}
          </h2>
          <div role="status">{message}</div>
          {course.status === "COMPLETED" && (
            <Link className="action mt-6" to="/certificates">
              My Certificates <ArrowRight />
            </Link>
          )}
          <div className="transport">
            <button
              className="action"
              disabled={busy || index === 0}
              onClick={() => choose(lessons[index - 1].id)}
            >
              <ArrowLeft />
              Previous
            </button>
            {lesson.completed ? (
              <span className="action">
                <CheckCircle2 />
                Completed
              </span>
            ) : (
              course.status === "ACTIVE" && (
                <button
                  className="btn"
                  disabled={busy}
                  onClick={() => complete(lesson.id)}
                >
                  {busy ? (
                    <LoaderCircle className="motion-safe:animate-spin" />
                  ) : (
                    <CheckCircle2 />
                  )}
                  {busy ? "Saving…" : "Mark complete"}
                </button>
              )
            )}
            <button
              className="action"
              disabled={busy || index === lessons.length - 1}
              onClick={() => choose(lessons[index + 1].id)}
            >
              Next
              <ArrowRight />
            </button>
          </div>
          {lesson.description && (
            <motion.p
              key={lesson.id}
              initial={reduced ? false : { opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              className="whitespace-pre-line"
            >
              {lesson.description}
            </motion.p>
          )}
          <Link className="btn mt-6" to={"/my-learning/" + id + "/quizzes"}>
            Course quizzes <ArrowRight />
          </Link>
          <Link className="action mt-6" to={"/courses/" + id}>
            Course details <ArrowRight />
          </Link>
        </section>
        <section className="lessonPicker" hidden={wide}>
          <div className="outlineHead">
            <h2>Curriculum</h2>
            <Meter course={course} />
          </div>
          {access.sections.map((section, i) => {
            const open = !collapsed.includes(section.id);
            return (
              <div key={section.id}>
                <h3>
                  <button
                    aria-expanded={open}
                    aria-controls={"unit" + section.id}
                    onClick={() =>
                      collapse(
                        open
                          ? [...collapsed, section.id]
                          : collapsed.filter((n) => n !== section.id),
                      )
                    }
                  >
                    <span>
                      {String(i + 1).padStart(2, "0")} / {section.title}
                    </span>
                    <ChevronDown />
                  </button>
                </h3>
                <motion.div
                  id={"unit" + section.id}
                  initial={false}
                  animate={{ height: open ? "auto" : 0, opacity: open ? 1 : 0 }}
                  transition={{ duration: reduced ? 0 : 0.24 }}
                  inert={!open}
                  className="overflow-hidden"
                >
                  {!section.lessons.length && (
                    <p className="px-5">No lessons yet.</p>
                  )}
                  {section.lessons.map((l) => (
                    <button
                      key={l.id}
                      disabled={busy}
                      aria-current={l.id === lesson.id ? "step" : undefined}
                      onClick={() => choose(l.id)}
                    >
                      {l.completed ? (
                        <CheckCircle2 aria-label="Completed" />
                      ) : (
                        <Circle aria-label="Incomplete" />
                      )}
                      {l.title}
                    </button>
                  ))}
                </motion.div>
              </div>
            );
          })}
        </section>
      </div>
      {wide && <Meter course={course} />}
    </div>
  );
}
export default function MyLearning() {
  const session = useSession();
  const { courseId } = useParams();
  const { pathname, state } = useLocation();
  if (!session)
    return (
      <Navigate
        replace
        state={state}
        to={"/login?learning=" + encodeURIComponent(pathname)}
      />
    );
  return (
    <div className="landing study" id="top">
      <PublicHeader />
      <main key={session.email}>
        {courseId && (
          <div className="wrap pt-8">
            <Link className="action" to="/my-learning">
              <ArrowLeft /> My Learning
            </Link>
          </div>
        )}
        {!["STUDENT", "INSTRUCTOR"].includes(session.role) ? (
          <Unavailable />
        ) : courseId ? (
          /^[1-9]\d*$/.test(courseId) &&
          Number.isSafeInteger(Number(courseId)) ? (
            <Classroom
              key={courseId}
              id={Number(courseId)}
              role={session.role}
            />
          ) : (
            <Unavailable />
          )
        ) : (
          <Dashboard />
        )}
      </main>
      <PublicFooter />
    </div>
  );
}
