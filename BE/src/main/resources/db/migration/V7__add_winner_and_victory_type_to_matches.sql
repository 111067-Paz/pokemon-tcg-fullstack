-- Persist the match result on the relational `matches` table.
-- Until now, who won and how (winnerId/victoryType from GameState) only existed
-- inside the JSON blob in game_snapshots, with no SQL-queryable column on
-- matches. That makes a ranking/match-history feature (querying "matches won
-- by user X") impossible without parsing JSON for every row. winner_id is
-- nullable: a SUDDEN_DEATH match has no winner.
ALTER TABLE matches
    ADD COLUMN winner_id BIGINT,
    ADD COLUMN victory_type VARCHAR(30);

ALTER TABLE matches
    ADD CONSTRAINT fk_matches_winner FOREIGN KEY (winner_id) REFERENCES users(id);
