-- Create cards table with SINGLE_TABLE inheritance
CREATE TABLE IF NOT EXISTS cards (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dtype VARCHAR(10) NOT NULL,
    api_id VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(200) NOT NULL,
    image_url_small VARCHAR(500),
    image_url_large VARCHAR(500),
    set_code VARCHAR(20) NOT NULL,
    set_name VARCHAR(100),
    supertype VARCHAR(20) NOT NULL,
    -- PokemonCard fields
    hp INTEGER,
    stage VARCHAR(20),
    evolves_from VARCHAR(100),
    is_ex BOOLEAN DEFAULT FALSE,
    is_mega BOOLEAN DEFAULT FALSE,
    pokemon_type VARCHAR(20),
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

-- Create card_subtypes junction table
CREATE TABLE IF NOT EXISTS card_subtypes (
    card_id UUID NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
    subtype VARCHAR(50) NOT NULL,
    PRIMARY KEY (card_id, subtype)
);

-- Create attacks table
CREATE TABLE IF NOT EXISTS attacks (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    base_damage INTEGER DEFAULT 0,
    effect_text TEXT,
    pokemon_card_id UUID NOT NULL REFERENCES cards(id) ON DELETE CASCADE
);

-- Create attack_energy_costs junction table
CREATE TABLE IF NOT EXISTS attack_energy_costs (
    attack_id BIGINT NOT NULL REFERENCES attacks(id) ON DELETE CASCADE,
    energy_type VARCHAR(20) NOT NULL
);

-- Create abilities table
CREATE TABLE IF NOT EXISTS abilities (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    ability_type VARCHAR(50),
    effect_text TEXT,
    pokemon_card_id UUID NOT NULL REFERENCES cards(id) ON DELETE CASCADE
);

-- Create indexes for common queries
CREATE INDEX IF NOT EXISTS idx_cards_api_id ON cards(api_id);
CREATE INDEX IF NOT EXISTS idx_cards_set_code ON cards(set_code);
CREATE INDEX IF NOT EXISTS idx_cards_supertype ON cards(supertype);
CREATE INDEX IF NOT EXISTS idx_cards_name ON cards(name);
