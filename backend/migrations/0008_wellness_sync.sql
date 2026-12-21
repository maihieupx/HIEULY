CREATE TABLE IF NOT EXISTS wellness_daily (
  couple_id TEXT NOT NULL,
  user_id TEXT NOT NULL,
  stat_date TEXT NOT NULL,
  screen_time_minutes INTEGER NOT NULL DEFAULT 0,
  top_apps_json TEXT NOT NULL DEFAULT '[]',
  steps INTEGER NOT NULL DEFAULT 0,
  sleep_minutes INTEGER NOT NULL DEFAULT 0,
  health_source TEXT NOT NULL DEFAULT '',
  updated_at INTEGER NOT NULL,
  PRIMARY KEY (couple_id, user_id, stat_date)
);
CREATE INDEX IF NOT EXISTS idx_wellness_couple_date ON wellness_daily(couple_id, stat_date DESC);
