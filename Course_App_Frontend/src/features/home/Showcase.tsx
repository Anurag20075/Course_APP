import { useState } from "react";
import { motion, AnimatePresence } from "motion/react";
import {
  BookOpen,
  ChartColumn,
  ListChecks,
  CheckCircle,
  Clock,
  ShieldCheck,
} from "lucide-react";
import { Print } from "../../shared/components/Print";
const features = [
  [Clock, "Set your pace", "Work through a course one lesson at a time."],
  [
    ListChecks,
    "Check your understanding",
    "Try a question and see which ideas to revisit.",
  ],
  [
    ChartColumn,
    "See your progress",
    "Find completed lessons and what comes next.",
  ],
  [
    ShieldCheck,
    "Share a certificate",
    "Share a public link to verify a course credential.",
  ],
] as const;
const tabs = ["Classroom", "Progress Tracking", "Quizzes"];
const lessons = [
  "Reading order",
  "Color and contrast",
  "Working with type",
  "Poster project",
];
export default function Showcase() {
  const [active, set] = useState(0);
  const [lesson, open] = useState(1);
  const [answer, pick] = useState("");
  return (
    <div className="studio">
      <section className="wrap space split">
        <div>
          <div className="eyebrow">Why Learnspace</div>
          <h2>
            Learn on
            <br />
            your terms.
          </h2>
          <p>A look at the learning experience we’re building.</p>
        </div>
        <div>
          {features.map(([Icon, title, text]) => (
            <div key={title} className="benefit">
              <Icon />
              <div>
                <strong>{title}</strong>
                {text}
              </div>
            </div>
          ))}
        </div>
      </section>
      <section className="wrap pb-24" id="preview">
        <div className="eyebrow">Interactive preview · Illustrative data</div>
        <h2>Inside Learnspace</h2>
        <div role="tablist" aria-label="Product preview" className="tabs">
          {tabs.map((title, i) => (
            <button
              key={title}
              role="tab"
              id={"tab" + i}
              aria-selected={active === i}
              aria-controls="demo"
              tabIndex={active === i ? 0 : -1}
              onClick={() => set(i)}
              onKeyDown={(e) => {
                const next = (
                  {
                    ArrowLeft: (i + 2) % 3,
                    ArrowRight: (i + 1) % 3,
                    Home: 0,
                    End: 2,
                  } as Record<string, number>
                )[e.key];
                if (next !== undefined) {
                  e.preventDefault();
                  set(next);
                  document.getElementById("tab" + next)?.focus();
                }
              }}
            >
              {title}
            </button>
          ))}
        </div>
        <div className="browser">
          <div className="bar">
            <span aria-hidden="true">● ● ●</span> Learnspace / Demo
          </div>
          <div
            role="tabpanel"
            id="demo"
            aria-labelledby={"tab" + active}
            tabIndex={0}
          >
            <motion.div
              className="screen"
              key={active}
              initial={{ opacity: 0, x: 12 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ duration: 0.24 }}
            >
              <div>
                <BookOpen size={36} />
                <h3 className="my-5">Visual design foundations</h3>
                {active === 0 ? (
                  lessons.map((l, i) => (
                    <button
                      className="option"
                      key={l}
                      aria-pressed={lesson === i}
                      onClick={() => open(i)}
                    >
                      0{i + 1} {l}
                    </button>
                  ))
                ) : (
                  <p>
                    {active === 1
                      ? "2 of 4 lessons complete"
                      : "Practice question · Color and contrast"}
                  </p>
                )}
              </div>
              <div className="board">
                {active === 0 ? (
                  <>
                    <Print n={lesson} cover />
                    <strong>{lessons[lesson]}</strong>
                    {
                      [
                        "Guide the eye from the headline to the details.",
                        "Choose text that stands out against its background.",
                        "Use different weights to signal importance.",
                        "Combine type and color in a single layout.",
                      ][lesson]
                    }
                  </>
                ) : active === 1 ? (
                  <>
                    <h3>50% complete</h3>
                    <div className="meter">
                      <motion.div
                        initial={{ scaleX: 0 }}
                        animate={{ scaleX: 1 }}
                      />
                    </div>
                    {lessons.map((l, i) => (
                      <div className="flex gap-3 mt-4" key={l}>
                        {i < 2 ? (
                          <CheckCircle aria-label="Complete" />
                        ) : (
                          <Clock aria-label="Pending" />
                        )}
                        {l}
                      </div>
                    ))}
                  </>
                ) : (
                  <>
                    <strong>Which text is easiest to read on ivory?</strong>
                    {["Pale yellow", "Dark green", "White"].map((a) => (
                      <button
                        className="option"
                        aria-pressed={a === answer}
                        key={a}
                        onClick={() => pick(a)}
                      >
                        {a}
                      </button>
                    ))}
                    <div role="status">
                      {answer &&
                        (answer === "Dark green"
                          ? "Correct. Dark green gives the most contrast."
                          : "Try a darker shade for more contrast.")}
                    </div>
                  </>
                )}
              </div>
            </motion.div>
          </div>
        </div>
      </section>
    </div>
  );
}
const questions = [
  [
    "How do I find a course?",
    "Select a topic to narrow the list. Open View Course to read the description and see the instructor when listed.",
  ],
  [
    "Are these courses live?",
    "Published courses come from the Learnspace catalog. If the catalog is empty or unavailable, the page shows labeled samples.",
  ],
  [
    "Does the preview save my progress?",
    "No. The classroom, progress tracker and practice quiz use illustrative data. Your answers stay on this page.",
  ],
  [
    "Can I verify a certificate here?",
    "Yes. Choose Verify certificate in the footer and enter the code or verification link. No sign-in is required.",
  ],
  [
    "Can I apply to teach?",
    "Sign in as a student, choose Become an Instructor, and submit your teaching motivation. You can track the review from Application status.",
  ],
];
export function FAQ() {
  const [current, set] = useState(-1);
  return (
    <section id="faq" className="wrap space split">
      <h2>
        Questions?
        <br />
        Start here.
      </h2>
      <div>
        {questions.map(([q, a], i) => (
          <div className="question" key={q}>
            <h3>
              <button
                aria-expanded={current === i}
                aria-controls={"answer" + i}
                onClick={() => set(current === i ? -1 : i)}
              >
                {q}
                <span aria-hidden="true">{current === i ? "−" : "+"}</span>
              </button>
            </h3>
            <div id={"answer" + i}>
              <AnimatePresence>
                {current === i && (
                  <motion.div
                    className="overflow-hidden"
                    initial={{ height: 0, opacity: 0 }}
                    animate={{ height: "auto", opacity: 1 }}
                    exit={{ height: 0, opacity: 0 }}
                    transition={{ duration: 0.22 }}
                  >
                    <p>{a}</p>
                  </motion.div>
                )}
              </AnimatePresence>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
}
