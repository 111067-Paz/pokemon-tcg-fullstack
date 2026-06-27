-- Enforce referential integrity for the append-only game history tables.
-- Until now, match_id on game_logs/game_snapshots was a plain BIGINT NOT NULL
-- with no FK, unlike every other child table in this schema (attacks, abilities,
-- deck_cards, matches itself). Deleting a match (MatchServiceImpl.deleteMatch)
-- could silently orphan rows in both tables. ON DELETE CASCADE matches the same
-- pattern already used for cards -> attacks/abilities/card_subtypes, since these
-- rows are meaningless without their parent match.

-- Existing data may already contain orphaned rows (e.g. logs/snapshots whose
-- match was deleted before this constraint existed). They have no parent to
-- interpret them against, so they are removed before the constraint is added,
-- otherwise the ALTER TABLE below fails on any pre-existing orphan.
DELETE FROM game_logs WHERE match_id NOT IN (SELECT id FROM matches);
DELETE FROM game_snapshots WHERE match_id NOT IN (SELECT id FROM matches);

ALTER TABLE game_logs
    ADD CONSTRAINT fk_game_logs_match FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE;

ALTER TABLE game_snapshots
    ADD CONSTRAINT fk_game_snapshots_match FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE;
