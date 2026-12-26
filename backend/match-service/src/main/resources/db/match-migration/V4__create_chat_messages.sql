CREATE TABLE chat_messages (
  id UUID PRIMARY KEY,
  match_id VARCHAR(80) NOT NULL REFERENCES match_state(match_id),
  user_id UUID NOT NULL,
  user_name VARCHAR(100) NOT NULL,
  text VARCHAR(300) NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX chat_messages_match_created_idx ON chat_messages(match_id, created_at);
