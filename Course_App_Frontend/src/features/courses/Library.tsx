import CourseDetails from "./CourseDetails";
import { useState, useRef } from "react";
import { Link, useParams, useSearchParams } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowRight,
  ArrowUpRight,
  ArrowLeft,
  Search,
  X,
  Grid2x2,
  List,
  LoaderCircle,
} from "lucide-react";
import { PublicHeader, PublicFooter, Reveal } from "../../shared/layout/PublicLayout";
import { Print } from "../../shared/components/Print";
import { useSession } from "../../shared/session";
import { useCourses, type Course } from "./courses";
import { Jacket, LibraryArt } from "./LibraryArt";
import "./library.css";

function directions(items: Course[]) {
  const words = new Map<string, { label: string; count: number }>();
  for (const course of items) {
    const seen = new Set<string>();
    for (const label of course.title.match(/[\p{L}\p{N}][\p{L}\p{N}+#.-]*/gu) ??
      []) {
      const key = label.toLowerCase();
      if (
        seen.has(key) ||
        key.length < 2 ||
        /^(to|of|the|in|and|for|on|with|from|an|your|introduction|beginner|course|learn|complete|basics|advanced|guide|how|[0-9]+)$/.test(
          key,
        )
      )
        continue;
      seen.add(key);
      words.set(key, { label, count: (words.get(key)?.count ?? 0) + 1 });
    }
  }
  return [...words.values()].sort((a, b) => b.count - a.count).slice(0, 4);
}
function Spotlight({ course }: { course: Course }) {
  return (
    <section className="spot">
      <div className="wrap">
        <div>
          <div className="eyebrow">Course spotlight</div>
          <h2>{course.title}</h2>
          {course.instructor && (
            <div className="mt-5 font-bold">By {course.instructor}</div>
          )}
          <p className="line-clamp-4">{course.description}</p>
          {
            <Link className="btn" to={"/courses/" + course.id}>
              Explore course <ArrowRight />
            </Link>
          }
        </div>
        <div className="book">
          <Jacket course={course} />
        </div>
      </div>
    </section>
  );
}
function Results({ items, query }: { items: Course[]; query: string }) {
  const [limit, show] = useState(9);
  const [list, switchView] = useState(false);
  const reduce = useReducedMotion();
  return (
    <section
      className="wrap shelves"
      id="collection"
      aria-labelledby="collection-heading"
    >
      <h2 id="collection-heading">
        Something for every
        <br />
        curious mind.
      </h2>
      <div className="tools">
        <span role="status">
          {items.length} {items.length === 1 ? "course" : "courses"}
          {query && " for “" + query + "”"}
        </span>
        {items.length > 0 && (
          <div>
            {[Grid2x2, List].map((Icon, i) => (
              <button
                key={i}
                aria-label={i ? "List view" : "Grid view"}
                aria-pressed={list === !!i}
                onClick={() => switchView(!!i)}
              >
                <Icon size={20} />
              </button>
            ))}
          </div>
        )}
      </div>
      {!items.length && (
        <p>
          {query
            ? "No matching courses. Try another title or instructor."
            : "There are no published courses yet."}
        </p>
      )}
      <div className={"shelf " + (list ? "rows" : "")}>
        {items.slice(0, limit).map((course, i) => (
          <motion.article
            layout={reduce ? false : "position"}
            key={course.id}
            initial={reduce ? false : { opacity: 0, y: 14 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{
              duration: 0.32,
              delay: reduce ? 0 : (i % 3) * 0.055,
              layout: { duration: 0.3 },
            }}
          >
            <Link className="edition" to={"/courses/" + course.id}>
              <div className="frame">
                <Jacket course={course} />
              </div>
              <div className="blurb">
                <h3>{course.title}</h3>
                {course.instructor && <span>By {course.instructor}</span>}
                <p className="line-clamp-3">{course.description}</p>
                <b className="action">
                  View course <ArrowRight />
                </b>
              </div>
            </Link>
          </motion.article>
        ))}
      </div>
      {limit < items.length && (
        <button className="btn mt-9" onClick={() => show(limit + 9)}>
          Show more courses
        </button>
      )}
    </section>
  );
}
export default function Library() {
  const { courseId } = useParams();
  const [params, setParams] = useSearchParams();
  const raw = courseId ? "" : (params.get("query") ?? "");
  const query = raw.trim();
  const { items, error, reload } = useCourses(query, courseId);
  const input = useRef<HTMLInputElement>(null);
  const reduce = useReducedMotion();
  const session = useSession();
  const terms = items && !courseId && !query ? directions(items) : [];
  function search(value: string) {
    setParams(value ? { query: value } : {}, { replace: true });
  }
  const reveal = (i: number) => ({
    initial: reduce ? (false as const) : { opacity: 0, y: 14 },
    animate: { opacity: 1, y: 0 },
    transition: { duration: 0.46, delay: i * 0.07 },
  });
  return (
    <div className="landing library" id="top">
      <PublicHeader />
      <main>
        {courseId ? (
          <div className="wrap py-8">
            <Link className="action" to="/courses">
              <ArrowLeft /> Explore Courses
            </Link>
          </div>
        ) : (
          <>
            <section className="wrap discovery">
              <div>
                <motion.div {...reveal(0)} className="eyebrow">
                  THE LEARNING LIBRARY / 001
                </motion.div>
                <h1>
                  <motion.span {...reveal(1)}>Find your next</motion.span>
                  <motion.span {...reveal(2)}>obsession.</motion.span>
                </h1>
                <p>
                  Browse the shelves or search by course title or instructor to
                  find your next project.
                </p>
              </div>
              <motion.div {...reveal(2)} className="libraryArt">
                <LibraryArt />
              </motion.div>
              <motion.form
                {...reveal(3)}
                role="search"
                onSubmit={(e) => {
                  e.preventDefault();
                  document.getElementById("collection")?.scrollIntoView();
                }}
              >
                <Search />
                <input
                  ref={input}
                  aria-label="Search courses by title or instructor"
                  placeholder="Search by title or instructor"
                  value={raw}
                  onChange={(e) => search(e.target.value)}
                />
                {raw && (
                  <button
                    type="button"
                    aria-label="Clear search"
                    onClick={() => {
                      search("");
                      input.current?.focus();
                    }}
                  >
                    <X />
                  </button>
                )}
              </motion.form>
            </section>
            {terms.length > 0 && (
              <section className="wrap directions">
                <h2>Pick a direction.</h2>
                <p>Suggested searches from course titles</p>
                <div>
                  {terms.map(({ label }, i) => (
                    <button
                      key={label}
                      className={"paper" + i}
                      onClick={() => {
                        search(label);
                        input.current?.focus();
                      }}
                    >
                      <Print n={i} />
                      <strong>
                        {label}
                        <ArrowUpRight />
                      </strong>
                      Search the library
                    </button>
                  ))}
                </div>
              </section>
            )}
          </>
        )}
        {error ? (
          <div className="wrap feedback" role="alert">
            <p>{error}</p>
            <button className="btn" onClick={reload}>
              Try again
            </button>
          </div>
        ) : !items ? (
          <div className="wrap feedback flex items-center gap-3" role="status">
            <LoaderCircle className="motion-safe:animate-spin" />
            {query ? "Searching courses…" : "Loading library…"}
          </div>
        ) : courseId ? (
          <CourseDetails course={items[0]} />
        ) : (
          <>
            {!query && items.length > 0 && (
              <Reveal>
                <Spotlight course={items[0]} />
              </Reveal>
            )}
            <Results key={query} items={items} query={query} />
          </>
        )}
        {!courseId && (
          <Reveal>
            <section className="libraryEnd">
              <div className="wrap">
                <div>
                  <h2>
                    You don’t have to know everything. Just start somewhere.
                  </h2>
                  {session ? (
                    <a className="btn" href="#top">
                      Find a course <ArrowRight />
                    </a>
                  ) : (
                    <Link className="btn" to="/register">
                      Get started <ArrowRight />
                    </Link>
                  )}
                </div>
                <Print n={3} />
              </div>
            </section>
          </Reveal>
        )}
      </main>
      <PublicFooter />
    </div>
  );
}
