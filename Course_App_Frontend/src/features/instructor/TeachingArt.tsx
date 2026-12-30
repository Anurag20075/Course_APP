export default function TeachingArt() {
  return (
    <svg
      className="teachArt"
      viewBox="0 0 520 420"
      fill="var(--paper)"
      stroke="var(--ink)"
      strokeWidth="3.5"
      strokeLinejoin="round"
      strokeLinecap="round"
      aria-hidden="true"
    >
      <circle cx="268" cy="212" r="192" fill="var(--sage)" stroke="none" />
      <g transform="rotate(-10 245 220)">
        <rect
          x="94"
          y="62"
          width="294"
          height="330"
          rx="16"
          fill="var(--green)"
        />
        <rect x="84" y="52" width="294" height="330" rx="16" />
        <path d="M130 54v326" stroke="var(--orange)" />
        {[90, 140, 190, 240, 290, 340].map((y) => (
          <rect
            key={y}
            x="65"
            y={y}
            width="45"
            height="12"
            rx="6"
            fill="var(--yellow)"
          />
        ))}
        <path d="M160 100h152M160 120h106" strokeWidth="9" />
        <rect
          x="160"
          y="151"
          width="172"
          height="97"
          rx="5"
          fill="var(--yellow)"
        />
        <circle cx="209" cy="196" r="32" fill="var(--orange)" />
        <path d="M222 226l43-56 46 56Z" fill="var(--green)" />
        <path d="M160 282h165M160 308h118m-118 26h146" />
      </g>
      <g className="float">
        <g transform="rotate(31 377 210)">
          <rect
            x="345"
            y="21"
            width="63"
            height="263"
            rx="12"
            fill="var(--orange)"
          />
          <path d="M345 269l31 87 32-87-16 7-16-7-15 7Z" />
          <path d="M367 330l9 26 10-26Z" fill="var(--ink)" />
          <path d="M361 276V91m31 185V91" />
          <rect x="343" y="67" width="67" height="24" fill="var(--yellow)" />
        </g>
        <path
          d="M48 15q3 48 45 52-42 4-45 50Q44 71 4 67q40-4 44-52Z"
          fill="var(--orange)"
        />
        <path
          d="M466 230v70m-35-35h70m-60-25 50 50m0-50-50 50"
          strokeWidth="9"
        />
      </g>
    </svg>
  );
}
