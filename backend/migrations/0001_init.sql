-- HIEULY Couple App D1 Schema (SQLite)

CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  google_sub TEXT UNIQUE NOT NULL,
  email TEXT UNIQUE NOT NULL,
  full_name TEXT NOT NULL,
  nickname TEXT NOT NULL DEFAULT '',
  avatar_url TEXT NOT NULL DEFAULT '',
  couple_id TEXT,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS couples (
  id TEXT PRIMARY KEY,
  invite_code TEXT UNIQUE NOT NULL,
  user1_id TEXT NOT NULL,
  user2_id TEXT,
  is_locked INTEGER NOT NULL DEFAULT 0,
  love_start_date TEXT NOT NULL,
  nickname_for_user1 TEXT NOT NULL DEFAULT '',
  nickname_for_user2 TEXT NOT NULL DEFAULT '',
  chat_theme TEXT NOT NULL DEFAULT 'lavender_cloud',
  vanish_mode INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS mood_entries (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  user_id TEXT NOT NULL,
  mood_type TEXT NOT NULL,
  note TEXT NOT NULL DEFAULT '',
  entry_date TEXT NOT NULL,
  month_key TEXT NOT NULL,
  pos_x REAL NOT NULL,
  rotation REAL NOT NULL,
  created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_mood_couple_month
  ON mood_entries (couple_id, month_key, created_at);

CREATE TABLE IF NOT EXISTS wishlist_items (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  owner_id TEXT NOT NULL,
  tab_type TEXT NOT NULL DEFAULT 'like',
  title TEXT NOT NULL,
  price_text TEXT NOT NULL DEFAULT '',
  product_url TEXT NOT NULL DEFAULT '',
  image_url TEXT NOT NULL DEFAULT '',
  note TEXT NOT NULL DEFAULT '',
  is_fulfilled INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_wishlist_couple_owner_tab
  ON wishlist_items (couple_id, owner_id, tab_type, created_at);

CREATE TABLE IF NOT EXISTS chat_messages (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  sender_id TEXT NOT NULL,
  msg_type TEXT NOT NULL DEFAULT 'text',
  content TEXT NOT NULL DEFAULT '',
  media_key TEXT NOT NULL DEFAULT '',
  reply_to_id TEXT,
  reactions_json TEXT NOT NULL DEFAULT '{}',
  is_pinned INTEGER NOT NULL DEFAULT 0,
  is_vanish INTEGER NOT NULL DEFAULT 0,
  is_edited INTEGER NOT NULL DEFAULT 0,
  is_unsent INTEGER NOT NULL DEFAULT 0,
  seen_at INTEGER,
  created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_chat_couple_created
  ON chat_messages (couple_id, created_at);

CREATE TABLE IF NOT EXISTS cycle_profiles (
  couple_id TEXT PRIMARY KEY,
  tracker_user_id TEXT NOT NULL,
  last_period_start TEXT NOT NULL,
  cycle_length INTEGER NOT NULL DEFAULT 28,
  period_length INTEGER NOT NULL DEFAULT 5,
  luteal_length INTEGER NOT NULL DEFAULT 14,
  partner_reminders INTEGER NOT NULL DEFAULT 1,
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS cycle_logs (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  log_date TEXT NOT NULL,
  flow_level INTEGER NOT NULL DEFAULT 0,
  symptoms_json TEXT NOT NULL DEFAULT '[]',
  note TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_cycle_logs_couple_date
  ON cycle_logs (couple_id, log_date);

CREATE TABLE IF NOT EXISTS screen_notes (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  author_id TEXT NOT NULL,
  image_key TEXT NOT NULL,
  strokes_json TEXT NOT NULL DEFAULT '[]',
  caption TEXT NOT NULL DEFAULT '',
  bg_style TEXT NOT NULL DEFAULT 'lavender',
  created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_screen_notes_couple_created
  ON screen_notes (couple_id, created_at);
