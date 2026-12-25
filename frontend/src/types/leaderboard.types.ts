export type LeaderboardEntry = {
  userId: string;
  name: string;
  points: number;
  rank: number;
};

export type LeaderboardResponse = {
  entries: LeaderboardEntry[];
};
