import { useSession } from "../../shared/session";
import { useState } from "react";
import { motion, useReducedMotion } from "motion/react";
import { Link } from "react-router-dom";
import {
  ArrowRight,
  ArrowDown,
  Pause,
  Play,
  Award,
  BookOpen,
} from "lucide-react";
import {
  PublicHeader,
  PublicFooter,
  Reveal,
} from "../../shared/layout/PublicLayout";
import Artwork from "../../shared/components/Artwork";
import Catalog from "./Catalog";
import Showcase, { FAQ } from "./Showcase";
import { Print } from "../../shared/components/Print";

const enter = { opacity: 0, y: 16 },
  show = { opacity: 1, y: 0 };
export default function Home() {
  const session = useSession();
  const [paused, pause] = useState(false);
  const reduced = useReducedMotion();
  return (
    <div className="landing" id="top">
      <PublicHeader />
      <main>
        <section className="wrap hero">
          <div>
            <h1>
              {["Learn today.", "Become more", "tomorrow."].map((line, i) => (
                <motion.span
                  key={line}
                  className="block"
                  initial={enter}
                  animate={show}
                  transition={{ delay: reduced ? 0 : i * 0.08, duration: 0.5 }}
                >
                  {line}
                </motion.span>
              ))}
            </h1>
            <p>
              Discover practical courses, learn at your own pace, and build
              skills you can put to work.
            </p>
            <div className="flex items-center gap-6 flex-wrap">
              <Link className="btn" to="/courses">
                Explore Courses <ArrowRight />
              </Link>
              <a className="action" href="#preview">
                See how it works <ArrowDown />
              </a>
            </div>
          </div>
          <motion.div
            className="relative"
            initial={enter}
            animate={show}
            transition={{ duration: 0.6 }}
          >
            <Artwork />
            <div className="note" aria-hidden="true">
              Stay curious!
              <svg
                viewBox="0 0 105 46"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
              >
                <path d="M100 3Q84 44 8 30m16-12L6 30l14 13" />
              </svg>
            </div>
          </motion.div>
        </section>
        <div className="strip">
          <div
            className="track"
            style={{ animationPlayState: paused ? "paused" : "running" }}
          >
            {Array.from({ length: 6 }, (_, i) => (
              <div key={i} aria-hidden={i !== 0}>
                Stay curious. <b>✳</b> Build skills. <b>✳</b> Keep growing.{" "}
                <b>✳</b>
              </div>
            ))}
          </div>
          <button
            aria-label={paused ? "Play banner" : "Pause banner"}
            onClick={() => pause(!paused)}
          >
            {paused ? <Play /> : <Pause />}
          </button>
        </div>
        <Catalog />
        <Reveal>
          <Showcase />
        </Reveal>
        <section className="wrap space">
          <div className="eyebrow">Your learning journey</div>
          <h2>From curious to capable.</h2>
          <div className="journey">
            <svg aria-hidden="true" viewBox="0 0 900 160">
              <motion.path
                d="M110 95Q260 -20 450 90T800 60"
                stroke="currentColor"
                strokeWidth="2"
                fill="none"
                initial={{ pathLength: reduced ? 1 : 0 }}
                whileInView={{ pathLength: 1 }}
                viewport={{ once: true }}
                transition={{ duration: 1 }}
              />
            </svg>
            {[
              "Discover a course",
              "Learn at your pace",
              "Finish a project",
            ].map((title, i) => (
              <Reveal key={title}>
                <Print n={[3, 1, 0][i]} />
                <h3>
                  0{i + 1}. {title}
                </h3>
                <p>
                  {
                    [
                      "Choose a skill you want to use.",
                      "Break the material into short study sessions.",
                      "Put your new skills to work on an idea of your own.",
                    ][i]
                  }
                </p>
              </Reveal>
            ))}
          </div>
        </section>
        <div className="certificate">
          <section className="wrap split space" id="certificate">
            <Reveal>
              <div className="diploma">
                <Award size={62} />
                <div className="eyebrow">Sample · No credential issued</div>
                <h3>Certificate of completion</h3>
                <p>Visual design foundations</p>
                <BookOpen /> learnspace.
              </div>
            </Reveal>
            <div>
              <div className="eyebrow">Certificate preview</div>
              <h2>Show what you’ve learned.</h2>
              <p>
                Complete a course, claim your certificate in My Certificates,
                and share a link so others can check it.
              </p>
              <Link className="btn" to="/verify">
                Verify a certificate <ArrowRight />
              </Link>
            </div>
          </section>
        </div>
        <section id="teach">
          <div className="wrap space split">
            <div>
              <div className="eyebrow">Become an instructor</div>
              <h2>Knowledge is better when shared.</h2>
              <p>
                Turn a skill you use every day into a course. Start with a clear
                outcome, demonstrate your process, and give learners something
                to try.
              </p>
              <Link
                className="btn"
                to={
                  session?.role === "INSTRUCTOR"
                    ? "/instructor/dashboard"
                    : "/become-instructor"
                }
              >
                {session?.role === "INSTRUCTOR"
                  ? "Instructor dashboard"
                  : "Explore teaching"}{" "}
                <ArrowRight />
              </Link>
            </div>
            <Reveal>
              <div className="chalk">
                <svg
                  viewBox="0 0 440 330"
                  aria-hidden="true"
                  stroke="#20241f"
                  strokeWidth="3"
                  strokeLinejoin="round"
                >
                  <path
                    d="M138 200L80 315h20l60-115m145 0 58 115h-20l-60-115"
                    fill="#f47c48"
                  />
                  <rect
                    x="28"
                    y="32"
                    width="384"
                    height="218"
                    rx="12"
                    fill="#233d31"
                  />
                  <path
                    d="M68 197l75-130 75 130Zm95-90h78v78h-78Z"
                    fill="#f5d76e"
                  />
                  <circle cx="224" cy="148" r="50" fill="#f47c48" />
                  <path
                    stroke="#f8f6f0"
                    strokeWidth="5"
                    d="M283 89h90m-90 28h64m-53 55 21 21 53-55"
                    fill="none"
                  />
                  <rect x="18" y="236" width="404" height="18" fill="#f5d76e" />
                  <path
                    d="M40 55V9M17 32h46M24 16l32 32m0-32L24 48"
                    strokeWidth="7"
                  />
                </svg>
              </div>
            </Reveal>
          </div>
        </section>
        <FAQ />
        <section className="final">
          <div className="wrap space">
            <h2>
              Never stop
              <br />
              <em>being curious.</em>
            </h2>
            {session ? (
              <Link className="btn" to="/courses">
                Explore Courses <ArrowRight />
              </Link>
            ) : (
              <Link className="btn" to="/register">
                Get Started <ArrowRight />
              </Link>
            )}
          </div>
        </section>
      </main>
      <PublicFooter />
    </div>
  );
}
