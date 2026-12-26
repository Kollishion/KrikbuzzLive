CREATE TABLE match_outbox (
  match_id VARCHAR(80) NOT NULL REFERENCES match_state(match_id),
  seq BIGINT NOT NULL,
  event_id VARCHAR(120) NOT NULL UNIQUE,
  event_kind VARCHAR(40) NOT NULL,
  payload TEXT NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  sent_at TIMESTAMP WITH TIME ZONE,
  attempts INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (match_id, seq)
);
CREATE INDEX match_outbox_pending_idx ON match_outbox(match_id, sent_at, seq);
