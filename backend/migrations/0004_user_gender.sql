-- Add gender column ('female' | 'male' | '') to enforce female-only cycle & symptom input
ALTER TABLE users ADD COLUMN gender TEXT NOT NULL DEFAULT '';
