import { useId } from "react";

const paletas = [
  ["#ffd99d", "#ec532d", "#ab2925", "#4d101d"],
  ["#f5dfad", "#ef7744", "#368283", "#0c3946"],
  ["#ffc69e", "#f35448", "#94436a", "#342040"],
];

// Ilustración vectorial con tintas planas y textura de impresión.
export default function Portada({ id }: { id: number }) {
  const uid = useId();
  const [papel, sol, medio, tinta] = paletas[(id - 1) % 3];
  const estadio = (id - 1) % 3 === 0;
  return (
    <svg aria-hidden="true" viewBox="0 0 360 360" className="portada">
      <defs>
        <pattern id={uid} width="3" height="3" patternUnits="userSpaceOnUse">
          <circle cx="1" cy="1" r=".65" fill={tinta} />
        </pattern>
      </defs>
      <path fill={papel} d="M0 0h360v360H0z" />
      <circle cx="189" cy="165" r="114" fill={sol} />
      {Array.from({ length: 14 }, (_, i) => (
        <path
          key={i}
          d={"M50 " + (155 + i * 8) + "h268"}
          stroke={papel}
          strokeWidth={i * 0.34}
        />
      ))}
      <path
        fill={medio}
        d="M0 176l43-12 38 19 18-6 77 39 81-33 34-6 45-32 24 4v211H0Z"
      />
      <path
        fill={tinta}
        d="M0 194l43-8 42 17 27-2 78 36 85-38 35 1 50-37v197H0Z"
      />
      {[0, 1, 2, 3, 4, 5].map((i) => (
        <path
          key={i}
          fill={papel}
          d={`M0 ${218 + 17 * i}q170 ${84 - 8 * i} 360 -8v${4 + i}Q170 ${310 + 9 * i} 0 ${219 + 17 * i}`}
        />
      ))}
      {estadio &&
        [0, 1].map((i) => (
          <g
            key={i}
            fill={tinta}
            transform={
              i ? "translate(364 25) scale(-.8 .85)" : "translate(0 -5)"
            }
          >
            <path d="M57 110h5l-7 112h-7zm34 0h4l-4 112h-7zM45 60l65 18-5 45-65-18z" />
            {[0, 1, 2].map((j) => (
              <path
                key={j}
                d={`M55 ${124 + j * 30}l33 31m-34 0l35-31`}
                stroke={tinta}
                strokeWidth="3"
              />
            ))}
            {Array.from({ length: 24 }, (_, j) => (
              <circle
                key={j}
                r="3.6"
                fill={papel}
                cx={51 + (j % 6) * 10 - Math.floor(j / 6)}
                cy={70 + (j % 6) * 2.7 + Math.floor(j / 6) * 10}
              />
            ))}
          </g>
        ))}
      {[0, 1, 2, 3].map((i) => (
        <path
          key={i}
          d="M0 0q9 0 13 6Q16 0 27 -2Q18 2 13 11Q9 4 0 0"
          fill={tinta}
          transform={`translate(${119 + i * 21} ${[98, 80, 102, 73][i]}) scale(${0.5 + i * 0.105})`}
        />
      ))}
      <path d="M0 0h360v360H0z" fill={`url(#${uid})`} opacity=".24" />
      <rect
        x="12"
        y="12"
        width="336"
        height="336"
        fill="none"
        stroke={papel}
        strokeWidth="2"
      />
      <path d="M0 316L360 283V360H0Z" fill={tinta} />
      <text
        x="24"
        y="340"
        fontFamily="Fraunces,serif"
        fontStyle="italic"
        fontWeight="900"
        fontSize="43"
        letterSpacing="-2"
        fill={papel}
        transform="rotate(-5 24 340)"
      >
        IndieWave
      </text>
      <text
        x="329"
        y="317"
        fontFamily="monospace"
        fontSize="14"
        textAnchor="end"
        fill={papel}
      >
        N° {String(id).padStart(2, "0")}
      </text>
    </svg>
  );
}
