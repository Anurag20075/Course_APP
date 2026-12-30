import { useEffect, useState } from "react";
import { Link, Navigate, useLocation } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowUpRight,
  BookOpen,
  Users,
  NotebookPen,
  Award,
  Search,
  RotateCw,
  ChevronDown,
} from "lucide-react";
import { useSession } from "../../shared/session";
import { PublicHeader, PublicFooter } from "../../shared/layout/PublicLayout";
import { Jacket } from "../courses/LibraryArt";
import { readStats, readCourses, useInstructorData } from "./instructorApi";
import { Feedback, Pager } from "./InstructorControls";
import TeachingArt from "./TeachingArt";
import "./instructor.css";
import "./dashboard.css";

function Overview() {
  const response = useInstructorData("/instructor/dashboard", readStats);
  const reduced = useReducedMotion();
  const s = response.data;
  if (!s) return <Feedback {...response} />;
  const cards = [
    {
      label: "Courses",
      value: s.totalCourses,
      Icon: BookOpen,
      detail: s.publishedCourses + " published · " + s.draftCourses + " drafts",
    },
    {
      label: "Unique students",
      value: s.uniqueStudents,
      Icon: Users,
      detail: s.activeEnrollments + " active enrollments",
    },
    {
      label: "Lessons",
      value: s.totalLessons,
      Icon: NotebookPen,
      detail: s.totalQuizzes + " quizzes",
    },
    {
      label: "Certificates issued",
      value: s.totalCertificatesIssued,
      Icon: Award,
      detail: s.completedEnrollments + " completed enrollments",
    },
  ];
  return (
    <div className="teachingStats">
      {cards.map(({ label, value, detail, Icon }, i) => (
        <motion.div
          key={label}
          initial={reduced ? false : { opacity: 0, y: 10 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: i * 0.06, duration: 0.35 }}
        >
          <Icon aria-hidden="true" />
          <h2>{label}</h2>
          <strong>{value.toLocaleString()}</strong>
          <span>{detail}</span>
        </motion.div>
      ))}
    </div>
  );
}
function Courses() {
  const [term, setTerm] = useState("");
  const [filter, setFilter] = useState({ page: 0, q: "", status: "" });
  const reduced = useReducedMotion();
  useEffect(() => {
    const timer = setTimeout(
      () =>
        setFilter((old) =>
          old.q === term.trim() ? old : { ...old, page: 0, q: term.trim() },
        ),
      380,
    );
    return () => clearTimeout(timer);
  }, [term]);
  const params = new URLSearchParams({
    page: String(filter.page),
    size: "6",
    q: filter.q,
  });
  if (filter.status) params.set("status", filter.status);
  const response = useInstructorData(
    "/instructor/courses",
    readCourses,
    params.toString(),
  );
  const page = response.data;
  return (
    <section className="studioCourses" aria-labelledby="my-teaching">
      <div className="teacherTools">
        <h2 id="my-teaching">Your courses</h2>
        <div className="teacherSearch">
          <Search aria-hidden="true" />
          <input
            aria-label="Search your courses"
            type="search"
            maxLength={255}
            value={term}
            onChange={(e) => setTerm(e.target.value)}
            placeholder="Search your courses"
          />
        </div>
      </div>
      <div className="teacherTools">
        <div className="teacherFilters" role="group" aria-label="Course status">
          {[
            ["", "All"],
            ["PUBLISHED", "Published"],
            ["DRAFT", "Drafts"],
          ].map(([value, label]) => (
            <button
              key={value}
              aria-pressed={value === filter.status}
              onClick={() => setFilter({ ...filter, status: value, page: 0 })}
            >
              {label}
            </button>
          ))}
        </div>
        <span role="status">
          {page && term.trim() === filter.q
            ? page.total + " " + (page.total === 1 ? "course" : "courses")
            : ""}
        </span>
      </div>
      {!page ? (
        <Feedback {...response} />
      ) : (
        <>
          {!page.items.length && (
            <div className="teacherFeedback">
              {filter.q || filter.status ? (
                <>
                  <p>No courses match these filters.</p>
                  <button
                    className="underline"
                    onClick={() => {
                      setTerm("");
                      setFilter({ q: "", status: "", page: 0 });
                    }}
                  >
                    Clear filters
                  </button>
                </>
              ) : (
                <p>
                  Your courses will appear here once you create your first
                  draft.
                </p>
              )}
            </div>
          )}
          {page.items.map((course, i) => (
            <motion.details
              key={course.id}
              initial={reduced ? false : { opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.28, delay: i * 0.04 }}
            >
              <summary>
                <div className="teacherCover">
                  <Jacket course={course} />
                </div>
                <div className="courseName">
                  <span className={"publishFlag " + course.status}>
                    {course.status === "PUBLISHED" ? "Published" : "Draft"}
                  </span>
                  <strong>{course.title}</strong>
                </div>
                <div className="courseFigures">
                  {[
                    [course.moduleCount, "Modules"],
                    [course.lessonCount, "Lessons"],
                    [course.studentCount, "Students"],
                  ].map(([count, label]) => (
                    <div key={label}>
                      <b>{count}</b>
                      {label}
                    </div>
                  ))}
                </div>
                <ChevronDown />
              </summary>
              <div className="teacherDescription">
                <p>{course.description || "No course description yet."}</p>
                {course.status === "PUBLISHED" && (
                  <Link className="action" to={"/courses/" + course.id}>
                    View public course <ArrowUpRight />
                  </Link>
                )}
              </div>
            </motion.details>
          ))}
          <Pager {...page} change={(page) => setFilter({ ...filter, page })} />
        </>
      )}
    </section>
  );
}
export default function InstructorDashboard() {
  const session = useSession();
  const { state } = useLocation();
  const [version, refresh] = useState(0);
  const reduced = useReducedMotion();
  if (!session)
    return (
      <Navigate
        replace
        state={state}
        to="/login?learning=%2Finstructor%2Fdashboard"
      />
    );
  if (session.role !== "INSTRUCTOR")
    return (
      <Navigate
        replace
        to={session.role === "STUDENT" ? "/become-instructor" : "/profile"}
      />
    );
  return (
    <div className="landing teaching teacherDesk" id="top">
      <PublicHeader />
      <main className="wrap" key={session.email}>
        <motion.div
          className="deskHero"
          initial={reduced ? false : { opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.42 }}
        >
          <div>
            <div className="eyebrow">Learnspace / Teaching</div>
            <h1>
              Instructor
              <br />
              dashboard<em>.</em>
            </h1>
            <button className="btn" onClick={() => refresh((n) => n + 1)}>
              <RotateCw size={18} />
              Refresh data
            </button>
          </div>
          <TeachingArt />
        </motion.div>
        <div key={version}>
          <Overview />
          <Courses />
        </div>
      </main>
      <PublicFooter />
    </div>
  );
}
