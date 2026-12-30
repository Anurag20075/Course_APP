import { useEffect, useRef, useState } from "react";
import { ArrowUpRight, LoaderCircle, Play, VideoOff } from "lucide-react";
import { motion, useReducedMotion } from "motion/react";
import { Print } from "../../shared/components/Print";

export default function VideoPlayer({
  videoId,
  title,
  index,
}: {
  videoId?: string;
  title: string;
  index: number;
}) {
  const [requested, request] = useState(false);
  const reduced = useReducedMotion();
  if (!videoId)
    return (
      <div className="screenFrame noFilm">
        <VideoOff />
        No video is available for this lesson.
      </div>
    );
  return (
    <>
      <motion.div
        className="screenFrame"
        initial={reduced ? false : { opacity: 0, y: 8 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.28 }}
      >
        {!requested ? (
          <button
            className="filmPoster"
            aria-label={"Play lesson: " + title}
            onClick={() => request(true)}
          >
            <span className="posterPrint">
              <Print n={index % 4} />
            </span>
            <span className="playBadge">
              <Play fill="currentColor" />
              Play lesson
            </span>
          </button>
        ) : (
          <LessonFrame title={title} videoId={videoId} />
        )}
      </motion.div>
      <a
        className="externalFilm"
        href={"https://www.youtube.com/watch?v=" + videoId}
        target="_blank"
        rel="noreferrer"
      >
        Open on YouTube <ArrowUpRight size={17} />
      </a>
    </>
  );
}

type YoutubeApi = {
  Player: new (
    element: HTMLIFrameElement,
    options: {
      events: {
        onReady: () => void;
        onError: (event: { data: number }) => void;
      };
    },
  ) => { destroy: () => void };
};

let pending: Promise<YoutubeApi> | undefined;
function playerApi() {
  const host = window as Window & {
    YT?: YoutubeApi;
    onYouTubeIframeAPIReady?: () => void;
  };
  if (host.YT?.Player) return Promise.resolve(host.YT);
  if (!pending)
    pending = new Promise<YoutubeApi>((resolve, reject) => {
      const script = document.createElement("script");
      const previous = host.onYouTubeIframeAPIReady;
      const timer = window.setTimeout(failed, 15000);
      function cleanup() {
        window.clearTimeout(timer);
        host.onYouTubeIframeAPIReady = previous;
      }
      function failed() {
        cleanup();
        script.remove();
        pending = undefined;
        reject(new Error("Player API unavailable"));
      }
      host.onYouTubeIframeAPIReady = () => {
        if (!host.YT?.Player) return failed();
        cleanup();
        resolve(host.YT);
        previous?.();
      };
      script.src = "https://www.youtube.com/iframe_api";
      script.onerror = failed;
      document.head.append(script);
    });
  return pending;
}

function LessonFrame({ videoId, title }: { videoId: string; title: string }) {
  const container = useRef<HTMLDivElement>(null);
  const [status, setStatus] = useState("loading");
  const [version, retry] = useState(0);
  useEffect(() => {
    const host = container.current!;
    let closed = false;
    let player: { destroy: () => void } | undefined;
    const timer = window.setTimeout(() => fail(), 25000);
    function fail(code?: number) {
      if (closed) return;
      window.clearTimeout(timer);
      setStatus(
        code === 100
          ? "This lesson video is unavailable."
          : code === 101 || code === 150
            ? "This video can only be watched on YouTube."
            : "The video could not be loaded.",
      );
    }
    playerApi()
      .then((api) => {
        if (closed) return;
        const iframe = document.createElement("iframe");
        iframe.title = title;
        iframe.allow =
          "autoplay; encrypted-media; picture-in-picture; fullscreen";
        iframe.allowFullscreen = true;
        iframe.referrerPolicy = "strict-origin-when-cross-origin";
        const params = new URLSearchParams({
          enablejsapi: "1",
          origin: location.origin,
          autoplay: "1",
          playsinline: "1",
          rel: "0",
        });
        iframe.src =
          "https://www.youtube-nocookie.com/embed/" + videoId + "?" + params;
        host.replaceChildren(iframe);
        player = new api.Player(iframe, {
          events: {
            onReady: () => {
              window.clearTimeout(timer);
              if (!closed)
                setStatus((value) => (value === "loading" ? "ready" : value));
            },
            onError: (e) => fail(e.data),
          },
        });
      })
      .catch(() => fail());
    return () => {
      closed = true;
      window.clearTimeout(timer);
      player?.destroy();
      host.replaceChildren();
    };
  }, [videoId, title, version]);
  const error = status !== "ready" && status !== "loading";
  return (
    <>
      <div ref={container} hidden={error} />
      {status === "loading" && (
        <span className="filmLoading" role="status">
          <LoaderCircle className="motion-safe:animate-spin" />
          Loading video…
        </span>
      )}
      {error && (
        <div role="alert" className="p-5 text-center">
          {status}{" "}
          <button
            className="underline"
            onClick={() => {
              setStatus("loading");
              retry((n) => n + 1);
            }}
          >
            Try again
          </button>
        </div>
      )}
    </>
  );
}
