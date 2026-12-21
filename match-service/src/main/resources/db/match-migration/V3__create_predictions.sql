CREATE TABLE predictions (
  id UUID PRIMARY KEY,
  user_id UUID NOT NULL,
  user_name VARCHAR(100) NOT NULL,
  match_id VARCHAR(80) NOT NULL REFERENCES match_state(match_id),
  cycle INTEGER NOT NULL,
  innings INTEGER NOT NULL,
  over_number INTEGER NOT NULL,
  bucket VARCHAR(10) NOT NULL CHECK (bucket IN ('0-5', '6-10', '11+')),
  points INTEGER NOT NULL DEFAULT 0,
  scored BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  scored_at TIMESTAMP WITH TIME ZONE,
  CONSTRAINT uk_prediction_per_user_over UNIQUE(user_id, match_id, cycle, innings, over_number)
);
CREATE TABLE leaderboard_totals (
  user_id UUID NOT NULL,
  match_id VARCHAR(80) NOT NULL REFERENCES match_state(match_id),
  user_name VARCHAR(100) NOT NULL,
  total_points INTEGER NOT NULL DEFAULT 0,
  achieved_at TIMESTAMP WITH TIME ZONE NOT NULL,
  PRIMARY KEY(user_id, match_id)
);
