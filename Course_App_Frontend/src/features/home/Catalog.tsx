import { parse, type Course } from "../courses/courses";
import { apiFetch } from "../../shared/session";
import { useEffect, useRef, useState } from "react";
import { ArrowRight, ArrowUpRight, X } from "lucide-react";
import { motion } from "motion/react";
import { Print } from "../../shared/components/Print";

const samples: Course[] = [
  {
    id: 1,
    title: "Visual design foundations",
    description: "Explore hierarchy, color and spacing by designing a poster.",
  },
  {
    id: 2,
    title: "Your first web page",
    description: "Build a responsive personal page with HTML and CSS.",
  },
  {
    id: 3,
    title: "From idea to business",
    description: "Define your audience and plan a first product launch.",
  },
];
const topics = ["Design", "Development", "Business", "More subjects"];
function topic(course: Course) {
  const text = course.title + " " + course.description;
  if (
    /\b(web|code|javascript|react|python|html|java|development|programming|sql|css)\b/i.test(
      text,
    )
  )
    return 1;
  if (/\b(design|art|typography|ux|ui|figma)\b/i.test(text)) return 0;
  if (/\b(business|finance|marketing|sales|management)\b/i.test(text)) return 2;
  return 3;
}

export default function Catalog() {
  const [courses, setCourses] = useState<Course[]>();
  const [filter, choose] = useState(-1);
  const [failed, fail] = useState(false);
  const [selected, select] = useState<Course>();
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const res = await apiFetch("/courses", { signal: controller.signal });
        if (!res.ok) throw Error();
        setCourses(parse(await res.json()));
      } catch {
        if (!controller.signal.aborted) fail(true);
      }
    }
    load();
    return () => controller.abort();
  }, []);
  const list = courses?.length ? courses : samples;
  const categories = [...new Set(list.map(topic))];
  return (
    <section className="wrap space" id="courses">
      <div className="eyebrow">Course discovery</div>
      <h2>What will you learn next?</h2>
      <div role="status" className="my-6">
        {failed
          ? "Catalog unavailable · Showing sample courses"
          : courses === undefined
            ? "Loading courses…"
            : courses.length
              ? "Topics suggested from course text"
              : "No published courses yet · Showing sample courses"}
      </div>
      {(courses || failed) && (
        <>
          <div className="topics">
            {categories.map((n, i) => (
              <motion.button
                key={n}
                initial={{ opacity: 0, y: 12 }}
                whileInView={{ opacity: 1, y: 0 }}
                transition={{ delay: i * 0.06 }}
                viewport={{ once: true }}
                className={"topic tone" + n}
                aria-pressed={filter === n}
                onClick={() => choose(filter === n ? -1 : n)}
              >
                <Print n={n} />
                <span>
                  {topics[n]}
                  <ArrowUpRight />
                </span>
              </motion.button>
            ))}
          </div>
          <div className="flex items-center justify-between mt-16 mb-7">
            <h3>{filter < 0 ? "Featured courses" : topics[filter]}</h3>
            {filter >= 0 && (
              <button onClick={() => choose(-1)}>Show all</button>
            )}
          </div>
          <div className="catalog">
            {list
              .filter((c) => filter < 0 || topic(c) === filter)
              .map((c) => (
                <button
                  className="course"
                  key={c.id}
                  onClick={() => {
                    select(c);
                    ref.current?.showModal();
                  }}
                >
                  <span className={"cover tone" + ((topic(c) + 2) % 4)}>
                    <Print n={topic(c)} cover />
                  </span>
                  <span className="details">
                    <span className="eyebrow">
                      {courses?.length ? topics[topic(c)] : "Sample course"}
                    </span>
                    <strong>{c.title}</strong>
                    {c.instructor && <span>By {c.instructor}</span>}
                    <span className="summary">{c.description}</span>
                    <span className="action">
                      View Course <ArrowRight />
                    </span>
                  </span>
                </button>
              ))}
          </div>
        </>
      )}
      <dialog ref={ref} aria-labelledby="course-title">
        <button
          className="float-right"
          aria-label="Close"
          onClick={() => ref.current?.close()}
        >
          <X />
        </button>
        {courses?.length ? "Published course" : "Sample course"}
        <h3 id="course-title" className="my-5">
          {selected?.title}
        </h3>
        {selected?.instructor}
        <p>{selected?.description}</p>
      </dialog>
    </section>
  );
}
