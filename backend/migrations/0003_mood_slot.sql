-- Add time-of-day slot (morning / noon / evening) to support 3 mood drops per day
ALTER TABLE mood_entries ADD COLUMN slot TEXT NOT NULL DEFAULT 'morning';
CREATE INDEX IF NOT EXISTS idx_mood_user_date_slot
  ON mood_entries (couple_id, user_id, entry_date, slot);
