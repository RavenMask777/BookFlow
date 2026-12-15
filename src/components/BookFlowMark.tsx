interface BookFlowMarkProps {
  className?: string;
}

export function BookFlowMark({ className = 'w-6 h-6' }: BookFlowMarkProps) {
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 512 512"
      fill="none"
      aria-hidden="true"
      className={className}
    >
      <rect
        x="28"
        y="28"
        width="456"
        height="456"
        rx="108"
        stroke="currentColor"
        strokeOpacity="0.26"
        strokeWidth="12"
      />
      <path
        d="M104 224L168 294M104 224L190 258L248 148L308 250L390 184M104 224L244 304M248 148L244 304M244 304L408 198L348 298"
        stroke="currentColor"
        strokeWidth="15"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M44 298C108 268 176 318 256 318C336 318 404 274 468 296"
        stroke="currentColor"
        strokeWidth="13"
        strokeLinecap="round"
        opacity="0.72"
      />
      <path
        d="M44 344C132 298 198 358 278 350C356 342 414 308 468 332"
        stroke="currentColor"
        strokeWidth="15"
        strokeLinecap="round"
      />
      <path
        d="M182 384Q256 376 330 384"
        stroke="currentColor"
        strokeWidth="11"
        strokeLinecap="round"
        opacity="0.45"
      />
      <path
        d="M354 114Q376 102 390 120Q410 94 440 100"
        stroke="currentColor"
        strokeWidth="11"
        strokeLinecap="round"
        strokeLinejoin="round"
        opacity="0.82"
      />
      <path
        d="M314 144Q332 135 344 150Q362 129 384 134"
        stroke="currentColor"
        strokeWidth="9.5"
        strokeLinecap="round"
        strokeLinejoin="round"
        opacity="0.64"
      />
    </svg>
  );
}
