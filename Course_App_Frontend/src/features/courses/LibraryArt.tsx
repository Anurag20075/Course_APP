import type { Course } from "./courses";
export function LibraryArt() {
  return (
    <svg
      aria-hidden="true"
      viewBox="0 0 530 335"
      stroke="#20241f"
      strokeWidth="3.5"
      strokeLinecap="round"
      strokeLinejoin="round"
      fill="var(--paper)"
    >
      <circle cx="270" cy="166" r="154" fill="var(--sage)" stroke="none" />
      <path d="M16 314H515" />
      <g transform="rotate(12 167 311)">
        <rect
          x="56"
          y="85"
          width="92"
          height="226"
          rx="7"
          fill="var(--orange)"
        />
        <path d="M57 106h90m-90 9h90m-90 168h90m-90 9h90" />
        <text
          x="102"
          y="223"
          textAnchor="middle"
          fill="var(--ink)"
          stroke="none"
          fontFamily="Georgia"
          fontSize="82"
        >
          A
        </text>
      </g>
      {["var(--green)", "var(--yellow)", "var(--orange)"].map((color, i) => (
        <g
          key={i}
          transform={
            "translate(" + [160, 182, 150][i] + " " + (250 - i * 64) + ")"
          }
        >
          <path d="M283 0H32a32 32 0 0 0 0 64h251Z" fill={color} />
          <path d="M284 8H111a24 24 0 0 0 0 48h173Q273 32 284 8Z" />
          <path d="M269 24H122m-19 16h142" strokeWidth="1.5" />
          <path d="M37 2v60M48 2v60" stroke="var(--paper)" />
          {i === 1 && (
            <path d="M156 32h31v72l-15-13-16 13Z" fill="var(--orange)" />
          )}
        </g>
      ))}
      <g className="float">
        <g transform="rotate(-42 340 108)">
          <rect x="329" y="173" width="22" height="90" fill="var(--green)" />
          <rect
            x="319"
            y="205"
            width="42"
            height="116"
            rx="14"
            fill="var(--yellow)"
          />
          <circle cx="340" cy="108" r="91" fill="var(--green)" />
          <circle cx="340" cy="108" r="76" />
        </g>
        <path
          d="M340 40Q344 101 405 108Q344 113 340 176Q334 113 275 108Q334 101 340 40Z"
          fill="var(--orange)"
        />
        <circle cx="340" cy="108" r="13" fill="var(--yellow)" />
      </g>
      <path d="M53 43v49M29 67h48M36 50l34 34m0-34L36 84" strokeWidth="7" />
      <path d="M447 68l22-22m-36 5 8-26m19 62 31-7" strokeWidth="5" />
      <circle cx="202" cy="53" r="12" fill="var(--yellow)" />
    </svg>
  );
}
export function Jacket({ course }: { course: Course }) {
  const seed = Array.from(course.title).reduce(
    (n, c) => (n * 31 + c.charCodeAt(0)) >>> 0,
    course.id,
  );
  const variant = seed % 4;
  return (
    <span aria-hidden="true" className={"jacket paper" + variant}>
      <span>LEARNSPACE  /  {String(course.id).padStart(3, "0")}</span>
      <svg
        viewBox="0 0 320 165"
        fill="var(--ink)"
        stroke="var(--ink)"
        strokeWidth="2"
      >
        <g transform={"rotate(" + ((seed % 23) - 11) + " 160 82)"}>
          {variant === 0 ? (
            <>
              {Array.from({ length: 10 }, (_, i) => (
                <ellipse
                  key={i}
                  cx="160"
                  cy="83"
                  rx="120"
                  ry="40"
                  transform={"rotate(" + i * 18 + " 160 83)"}
                  fill="none"
                />
              ))}
              <circle cx="160" cy="83" r="36" fill="var(--orange)" />
            </>
          ) : variant === 1 ? (
            <>
              {Array.from({ length: 7 }, (_, i) => (
                <rect
                  key={i}
                  x={40 + i * 33}
                  y={115 - i * 18}
                  width="31"
                  height={35 + i * 18}
                  fill={i % 2 ? "var(--paper)" : "var(--green)"}
                />
              ))}
              <circle cx="95" cy="46" r="38" fill="var(--yellow)" />
            </>
          ) : variant === 2 ? (
            <>
              {Array.from({ length: 9 }, (_, i) => (
                <circle
                  key={i}
                  cx={92 + i * 17}
                  cy="82"
                  r="68"
                  fill={i % 2 ? "var(--orange)" : "var(--green)"}
                />
              ))}
              <circle cx="228" cy="82" r="29" fill="var(--paper)" />
            </>
          ) : (
            <>
              <path d="M20 148 116 14l96 134Z" fill="var(--yellow)" />
              <circle cx="212" cy="80" r="68" fill="var(--orange)" />
              <path d="M115 148l74-99 67 99Z" fill="var(--paper)" />
            </>
          )}
        </g>
      </svg>
      <b>{course.title}</b>
    </span>
  );
}

