export type Match = {
  id: string;
  homeTeam: string;
  awayTeam: string;
  completed: boolean;
  cycle: number;
  wickets: number;
  overs: string;
  runs: number;
  innings: number;
};

export type Ball = {
  type: "ball";
  matchId: string;
  cycle: number;
  seq: number;
  innings: number;
  over: number;
  ball: number;
  legal: boolean;
  striker: string;
  nonStriker: string;
  bowler: string;
  runsOffBat: number;
  extras: {
    type: string;
    runs: number;
  };
  totalRuns: number;
  wicket: {
    kind: string;
    playerOut: string;
    fielder: string | null;
  } | null;
  score: {
    runs: number;
    wickets: number;
    overs: string;
    runRate: number;
    target: number | null;
  };
  createdAt: string;
};
