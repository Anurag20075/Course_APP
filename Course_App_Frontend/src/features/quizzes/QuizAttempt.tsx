import { useEffect, useRef, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import { ArrowLeft, ArrowRight, Check, LoaderCircle } from "lucide-react";
import { submitQuiz, type Paper } from "./quizApi";

export default function QuizAttempt({
  paper,
  path,
}: {
  paper: Paper;
  path: string;
}) {
  const navigate = useNavigate();
  const reduce = useReducedMotion();
  const [index, go] = useState(0);
  const [choices, choose] = useState<Record<number, number>>({});
  const [busy, wait] = useState(false);
  const [error, fail] = useState("");
  const [blocked, block] = useState(false);
  const request = useRef<AbortController | null>(null);
  const heading = useRef<HTMLHeadingElement>(null);
  const { questions, quiz, attemptsUsed } = paper;
  const q = questions[index];
  const total = questions.length;
  const answered = Object.keys(choices).length;
  const review = index === total;
  useEffect(() => {
    heading.current?.focus();
  }, [index]);
  useEffect(() => () => request.current?.abort(), []);
  useEffect(() => {
    if (!answered) return;
    function warn(e: BeforeUnloadEvent) {
      e.preventDefault();
      e.returnValue = true;
    }
    window.addEventListener("beforeunload", warn);
    return () => window.removeEventListener("beforeunload", warn);
  }, [answered]);
  async function submit() {
    if (request.current || blocked || answered !== total || !review) return;
    const controller = new AbortController();
    request.current = controller;
    wait(true);
    fail("");
    try {
      const response = await submitQuiz(
        path,
        paper,
        choices,
        controller.signal,
      );
      if (controller.signal.aborted) return;
      if (response.result) {
        navigate(path + "/results/" + response.result.attemptId, {
          replace: true,
        });
        return;
      }
      if ([400, 403, 404, 409].includes(response.status)) {
        block(true);
        fail(
          response.status === 409
            ? "Your attempt count changed. Check your history before starting another attempt."
            : "The quiz is no longer available in this form. Return to the instructions to refresh it.",
        );
      } else throw Error();
    } catch {
      if (!controller.signal.aborted)
        fail(
          "We couldn’t confirm submission. Check your history or retry with the same attempt number.",
        );
    } finally {
      request.current = null;
      if (!controller.signal.aborted) wait(false);
    }
  }
  return (
    <div className="quizWork">
      <div className="quizRail">
        <div className="eyebrow">
          Attempt {attemptsUsed + 1} of {quiz.maxAttempts}
        </div>
        <h1>{quiz.title}</h1>
        <p aria-live="polite">
          {answered} of {total} answered
        </p>
        <div className="answerTrack">
          <motion.div animate={{ scaleX: answered / total }} initial={false} />
        </div>
        <div className="questionMap">
          {questions.map((item, i) => (
            <button
              key={item.id}
              disabled={busy}
              className={choices[item.id] !== undefined ? "filled" : ""}
              aria-current={i === index ? "step" : undefined}
              aria-label={
                "Question " +
                (i + 1) +
                (choices[item.id] !== undefined ? ", answered" : ", unanswered")
              }
              onClick={() => go(i)}
            >
              {i + 1}
            </button>
          ))}
        </div>
        <button
          className="reviewLink"
          disabled={busy}
          onClick={() => go(total)}
        >
          Review answers <ArrowRight size={17} />
        </button>
      </div>
      <motion.section
        className="quizSheet"
        key={index}
        initial={reduce ? false : { opacity: 0, y: 9 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.22 }}
      >
        <div className="eyebrow">
          {review
            ? "Before you submit"
            : "Question " + (index + 1) + " / " + total}
        </div>
        <h2 ref={heading} tabIndex={-1} id="question-title">
          {review ? "Review your answers" : q.prompt}
        </h2>
        {review ? (
          <>
            <p>
              {answered === total
                ? "Submitting uses one attempt. Your answers will be final."
                : "Answer every question before submitting."}
            </p>
            {questions.map((item, i) => (
              <button
                className="reviewRow"
                key={item.id}
                disabled={busy}
                onClick={() => go(i)}
              >
                <span>
                  {i + 1}. {item.prompt}
                  <b>{item.options[choices[item.id]] ?? "Unanswered"}</b>
                </span>
                <u>Edit</u>
              </button>
            ))}
            {error && (
              <div role="alert">
                {error} <Link to={path}>View instructions and history</Link>
              </div>
            )}
            <div className="quizActions">
              <button disabled={busy} onClick={() => go(total - 1)}>
                Back
              </button>
              <button
                className="btn"
                disabled={busy || blocked || answered !== total}
                onClick={submit}
              >
                {busy ? (
                  <>
                    <LoaderCircle className="motion-safe:animate-spin" />
                    Submitting…
                  </>
                ) : (
                  <>
                    Submit quiz <Check />
                  </>
                )}
              </button>
            </div>
          </>
        ) : (
          <>
            <fieldset aria-labelledby="question-title">
              {q.options.map((option, i) => (
                <label key={i} className="quizOption">
                  <input
                    type="radio"
                    name={"question-" + q.id}
                    checked={choices[q.id] === i}
                    onChange={() => choose({ ...choices, [q.id]: i })}
                  />
                  <span>{String.fromCharCode(65 + i)}</span>
                  {option}
                </label>
              ))}
            </fieldset>
            <div className="quizActions">
              <button disabled={!index} onClick={() => go(index - 1)}>
                <ArrowLeft size={18} /> Previous
              </button>
              <button className="btn" onClick={() => go(index + 1)}>
                {index === total - 1 ? "Review" : "Next"} <ArrowRight />
              </button>
            </div>
          </>
        )}
      </motion.section>
    </div>
  );
}
