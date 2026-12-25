import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { getMatchBalls } from "../../api/matches.api";
import type { Ball } from "../../types/match.types";

const say = (text: string) =>
  window.speechSynthesis.speak(new SpeechSynthesisUtterance(text));

const describe = (ball: Ball) => {
  if (ball.wicket)
    return `Wicket! ${ball.wicket.playerOut} is out. ${ball.score.runs} for ${ball.score.wickets} after ${ball.score.overs} overs.`;
  if (ball.runsOffBat > 0) return `${ball.striker} made ${ball.runsOffBat}`;
  if (ball.totalRuns > 0) return `Extras, ${ball.totalRuns}`;
  return "Dot ball";
};

export default function VoiceCommentary() {
  const { matchId } = useParams();
  const [enabled, setEnabled] = useState(false);

  useEffect(() => {
    if (!enabled || !matchId) return;

    let active = true;
    let since = 0;
    let timer: number;

    const poll = async () => {
      try {
        const balls = await getMatchBalls(matchId, since);
        if (!active) return;
        since = Math.max(since, ...balls.map((ball) => ball.seq));
        balls
          .filter((ball) => Date.now() - Date.parse(ball.createdAt) < 10000)
          .slice(-3)
          .forEach((ball) => say(describe(ball)));
      } catch (error) {
        console.error("Voice commentary failed:", error);
      }
      if (active) timer = window.setTimeout(poll, 2000);
    };

    poll();

    return () => {
      active = false;
      window.clearTimeout(timer);
      window.speechSynthesis.cancel();
    };
  }, [enabled, matchId]);

  const toggle = () => {
    if (!enabled) say("Voice on");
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
