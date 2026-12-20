-- Fallback media storage in D1 (zero egress fees, no credit card required)
-- Used automatically when R2 binding (MEDIA) is not configured.

CREATE TABLE IF NOT EXISTS media_blobs (
  key TEXT PRIMARY KEY,
  content_type TEXT NOT NULL,
  data_base64 TEXT NOT NULL,
  created_at INTEGER NOT NULL
);
