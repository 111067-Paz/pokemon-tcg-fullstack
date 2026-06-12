DELETE FROM attack_energy_costs WHERE attack_id IN (
    SELECT id FROM attacks WHERE pokemon_card_id NOT IN (
        SELECT id FROM cards WHERE api_id IN (SELECT card_api_id FROM deck_cards)
    )
);
DELETE FROM attacks WHERE pokemon_card_id NOT IN (
    SELECT id FROM cards WHERE api_id IN (SELECT card_api_id FROM deck_cards)
);
DELETE FROM abilities WHERE pokemon_card_id NOT IN (
    SELECT id FROM cards WHERE api_id IN (SELECT card_api_id FROM deck_cards)
);
DELETE FROM card_subtypes WHERE card_id NOT IN (
    SELECT id FROM cards WHERE api_id IN (SELECT card_api_id FROM deck_cards)
);
DELETE FROM cards WHERE api_id NOT IN (
    SELECT card_api_id FROM deck_cards
);
