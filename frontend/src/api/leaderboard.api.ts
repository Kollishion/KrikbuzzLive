import client from "./client";
import type { LeaderboardResponse } from "../types/leaderboard.types";

export const getLeaderboard = async (
  matchId: string,
): Promise<LeaderboardResponse> => {
  const { data } = await client.get<LeaderboardResponse>(
    `/matches/${matchId}/leaderboard`,
  );

  return data;
};
