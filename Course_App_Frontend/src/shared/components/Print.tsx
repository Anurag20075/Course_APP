export function Print({ n, cover = false }: { n: number; cover?: boolean }) {
  return (
    <svg
      viewBox="0 0 320 190"
      aria-hidden="true"
      fill="#f8f6f0"
      stroke="#20241f"
      strokeWidth="3"
      strokeLinejoin="round"
      strokeLinecap="round"
    >
      {cover ? (
        <g transform="rotate(-10 160 90)">
          <rect x="71" y="29" width="185" height="145" fill="#233d31" />
          <rect x="60" y="19" width="185" height="145" />
          {n === 0 ? (
            <>
              <circle cx="118" cy="79" r="44" fill="#f47c48" />
              <path d="M107 145l63-108 60 108Z" fill="#233d31" />
              <circle cx="172" cy="111" r="26" fill="#f5d76e" />
            </>
          ) : n === 1 ? (
            <path
              d="M118 63L84 93l34 26m66-56 34 30-34 26m-18-76-31 94"
              strokeWidth="12"
              fill="none"
            />
          ) : (
            <>
              {[0, 1, 2, 3].map((i) => (
                <rect
                  key={i}
                  x={80 + i * 38}
                  y={112 - i * 22}
                  width="30"
                  height={30 + i * 22}
                  fill={i % 2 ? "#233d31" : "#f47c48"}
                />
              ))}
            </>
          )}
        </g>
      ) : n === 0 ? (
        <g transform="rotate(-14 160 96)">
          <path d="M66 157V31h183v126Z" />
          <circle cx="127" cy="91" r="41" fill="#f5d76e" />
          <path d="M194 45l-42 59 32 30 33-55Z" fill="#233d31" />
          <path d="M152 104l-28 50 60-20Z" />
          <path d="M124 154l41-36" />
        </g>
      ) : n === 1 ? (
        <>
          <rect x="61" y="26" width="194" height="130" rx="10" fill="#233d31" />
          <rect x="74" y="39" width="168" height="104" />
          <path d="M61 156h194l31 17H30Z" />
          <path
            d="M134 67l-28 23 28 23m48-46 28 23-28 23m-14-57-21 68"
            strokeWidth="7"
            fill="none"
          />
        </>
      ) : n === 2 ? (
        <>
          <path d="M58 165V124h60V89h60V54h64v111Z" />
          <path
            d="M55 94Q165 85 221 17l-3 28m3-28-30 3"
            fill="none"
            strokeWidth="6"
          />
          <circle cx="232" cy="126" r="43" fill="#f5d76e" />
          <path d="M213 127l15 13 24-30" strokeWidth="7" fill="none" />
        </>
      ) : (
        <>
          {[0, 1, 2].map((i) => (
            <g
              key={i}
              transform={
                "translate(" + (55 + i * 12) + " " + (120 - i * 47) + ")"
              }
            >
              <rect
                width="193"
                height="45"
                rx="14"
                fill={["#f47c48", "#233d31", "#f5d76e"][i]}
              />
              <path d="M186 8H74a14 14 0 0 0 0 29h112Z" />
            </g>
          ))}
        </>
      )}
      <path
        d="M36 38v32M20 54h32M25 43l22 22m0-22L25 65m249 16V49m-16 16h32"
        strokeWidth="5"
      />
    </svg>
  );
}
