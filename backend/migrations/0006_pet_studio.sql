ALTER TABLE couple_pet ADD COLUMN hunger INTEGER NOT NULL DEFAULT 80;
ALTER TABLE couple_pet ADD COLUMN energy INTEGER NOT NULL DEFAULT 85;
ALTER TABLE couple_pet ADD COLUMN coins INTEGER NOT NULL DEFAULT 50;
ALTER TABLE couple_pet ADD COLUMN accessory TEXT NOT NULL DEFAULT 'none';
ALTER TABLE couple_pet ADD COLUMN room_theme TEXT NOT NULL DEFAULT 'lavender';
ALTER TABLE couple_pet ADD COLUMN unlocked_items_json TEXT NOT NULL DEFAULT '["none","ribbon","lavender","sakura"]';

CREATE TABLE IF NOT EXISTS pet_logs (
  id TEXT PRIMARY KEY,
  couple_id TEXT NOT NULL,
  user_id TEXT NOT NULL,
  user_name TEXT NOT NULL,
  action TEXT NOT NULL,
  detail TEXT NOT NULL,
  created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_pet_logs_couple ON pet_logs(couple_id, created_at DESC);
