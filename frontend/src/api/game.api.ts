import client from "./client";
import type {
  LeaderboardResponse,
  PredictionReceipt,
  PredictionRequest,
} from "../types/game.types";

export const getLeaderboard = async (
  matchId: string,
): Promise<LeaderboardResponse> => {
  const { data } = await client.get<LeaderboardResponse>(
    `/matches/${matchId}/leaderboard`,
  );

  return data;
};

export const submitPrediction = async (
  matchId: string,
  request: PredictionRequest,
): Promise<PredictionReceipt> => {
  const { data } = await client.post<PredictionReceipt>(
    `/matches/${matchId}/predictions`,
    request,
  );

  return data;
};
