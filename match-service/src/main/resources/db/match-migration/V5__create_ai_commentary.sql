CREATE TABLE ai_commentary (
  match_id VARCHAR(80) NOT NULL REFERENCES match_state(match_id),
  seq BIGINT NOT NULL,
  text VARCHAR(500) NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  PRIMARY KEY(match_id, seq)
);
