import { useCallback, useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { RefreshCw, Trophy, Medal, WifiOff } from "lucide-react";

import { getLeaderboard } from "../../api/game.api";
import type { LeaderboardEntry } from "../../types/game.types";

export default function Leaderboard() {
  const { matchId } = useParams<{ matchId: string }>();

  const [entries, setEntries] = useState<LeaderboardEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fetchLeaderboard = useCallback(
    async (refresh = false) => {
      if (!matchId) return;

      try {
        if (refresh) setRefreshing(true);
        else setLoading(true);

        setError(null);

        const response = await getLeaderboard(matchId);
        setEntries(response.entries);
      } catch {
        setError("Unable to load leaderboard. Please try again.");
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [matchId],
  );

  useEffect(() => {
    void fetchLeaderboard();
  }, [fetchLeaderboard]);

  if (loading) {
    return (
      <div className="animate-pulse space-y-4">
        <div className="h-40 rounded-xl bg-white/[0.04]" />
        <div className="h-64 rounded-xl bg-white/[0.04]" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="rounded-xl border border-red-400/20 bg-red-400/[0.04] p-8 text-center">
        <WifiOff className="mx-auto mb-3 text-red-400" size={24} />
        <p className="text-sm text-zinc-300">{error}</p>
        <button
          onClick={() => void fetchLeaderboard(true)}
          className="mt-4 text-xs font-bold text-red-400 hover:text-red-300"
        >
          TRY AGAIN
        </button>
      </div>
    );
  }

  const topThree = entries.slice(0, 3);
  const podiumOrder = [
    topThree.find((entry) => entry.rank === 2),
    topThree.find((entry) => entry.rank === 1),
    topThree.find((entry) => entry.rank === 3),
  ].filter((entry): entry is LeaderboardEntry => Boolean(entry));

  return (
    <div className="space-y-6 text-white">
      {/* Header */}
      <section className="flex items-center justify-between">
        <div>
          <p className="font-display text-2xl font-bold">Leaderboard</p>
          <p className="mt-1 text-xs text-zinc-500">
            Match prediction rankings
          </p>
        </div>

        <button
          onClick={() => void fetchLeaderboard(true)}
          disabled={refreshing}
          className="flex items-center gap-2 rounded-lg border border-white/10 bg-white/[0.03] px-3 py-2 text-xs text-zinc-400 transition hover:text-white disabled:opacity-50"
        >
          <RefreshCw size={13} className={refreshing ? "animate-spin" : ""} />
          Refresh
        </button>
      </section>

      {entries.length === 0 ? (
        <section className="rounded-xl border border-white/[0.07] bg-white/[0.025] px-5 py-16 text-center">
          <Trophy className="mx-auto mb-4 text-zinc-600" size={32} />
          <p className="font-display text-lg font-bold text-zinc-300">
            No rankings yet
          </p>
          <p className="mt-2 text-xs text-zinc-500">
            Make predictions and score points to appear here.
          </p>
        </section>
      ) : (
        <>
          {/* Top three */}
          <section className="rounded-xl border border-white/[0.07] bg-white/[0.025] p-5 md:p-7">
            <div className="mb-7 flex items-center gap-2">
              <Trophy size={17} className="text-amber-400" />
              <h2 className="text-xs font-bold tracking-[0.16em] text-zinc-200">
                TOP PERFORMERS
              </h2>
            </div>

            <div className="grid grid-cols-3 items-end gap-3">
              {podiumOrder.map((entry) => (
                <div
                  key={entry.userId}
                  className={`flex min-w-0 flex-col items-center rounded-xl border p-3 text-center ${
                    entry.rank === 1
                      ? "border-amber-400/30 bg-amber-400/[0.07] py-7"
                      : "border-white/[0.07] bg-white/[0.025] py-5"
                  }`}
                >
                  <Medal
                    size={entry.rank === 1 ? 27 : 22}
                    className={
                      entry.rank === 1
                        ? "text-amber-400"
                        : entry.rank === 2
                          ? "text-zinc-300"
                          : "text-orange-400"
                    }
                  />

                  <p className="mt-3 w-full truncate text-sm font-bold text-white">
                    {entry.name}
                  </p>

                  <p className="mt-1 font-display text-xl font-bold">
                    {entry.points}
                  </p>
                  <p className="mt-1 text-[9px] font-bold tracking-widest text-zinc-500">
                    POINTS
                  </p>

                  <span className="mt-3 rounded-md bg-white/[0.06] px-2 py-1 text-[10px] font-bold text-zinc-300">
                    #{entry.rank}
                  </span>
                </div>
              ))}
            </div>
          </section>

          {/* Full rankings */}
          <section className="overflow-hidden rounded-xl border border-white/[0.07] bg-white/[0.025]">
            <div className="border-b border-white/[0.07] px-5 py-4">
              <h2 className="text-xs font-bold tracking-[0.16em] text-zinc-200">
                ALL RANKINGS
              </h2>
            </div>

            <div className="grid grid-cols-[55px_1fr_auto] gap-3 border-b border-white/[0.05] px-5 py-3 text-[9px] font-bold tracking-widest text-zinc-500">
              <span>RANK</span>
              <span>PLAYER</span>
              <span className="text-right">POINTS</span>
            </div>

            {entries.map((entry) => (
              <div
                key={entry.userId}
                className="grid grid-cols-[55px_1fr_auto] items-center gap-3 border-b border-white/[0.05] px-5 py-4 last:border-0"
              >
                <span
                  className={`font-display text-sm font-bold ${
                    entry.rank === 1 ? "text-amber-400" : "text-zinc-400"
                  }`}
                >
                  #{entry.rank}
                </span>

                <span className="truncate text-sm font-semibold text-zinc-200">
                  {entry.name}
                </span>

                <span className="text-right font-display text-sm font-bold text-white">
                  {entry.points}
                </span>
              </div>
            ))}
          </section>
        </>
      )}

      <p className="text-center text-[10px] text-zinc-600">
        Rankings are based on prediction points.
      </p>
    </div>
  );
}
