-- Add optional per-phase overrides JSON so users can update any cycle phase(s) individually while leaving untouched phases at automatic defaults
ALTER TABLE cycle_profiles ADD COLUMN phase_overrides_json TEXT NOT NULL DEFAULT '{}';
