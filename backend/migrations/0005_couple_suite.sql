ALTER TABLE cycle_profiles ADD COLUMN share_symptoms INTEGER NOT NULL DEFAULT 1;

CREATE TABLE IF NOT EXISTS daily_questions (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  question_date TEXT NOT NULL,
  question_text TEXT NOT NULL,
  user1_answer TEXT NOT NULL DEFAULT '',
  user2_answer TEXT NOT NULL DEFAULT '',
  updated_at INTEGER NOT NULL,
  UNIQUE(couple_id, question_date)
);
CREATE INDEX IF NOT EXISTS idx_daily_questions_couple_date ON daily_questions(couple_id, question_date DESC);

CREATE TABLE IF NOT EXISTS locket_photos (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  sender_id TEXT NOT NULL,
  image_key TEXT NOT NULL,
  caption TEXT NOT NULL DEFAULT '',
  reactions_json TEXT NOT NULL DEFAULT '{}',
  created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_locket_couple_created ON locket_photos(couple_id, created_at DESC);

CREATE TABLE IF NOT EXISTS memories (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  author_id TEXT NOT NULL,
  title TEXT NOT NULL,
  memory_date TEXT NOT NULL,
  image_key TEXT NOT NULL DEFAULT '',
  note TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_memories_couple_date ON memories(couple_id, memory_date DESC);

CREATE TABLE IF NOT EXISTS couple_events (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  author_id TEXT NOT NULL,
  title TEXT NOT NULL,
  event_date TEXT NOT NULL,
  event_type TEXT NOT NULL DEFAULT 'date',
  note TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_events_couple_date ON couple_events(couple_id, event_date ASC);

CREATE TABLE IF NOT EXISTS couple_pet (
  couple_id TEXT PRIMARY KEY,
  pet_name TEXT NOT NULL DEFAULT 'Mochi',
  pet_type TEXT NOT NULL DEFAULT 'cat',
  xp INTEGER NOT NULL DEFAULT 0,
  level INTEGER NOT NULL DEFAULT 1,
  happiness INTEGER NOT NULL DEFAULT 80,
  last_fed_by TEXT NOT NULL DEFAULT '',
  last_fed_at INTEGER NOT NULL DEFAULT 0,
  streak_days INTEGER NOT NULL DEFAULT 1,
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS love_coupons (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  creator_id TEXT NOT NULL,
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  emoji TEXT NOT NULL DEFAULT '🎟️',
  is_redeemed INTEGER NOT NULL DEFAULT 0,
  redeemed_by TEXT NOT NULL DEFAULT '',
  redeemed_at INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_coupons_couple_created ON love_coupons(couple_id, created_at DESC);
