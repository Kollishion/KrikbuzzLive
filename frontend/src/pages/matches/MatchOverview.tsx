import { useCallback, useEffect, useState } from "react";
import { useOutletContext, useParams } from "react-router-dom";
import {
  Activity,
  RefreshCw,
  Target,
  Trophy,
  User,
  Wifi,
  WifiOff,
} from "lucide-react";

import { getMatches, getMatchBalls } from "../../api/matches.api";
import type { Match, Ball } from "../../types/match.types";

export default function MatchOverview() {
  const { matchId } = useParams<{ matchId: string }>();
  const { latestBall: liveBall } = useOutletContext<{
    latestBall: Ball | null;
  }>();
  const [match, setMatch] = useState<Match | null>(null);
  const [balls, setBalls] = useState<Ball[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fetchOverview = useCallback(
    async (refresh = false) => {
      if (!matchId) return;

      try {
        if (refresh) setRefreshing(true);
        else setLoading(true);

        setError(null);

        const matches = await getMatches();
        const selectedMatch = matches.find((item) => item.id === matchId);

        if (!selectedMatch) {
          setMatch(null);
          setBalls([]);
          setError("Match not found.");
          return;
        }

        setMatch(selectedMatch);

        const ballData = await getMatchBalls(matchId, 0);
        console.log("LATEST BALL:", ballData[ballData.length - 1]);
        setBalls(ballData);
      } catch {
        setError("Unable to load match information. Please try again.");
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [matchId],
  );

  useEffect(() => {
    void fetchOverview();
  }, [fetchOverview]);

  const latestBall = balls[balls.length - 1];
  const score = latestBall?.score;
  useEffect(() => {
    if (!liveBall || liveBall.matchId !== matchId) return;

    setBalls((previous) =>
      liveBall.seq > (previous[previous.length - 1]?.seq ?? 0)
        ? [...previous, liveBall]
        : previous,
    );
  }, [liveBall, matchId]);
  if (loading) {
    return (
      <div className="animate-pulse space-y-5">
        <div className="h-48 rounded-xl bg-white/[0.04]" />
        <div className="grid gap-4 md:grid-cols-3">
          {[1, 2, 3].map((item) => (
            <div key={item} className="h-28 rounded-xl bg-white/[0.04]" />
          ))}
        </div>
      </div>
    );
  }

  if (error || !match) {
    return (
      <div className="rounded-xl border border-red-400/20 bg-red-400/[0.04] p-8 text-center">
        <WifiOff className="mx-auto mb-3 text-red-400" size={24} />
        <p className="text-sm text-zinc-300">{error ?? "Match not found."}</p>
        <button
          onClick={() => void fetchOverview(true)}
          className="mt-4 text-xs font-bold text-red-400 hover:text-red-300"
        >
          TRY AGAIN
        </button>
      </div>
    );
  }

  const runs = score?.runs ?? match.runs;
  const wickets = score?.wickets ?? match.wickets;
  const overs = score?.overs ?? match.overs;
  const runRate = score?.runRate;
  const recentBalls = balls.slice(-6).reverse();

  return (
    <div className="space-y-6 text-white">
      {/* Scoreboard */}
      <section className="overflow-hidden rounded-xl border border-white/[0.07] bg-white/[0.025]">
        <div className="flex items-center justify-between border-b border-white/[0.07] px-5 py-4">
          <div className="flex items-center gap-2">
            <span
              className={`h-2 w-2 rounded-full ${
                match.completed ? "bg-zinc-500" : "animate-pulse bg-red-400"
              }`}
            />
            <span
              className={`text-[10px] font-bold tracking-[0.18em] ${
                match.completed ? "text-zinc-500" : "text-red-400"
              }`}
            >
              {match.completed ? "COMPLETED" : "LIVE MATCH"}
            </span>
          </div>

          <button
            onClick={() => void fetchOverview(true)}
            disabled={refreshing}
            className="flex items-center gap-2 text-xs text-zinc-400 transition hover:text-white disabled:opacity-50"
          >
            <RefreshCw size={13} className={refreshing ? "animate-spin" : ""} />
            Refresh
          </button>
        </div>

        <div className="p-6 md:p-8">
          <div className="grid grid-cols-[1fr_auto_1fr] items-center gap-4">
            <div>
              <p className="font-display text-lg font-bold md:text-2xl">
                {match.homeTeam}
              </p>
              <p className="mt-1 text-[10px] text-zinc-500">HOME</p>
            </div>

            <span className="font-display text-sm font-bold text-zinc-600">
              VS
            </span>

            <div className="text-right">
              <p className="font-display text-lg font-bold md:text-2xl">
                {match.awayTeam}
              </p>
              <p className="mt-1 text-[10px] text-zinc-500">AWAY</p>
            </div>
          </div>

          <div className="my-7 h-px bg-white/[0.07]" />

          <div className="text-center">
            <p className="font-display text-5xl font-bold tracking-tight md:text-6xl">
              {runs}
              <span className="text-3xl text-zinc-500">/{wickets}</span>
            </p>

            <p className="mt-3 font-mono text-xs text-zinc-400">
              {overs} OVERS
              <span className="mx-2 text-zinc-700">|</span>
              INNINGS {latestBall?.innings ?? match.innings}
            </p>

            <p className="mt-3 text-[10px] font-bold tracking-[0.16em] text-red-400">
              {match.completed ? "MATCH COMPLETED" : "CURRENT SCORE"}
            </p>
          </div>
        </div>
      </section>

      {/* Statistics */}
      <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <Stat
          icon={<Activity size={18} />}
          label="RUN RATE"
          value={runRate !== undefined ? runRate.toFixed(2) : "—"}
        />
        <Stat
          icon={<Target size={18} />}
          label="TARGET"
          value={score?.target != null ? String(score.target) : "—"}
        />
        <Stat
          icon={<Trophy size={18} />}
          label="TOTAL DELIVERIES"
          value={String(balls.length)}
        />
      </section>

      {/* Current players */}
      {latestBall && (
        <section className="rounded-xl border border-white/[0.07] bg-white/[0.025] p-5">
          <SectionTitle title="AT THE CREASE" />

          <div className="mt-5 grid gap-5 sm:grid-cols-2">
            <Player name={latestBall.striker} label="STRIKER" />
            <Player name={latestBall.nonStriker} label="NON-STRIKER" />
            <Player name={latestBall.bowler} label="CURRENT BOWLER" />
          </div>
        </section>
      )}

      {/* Recent deliveries */}
      <section className="rounded-xl border border-white/[0.07] bg-white/[0.025] p-5">
        <div className="mb-5 flex items-center justify-between">
          <SectionTitle title="RECENT DELIVERIES" />
          <span className="text-[10px] text-zinc-500">
            LAST {recentBalls.length}
          </span>
        </div>

        {recentBalls.length > 0 ? (
          <div className="flex flex-wrap gap-3">
            {recentBalls.map((ball) => (
              <div
                key={ball.seq}
                className={`flex h-12 min-w-12 items-center justify-center rounded-lg border px-3 text-sm font-bold ${
                  ball.wicket
                    ? "border-red-400/30 bg-red-400/10 text-red-400"
                    : ball.totalRuns === 4 || ball.totalRuns === 6
                      ? "border-emerald-400/30 bg-emerald-400/10 text-emerald-400"
                      : "border-white/10 bg-white/[0.04] text-zinc-200"
                }`}
                title={`Over ${ball.over}, ball ${ball.ball}`}
              >
                {ball.wicket ? "W" : ball.totalRuns}
              </div>
            ))}
          </div>
        ) : (
          <p className="py-5 text-center text-xs text-zinc-500">
            No deliveries recorded yet.
          </p>
        )}
      </section>

      <div className="flex items-center gap-2 text-[10px] text-zinc-600">
        <Wifi size={13} />
        Data fetched from the KrikbuzzLive API
      </div>
    </div>
  );
}

function Stat({
  icon,
  label,
  value,
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
}) {
  return (
    <div className="rounded-xl border border-white/[0.07] bg-white/[0.025] p-5">
      <div className="mb-4 text-red-400">{icon}</div>
      <p className="font-display text-2xl font-bold">{value}</p>
      <p className="mt-1 text-[9px] font-bold tracking-[0.16em] text-zinc-500">
        {label}
      </p>
    </div>
  );
}

function SectionTitle({ title }: { title: string }) {
  return (
    <h2 className="text-xs font-bold tracking-[0.16em] text-zinc-200">
      {title}
    </h2>
  );
}

function Player({ name, label }: { name: string; label: string }) {
  return (
    <div className="flex items-center gap-3">
      <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-white/[0.05] text-zinc-400">
        <User size={16} />
      </div>
      <div>
        <p className="text-sm font-semibold text-zinc-200">{name}</p>
        <p className="mt-1 text-[9px] tracking-wider text-zinc-500">{label}</p>
      </div>
    </div>
  );
}
