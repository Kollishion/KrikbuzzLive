import { useEffect, useState, type SubmitEvent } from "react";
import { useParams } from "react-router-dom";
import { isAxiosError } from "axios";
import { submitPrediction } from "../../api/game.api";
import { getMatches } from "../../api/matches.api";
import type { Match } from "../../types/match.types";
import type { PredictionBucket } from "../../types/game.types";

const buckets: PredictionBucket[] = ["0-5", "6-10", "11+"];

const getOpenOvers = (match: Match) => {
  if (match.completed) return [];
  const [whole, balls = 0] = match.overs.split(".").map(Number);
  const first = balls > 0 ? whole + 2 : whole + 1;
  return [first, whole + 2].filter(
    (over, index, all) => over <= 20 && all.indexOf(over) === index,
  );
};

const Predictions = () => {
  const { matchId } = useParams();
  const [match, setMatch] = useState<Match | null>(null);
  const [selectedOver, setSelectedOver] = useState<number | null>(null);
  const [bucket, setBucket] = useState<PredictionBucket | null>(null);
  const [message, setMessage] = useState("");
  const [failed, setFailed] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [version, setVersion] = useState(0);

  useEffect(() => {
    let active = true;

    getMatches()
      .then((matches) => {
        if (active) setMatch(matches.find(({ id }) => id === matchId) ?? null);
      })
      .catch(() => {
        if (!active) return;
        setFailed(true);
        setMessage("Could not load the match");
      });

    return () => {
      active = false;
    };
  }, [matchId, version]);

  const openOvers = match ? getOpenOvers(match) : [];
  const over =
    selectedOver && openOvers.includes(selectedOver)
      ? selectedOver
      : openOvers[0];

  const handleSubmit = async (event: SubmitEvent) => {
    event.preventDefault();
    if (!matchId || !match || !over || !bucket) return;

    setSubmitting(true);
    setMessage("");

    try {
      await submitPrediction(matchId, {
        innings: match.innings,
        over,
        bucket,
      });
      setFailed(false);
      setMessage(`Saved: over ${over}, ${bucket} runs`);
    } catch (failure) {
      setFailed(true);
      setMessage(
        (isAxiosError(failure) && failure.response?.data?.error?.message) ||
          "Could not submit your prediction",
      );
      setVersion((previous) => previous + 1);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section className="h-full overflow-y-auto p-6">
      <h1 className="text-2xl font-semibold">Predictions</h1>
      <p className="mt-1 text-sm text-white/60">
        Exact bucket: 10 points. Adjacent bucket: 3 points.
      </p>

      {match && (
        <p className="mt-4 text-sm">
          Innings {match.innings}: {match.runs}/{match.wickets} ({match.overs}{" "}
          overs)
        </p>
      )}

      {match && openOvers.length === 0 && (
        <p className="mt-4 text-sm text-amber-300">Predictions are closed.</p>
      )}

      {openOvers.length > 0 && (
        <form onSubmit={handleSubmit} className="mt-6 max-w-md space-y-4">
          <label className="block text-sm">
            Over
            <select
              value={over}
              onChange={(event) => setSelectedOver(Number(event.target.value))}
              className="w-full border border-white/10 bg-neutral-900 px-3 py-2"
            >
              {openOvers.map((option) => (
                <option key={option} value={option}>
                  Over {option}
                </option>
              ))}
            </select>
          </label>

          <div className="grid grid-cols-3 gap-2">
            {buckets.map((option) => (
              <button
                key={option}
                type="button"
                aria-pressed={bucket === option}
                onClick={() => setBucket(option)}
                className={`cursor-pointer border px-3 py-3 text-sm ${
                  bucket === option
                    ? "border-red-300 bg-red-900/50"
                    : "border-white/10 hover:bg-red-900/25"
                }`}
              >
                {option} runs
              </button>
            ))}
          </div>

          <button
            type="submit"
            disabled={!bucket || submitting}
            className="w-full cursor-pointer bg-red-800 px-3 py-2 text-sm disabled:cursor-not-allowed disabled:opacity-50"
          >
            {submitting ? "Submitting..." : "Submit prediction"}
          </button>
        </form>
      )}

      {message && (
        <p
          role="status"
          className={`mt-4 text-sm ${failed ? "text-red-400" : "text-green-400"}`}
        >
          {message}
        </p>
      )}
    </section>
  );
};

export default Predictions;
