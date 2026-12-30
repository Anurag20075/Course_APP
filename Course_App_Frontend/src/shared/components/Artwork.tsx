export default function Artwork() {
  return (
    <svg
      viewBox="0 0 560 490"
      aria-hidden="true"
      className="art"
      stroke="#20241f"
      strokeWidth="3"
      strokeLinejoin="round"
      strokeLinecap="round"
      fill="#20241f"
    >
      <circle cx="302" cy="242" r="196" fill="#f5d76e" stroke="none" />
      <path d="M22 454H540" />
      <g transform="rotate(24 454 300)">
        <path fill="#f47c48" d="M432 396V132l22-65 22 65v264Z" />
        <path fill="#fff2d3" d="M432 132l22-65 22 65-14-7-9 7-10-7Z" />
        <path d="M447 89l7-22 7 22Z M443 126v266m19-266v266" />
      </g>
      {["#233d31", "#f47c48", "#dce7d8"].map((color, i) => (
        <g
          key={color}
          transform={
            "translate(" + [120, 148, 106][i] + " " + (396 - i * 58) + ")"
          }
        >
          <path d="M360 0H27a29 29 0 0 0 0 58h333Z" fill={color} />
          <path
            d="M361 6H141a23 23 0 0 0 0 46h220q-10-23 0-46"
            fill="#fffaf0"
          />
          <path d="M346 20H169m-32 17h158" opacity=".45" strokeWidth="2" />
          <path d="M34 1v56M46 1v56" stroke="#fffaf0" />
          {i === 1 && <path d="M255 26h27v56l-14-12-13 12Z" fill="#233d31" />}
        </g>
      ))}
      <path
        d="M246 218Q207 175 158 222L64 362l38 23 87-95 119-10q53-4 44-59Z"
        fill="#233d31"
      />
      <path d="M80 344l-23 31 31 22 23-33" fill="#fffaf0" />
      <path
        d="M61 368q-20 7-38-2-19-4-16 14l74 45 17-30-17-18Z"
        fill="#f47c48"
      />
      <path d="M9 375l75 44m-46-47-5 7m17 0-5 7" stroke="#fffaf0" />
      <path
        d="M301 235l-114-13q-43-4-43 40l21 136h44l5-111 98-8q47-5 40-54"
        fill="#233d31"
      />
      <path d="M164 379l3 35h36l3-35Z" fill="#fffaf0" />
      <path
        d="M164 404q-7 13-42 22-15 5-13 26h101l-4-45-20 7Z"
        fill="#f47c48"
      />
      <path d="M111 445h96m-66-23 6 9m6-15 6 9" stroke="#fffaf0" />
      <path
        d="M248 209q0-101 58-105 69-7 80 108 1 43-56 44l-80-23Z"
        fill="#f47c48"
      />
      <path d="M277 89l4 33q23 24 43-7l-13-49" fill="#ffbf8c" />
      <path
        d="M254 51q-7 21-18 32l10 4q-1 37 41 18l19-37-8-31Z"
        fill="#ffbf8c"
      />
      <path d="M267 52c-43 14-44-26-17-25 4-26 38-24 44-9 24-14 45 7 39 25 31 9 13 45-3 42q-6 20-24 10l-6-19q-9-18-15-5Z" />
      <path d="M286 76c11-25 30 2 6 10" fill="#ffbf8c" />
      <circle cx="257" cy="73" r="2" />
      <path d="M252 62l10 1m-14 32q9 2 12-5" fill="none" />
      <path
        d="M212 231l-32-99q52-4 78 25 21-30 56-29l-19 101Z"
        fill="#fffaf0"
      />
      <path d="M205 230l-39-91 84 23 72-25-30 93-45 13Z" fill="#233d31" />
      <path d="M249 163l-2 78m-58-81 38 11" stroke="#f5d76e" />
      <path
        d="M190 191q-32-22-17 11 9 22 29 18l-3-16Z M316 194q-38-30-28-9-27 6 10 32l25 5"
        fill="#ffbf8c"
      />
      <path d="M354 164l-7 32-33-9-14 40q83 40 86-17" fill="#f47c48" />
      <path d="M313 187l-13 40m22-36-12 39" />
      <g className="float">
        <path
          fill="#f47c48"
          d="M90 48q3 51 47 53-44 6-47 51-6-45-48-51 44-5 48-53Z"
        />
        <path
          d="M461 40v50m-25-25h50m-43-18 36 36m0-36-36 36"
          strokeWidth="8"
        />
        <circle cx="60" cy="226" r="11" fill="#dce7d8" />
        <path d="M140 96l18 19m11-42 9 29m-60 27 26 4" />
      </g>
    </svg>
  );
}
