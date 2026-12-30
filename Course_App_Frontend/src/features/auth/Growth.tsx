export default function Growth() {
  return (
    <svg
      className="art"
      viewBox="0 0 560 460"
      aria-hidden="true"
      stroke="#20241f"
      strokeWidth="4"
      strokeLinejoin="round"
      strokeLinecap="round"
      fill="var(--paper)"
    >
      <circle cx="280" cy="243" r="192" fill="var(--sage)" stroke="none" />
      <path d="M31 425H530" />
      <g transform="rotate(27 420 240)">
        <rect
          x="392"
          y="87"
          width="56"
          height="270"
          rx="9"
          fill="var(--orange)"
        />
        <path d="M392 101l28-80 28 80-17-8-11 8-12-8Z" />
        <path fill="#20241f" d="M411 46l9-25 9 25Z" />
        <path d="M408 94v218m23-218v218" />
      </g>
      {["var(--green)", "var(--orange)", "var(--yellow)"].map((color, i) => (
        <g
          key={color}
          transform={
            "translate(" + [70, 112, 88][i] + " " + (355 - 70 * i) + ")"
          }
        >
          <path fill={color} d="M362 0H35a35 35 0 1 0 0 70h327Z" />
          <path d="M363 8H144a27 27 0 0 0 0 54h219q-14-27 0-54Z" />
          <path opacity=".45" strokeWidth="2" d="M340 24H167m-31 20h161" />
          <path d="M40 3v64M54 3v64" stroke="var(--paper)" />
          {i === 1 && (
            <path fill="var(--green)" d="M231 31h35v75l-18-14-17 14Z" />
          )}
        </g>
      ))}
      <g className="float">
        <path fill="var(--green)" d="M269 170Q153 170 146 64q110-5 123 106Z" />
        <path fill="var(--green)" d="M270 133Q263 23 382 24q-10 111-112 109Z" />
        <path d="M196 110l65 53m17-36 54-57" stroke="var(--sage)" />
        <path d="M269 212v-94" />
      </g>
      <path
        d="M68 106q2 43 40 45-38 4-40 46-4-43-40-46 38-3 40-45Z"
        fill="var(--orange)"
      />
      <path d="M496 213v55m-27-27h54m-46-20 38 39m0-39-38 39" strokeWidth="8" />
    </svg>
  );
}
