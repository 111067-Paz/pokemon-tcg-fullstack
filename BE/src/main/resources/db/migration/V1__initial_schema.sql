-- 1. Users
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);

-- 2. Decks
CREATE TABLE IF NOT EXISTS decks (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    owner_id BIGINT NOT NULL,
    is_valid BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    CONSTRAINT fk_decks_owner FOREIGN KEY (owner_id) REFERENCES users(id)
);

-- 3. Cards (SINGLE_TABLE inheritance)
CREATE TABLE IF NOT EXISTS cards (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dtype VARCHAR(31) NOT NULL,
    api_id VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(200) NOT NULL,
    image_url_small VARCHAR(500),
    image_url_large VARCHAR(500),
    set_code VARCHAR(20) NOT NULL,
    set_name VARCHAR(100),
    supertype VARCHAR(20) NOT NULL,
    
    -- PokemonCard fields
    hp INTEGER,
    stage VARCHAR(255),
    pokemon_type VARCHAR(20),
    evolves_from VARCHAR(100),
    is_ex BOOLEAN,
    is_mega BOOLEAN,
    retreat_cost INTEGER,
    weakness VARCHAR(20),
    weakness_mult INTEGER,
    resistance VARCHAR(20),
    resistance_value INTEGER,
    
    -- EnergyCard fields
    energy_type VARCHAR(20),
    is_basic BOOLEAN,
    
    -- TrainerCard fields
    trainer_subtype VARCHAR(20),
    effect_text TEXT
);

CREATE INDEX IF NOT EXISTS idx_cards_api_id ON cards(api_id);
CREATE INDEX IF NOT EXISTS idx_cards_set_code ON cards(set_code);
CREATE INDEX IF NOT EXISTS idx_cards_supertype ON cards(supertype);
CREATE INDEX IF NOT EXISTS idx_cards_name ON cards(name);

-- 4. Deck Cards (Join table)
CREATE TABLE IF NOT EXISTS deck_cards (
    id BIGSERIAL PRIMARY KEY,
    deck_id BIGINT NOT NULL,
    card_api_id VARCHAR(50) NOT NULL,
    quantity INTEGER NOT NULL,
    CONSTRAINT fk_deck_cards_deck FOREIGN KEY (deck_id) REFERENCES decks(id),
    CONSTRAINT uk_deck_cards_deck_card UNIQUE (deck_id, card_api_id)
);

-- 5. Card Subtypes
CREATE TABLE IF NOT EXISTS card_subtypes (
    card_id UUID NOT NULL,
    subtype VARCHAR(50) NOT NULL,
    PRIMARY KEY (card_id, subtype),
    CONSTRAINT fk_card_subtypes_card FOREIGN KEY (card_id) REFERENCES cards(id) ON DELETE CASCADE
);

-- 6. Attacks
CREATE TABLE IF NOT EXISTS attacks (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    base_damage INTEGER DEFAULT 0,
    effect_text TEXT,
    pokemon_card_id UUID NOT NULL,
    CONSTRAINT fk_attacks_pokemon FOREIGN KEY (pokemon_card_id) REFERENCES cards(id) ON DELETE CASCADE
);

-- 7. Attack Energy Costs
CREATE TABLE IF NOT EXISTS attack_energy_costs (
    attack_id BIGINT NOT NULL,
    energy_type VARCHAR(20) NOT NULL,
    CONSTRAINT fk_attack_energy_costs_attack FOREIGN KEY (attack_id) REFERENCES attacks(id) ON DELETE CASCADE
);

-- 8. Abilities
CREATE TABLE IF NOT EXISTS abilities (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    ability_type VARCHAR(50),
    effect_text TEXT,
    pokemon_card_id UUID NOT NULL,
    CONSTRAINT fk_abilities_pokemon FOREIGN KEY (pokemon_card_id) REFERENCES cards(id) ON DELETE CASCADE
);

-- 9. Matches
CREATE TABLE IF NOT EXISTS matches (
    id BIGSERIAL PRIMARY KEY,
    status VARCHAR(255) NOT NULL,
    player_1_id BIGINT NOT NULL,
    player_2_id BIGINT,
    deck_1_id BIGINT NOT NULL,
    deck_2_id BIGINT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    version INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT fk_matches_player1 FOREIGN KEY (player_1_id) REFERENCES users(id),
    CONSTRAINT fk_matches_player2 FOREIGN KEY (player_2_id) REFERENCES users(id),
    CONSTRAINT fk_matches_deck1 FOREIGN KEY (deck_1_id) REFERENCES decks(id),
    CONSTRAINT fk_matches_deck2 FOREIGN KEY (deck_2_id) REFERENCES decks(id)
);

-- 10. Game Logs
CREATE TABLE IF NOT EXISTS game_logs (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL,
    action_type VARCHAR(255) NOT NULL,
    player_id BIGINT,
    description VARCHAR(1000),
    timestamp TIMESTAMP NOT NULL
);

-- 11. Game Snapshots
CREATE TABLE IF NOT EXISTS game_snapshots (
    id BIGSERIAL PRIMARY KEY,
    match_id BIGINT NOT NULL,
    snapshot_data TEXT NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    version INTEGER NOT NULL DEFAULT 0
);
