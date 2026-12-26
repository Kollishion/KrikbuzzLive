import client from "./client";
import type { Match } from "../types/match.types";
import type { Ball } from "../types/match.types";

export const getMatches = async (): Promise<Match[]> => {
  const { data } = await client.get<Match[]>("/matches");
  return data;
};

export const getMatchBalls = async (
  matchId: string,
  since = 0,
): Promise<Ball[]> => {
  const { data } = await client.get<{ balls: Ball[] }>(
    `/matches/${matchId}/balls`,
    { params: { since } },
  );

  return data.balls;
};
