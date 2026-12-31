CREATE TABLE IF NOT EXISTS review_events (
  doc_id TEXT NOT NULL,
  revision INTEGER NOT NULL CHECK (revision > 0),
  content_version TEXT NOT NULL CHECK (length(content_version) = 64),
  status TEXT NOT NULL CHECK (status IN ('unreviewed','in_progress','approved','needs_changes','needs_more_review','rejected')),
  feedback TEXT NOT NULL CHECK (length(feedback) <= 20000),
  updated_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ','now')),
  request_id TEXT NOT NULL UNIQUE,
  PRIMARY KEY (doc_id, revision)
);
CREATE INDEX IF NOT EXISTS review_events_recent ON review_events(updated_at DESC, doc_id, revision DESC);
