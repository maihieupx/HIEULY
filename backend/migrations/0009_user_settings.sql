CREATE TABLE IF NOT EXISTS user_settings (
  user_id TEXT PRIMARY KEY,
  appearance_json TEXT NOT NULL DEFAULT '{}',
  wallpaper_key TEXT NOT NULL DEFAULT '',
  widget_bg_key TEXT NOT NULL DEFAULT '',
  updated_at INTEGER NOT NULL DEFAULT 0
);
