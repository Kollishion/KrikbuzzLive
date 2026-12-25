export type LeaderboardEntry = {
  userId: string;
  name: string;
  points: number;
  rank: number;
};

export type LeaderboardResponse = {
  entries: LeaderboardEntry[];
};

export type PredictionBucket = "0-5" | "6-10" | "11+";

export type PredictionRequest = {
  innings: number;
  over: number;
  bucket: PredictionBucket;
};

export type PredictionReceipt = PredictionRequest & {
  id: string;
  matchId: string;
  cycle: number;
};
