-- Add name column to matches table to allow custom room names if not exists.
ALTER TABLE matches
    ADD COLUMN IF NOT EXISTS name VARCHAR(255);
