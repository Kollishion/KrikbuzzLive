import { Link } from "react-router-dom";
import {
  Activity,
  BrainCircuit,
  ChartNoAxesCombined,
  MessageCircle,
} from "lucide-react";
import ParticleRays from "@/components/ParticleRays";

const features = [
  {
    icon: Activity,
    title: "Live score",
    text: "Runs, wickets and overs update with every ball.",
  },
  {
    icon: ChartNoAxesCombined,
    title: "Predict the over",
    text: "Call the next over's runs and climb the leaderboard.",
  },
  {
    icon: MessageCircle,
    title: "Fan chat",
    text: "Talk through the match with other fans, with abuse filtered out.",
  },
  {
    icon: BrainCircuit,
    title: "Ask the match",
    text: "Ask who's scoring or bowling best and get answers from the match data.",
  },
];

const focusRing =
  "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white";

export default function LandingPage() {
  const isPhone = window.matchMedia("(max-width: 640px)").matches;
  const reduceMotion = window.matchMedia(
    "(prefers-reduced-motion: reduce)",
  ).matches;

  return (
    <main className="min-h-screen bg-neutral-950 font-(family-name:--font-body) text-white">
      <section className="relative flex min-h-svh items-center justify-center overflow-hidden px-6">
        {!reduceMotion && (
          <div aria-hidden="true" className="absolute inset-0">
            <ParticleRays
              color="#ff4d3d"
              particleColor="#ff9270"
              angle={0}
              spread={1}
              particleCount={isPhone ? 4000 : 16500}
              sparkle={1}
              rippleStrength={1}
              intro
              intensity={1}
              length={1}
              originX={0.5}
              rayCount={12}
              particleSize={1}
              speed={1}
              hoverRadius={0.16}
              rippleSpeed={1}
              introDuration={1.6}
              lightMode={false}
            />
          </div>
        )}

        <div className="relative z-10 max-w-2xl text-center [text-shadow:0_2px_16px_rgb(0_0_0/0.8)]">
          <h1 className="font-(family-name:--font-display) text-5xl font-bold sm:text-7xl">
            Krikbuzz Live
          </h1>
          <p className="mt-4 text-lg text-white/80 sm:text-xl">
            Every ball, the moment it happens.
          </p>

          <div className="mt-8 flex flex-col items-center gap-4">
            <Link
              to="/matches/demo"
              className={`bg-red-600 px-8 py-3 font-medium hover:bg-red-500 ${focusRing}`}
            >
              Watch live match
            </Link>
            <div className="flex gap-6 text-sm">
              <Link to="/login" className={`underline ${focusRing}`}>
                Log in
              </Link>
              <Link to="/signup" className={`underline ${focusRing}`}>
                Sign up
              </Link>
            </div>
          </div>
        </div>
      </section>

      <section className="mx-auto max-w-4xl px-6 py-16">
        <h2 className="text-center font-(family-name:--font-display) text-3xl font-semibold">
          Follow the match your way
        </h2>
        <ul className="mt-10 grid gap-x-12 gap-y-8 sm:grid-cols-2">
          {features.map(({ icon: Icon, title, text }) => (
            <li
              key={title}
              className="flex gap-4 border-t border-white/15 pt-5"
            >
              <Icon
                aria-hidden="true"
                className="mt-1 h-5 w-5 shrink-0 text-red-400"
              />
              <div>
                <h3 className="font-(family-name:--font-display) text-lg font-medium">
                  {title}
                </h3>
                <p className="mt-1 text-sm text-white/65">{text}</p>
              </div>
            </li>
          ))}
        </ul>
      </section>
    </main>
  );
}
