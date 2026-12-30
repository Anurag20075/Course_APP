import { ArrowLeft, ArrowRight, LoaderCircle } from "lucide-react";
export function Feedback({
  error,
  reload,
}: {
  error?: string;
  reload: () => void;
}) {
  return error ? (
    <div className="teacherFeedback" role="alert">
      {error}{" "}
      <button className="underline" onClick={reload}>
        Try again
      </button>
    </div>
  ) : (
    <div role="status" className="teacherFeedback action">
      <LoaderCircle className="motion-safe:animate-spin" />
      Loading…
    </div>
  );
}
export function Pager({
  page,
  totalPages,
  change,
}: {
  page: number;
  totalPages: number;
  change: (page: number) => void;
}) {
  if (totalPages < 2) return null;
  return (
    <div className="teacherPager">
      <button
        aria-label="Previous page"
        disabled={!page}
        onClick={() => change(page - 1)}
      >
        <ArrowLeft />
      </button>
      Page {page + 1} of {totalPages}
      <button
        aria-label="Next page"
        disabled={page + 1 >= totalPages}
        onClick={() => change(page + 1)}
      >
        <ArrowRight />
      </button>
    </div>
  );
}
