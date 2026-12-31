-- Irregular cycle tracking, real period episodes (start/end), upcoming period status overrides & rich menstrual self-care logs
ALTER TABLE cycle_profiles ADD COLUMN last_period_end TEXT NOT NULL DEFAULT '';
ALTER TABLE cycle_profiles ADD COLUMN period_is_active INTEGER NOT NULL DEFAULT 0;
ALTER TABLE cycle_profiles ADD COLUMN expected_next_override TEXT NOT NULL DEFAULT '';
ALTER TABLE cycle_profiles ADD COLUMN irregular_mode INTEGER NOT NULL DEFAULT 1;
ALTER TABLE cycle_profiles ADD COLUMN cycle_variation_days INTEGER NOT NULL DEFAULT 3;
ALTER TABLE cycle_profiles ADD COLUMN cycle_factors_json TEXT NOT NULL DEFAULT '[]';

ALTER TABLE cycle_logs ADD COLUMN pain_level INTEGER NOT NULL DEFAULT 0;
ALTER TABLE cycle_logs ADD COLUMN mood_tags_json TEXT NOT NULL DEFAULT '[]';
ALTER TABLE cycle_logs ADD COLUMN factors_json TEXT NOT NULL DEFAULT '[]';
ALTER TABLE cycle_logs ADD COLUMN water_cups INTEGER NOT NULL DEFAULT 0;
ALTER TABLE cycle_logs ADD COLUMN pad_changes INTEGER NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS cycle_periods (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  start_date TEXT NOT NULL,
  end_date TEXT NOT NULL DEFAULT '',
  cycle_length_days INTEGER NOT NULL DEFAULT 0,
  period_length_days INTEGER NOT NULL DEFAULT 0,
  factors_json TEXT NOT NULL DEFAULT '[]',
  note TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL,
  UNIQUE(couple_id, start_date)
);

CREATE INDEX IF NOT EXISTS idx_cycle_periods_couple_start
  ON cycle_periods (couple_id, start_date DESC);
