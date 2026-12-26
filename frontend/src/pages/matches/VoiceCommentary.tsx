import { useEffect, useRef, useState } from "react";
import type { Ball } from "../../types/match.types";

const say = (text: string) => {
  const speech = window.speechSynthesis;
  const utterance = new SpeechSynthesisUtterance(text);
  utterance.rate = 1.2;

  const speak = () => {
    speech.resume();
    speech.speak(utterance);
  };

  if (speech.speaking || speech.pending) {
    speech.cancel();
    window.setTimeout(speak, 100);
  } else {
    speak();
  }
};
const describe = (ball: Ball) => {
  if (ball.wicket)
    return `Wicket! ${ball.score.runs} for ${ball.score.wickets}.`;
  if (ball.runsOffBat === 6) return "Six!";
  if (ball.runsOffBat === 4) return "Four!";
  if (ball.runsOffBat > 0)
    return `${ball.runsOffBat} ${ball.runsOffBat === 1 ? "run" : "runs"}`;
  if (ball.totalRuns > 0) return `Extras, ${ball.totalRuns}`;
  return "Dot ball";
};

export default function VoiceCommentary({ ball }: { ball: Ball | null }) {
  const [enabled, setEnabled] = useState(false);
  const lastSpoken = useRef(0);

  useEffect(() => {
    if (!enabled || !ball || ball.seq === lastSpoken.current) return;

    lastSpoken.current = ball.seq;
    say(describe(ball));
  }, [ball, enabled]);

  useEffect(() => () => window.speechSynthesis.cancel(), []);

  const toggle = () => {
    if (enabled) {
      window.speechSynthesis.cancel();
    } else {
      lastSpoken.current = ball?.seq ?? 0;
      say("Voice on");
    }
    setEnabled(!enabled);
  };

  return (
    <button
      type="button"
      onClick={toggle}
      aria-pressed={enabled}
      className="cursor-pointer border border-white/10 px-3 py-2 text-sm hover:bg-red-900/25"
    >
      {enabled ? "Voice: on" : "Voice: off"}
    </button>
  );
}
