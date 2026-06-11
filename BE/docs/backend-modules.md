# Backend Modules

## Backend Foundation
Spring Boot application bootstrap, configuration, shared constants, health endpoint (`GET /api/health`),
and global exception handling via `GlobalExceptionHandler`.

## Card Catalog
Handles the local card cache and automatic import of the mandatory set `xy1` from `pokemontcg.io v2`
on application startup (if the cards table is empty).
Exposes endpoints to search and retrieve cards from the local database.
The `external/` package is the **only** module allowed to call the pokemontcg.io API.

Card entity uses `SINGLE_TABLE` inheritance with a `dtype` discriminator column.
This avoids costly UNION queries in PostgreSQL when searching cards across supertypes
(e.g. searching by name regardless of whether the card is a Pokemon, Energy, or Trainer).

## Player Management
Player creation, lookup by ID, and listing.
Stores players in the `users` table with username, email, and password hash.

## Deck Builder
Full deck CRUD: create, read, update, delete decks and their cards per player.
Deck validation enforcing all official rules (RF-04):
- Exactly 60 cards.
- Maximum 4 copies by card name.
- Basic Energy cards have no copy limit.
- Maximum 1 Ace Spec card.
- At least 1 Basic Pokemon.

Validation errors must be descriptive and actionable (RNF-06).
Validation runs in `validators/DeckValidatorService` — isolated from CRUD logic.

## Match Management
Match lifecycle management: create, join, and track matches through all states
(WAITING → SETUP → ACTIVE → FINISHED).
Validates that both players have valid decks before allowing a match to start.
Exposes the lobby: list of available matches.

## Persistence and Event Logs
Full game state JSON snapshots (`GameSnapshot`) persisted after every relevant action.
These snapshots are sufficient to fully reconstruct the match at any point without data loss.
Immutable game event logs (`GameLog`) recording every action with turn number, player, action type,
JSON payload, human-readable description, and timestamp.
The log is the source for audit, match review, and player reconnection.

## Concurrency Protection
`Match` and `GameSnapshot` entities carry a `@Version int version` field (JPA optimistic locking).
If two actions arrive simultaneously (e.g. both players confirm "Ready" at the same millisecond
during SETUP), the second transaction throws `OptimisticLockException`, which is caught and
wrapped as `ConcurrentActionException` (HTTP 409). The client should retry the action.

## Typed Action DTOs
Game actions sent by clients via WebSocket use a polymorphic DTO hierarchy with Jackson
`@JsonTypeInfo` and `@JsonSubTypes` on the `actionType` discriminator field.
Each action type deserializes directly into its own typed class
(e.g. `AttachEnergyRequest`, `RetreatPokemonRequest`).
This eliminates `Map<String, Object>` payloads and produces accurate Swagger/OpenAPI documentation,
which is a mandatory deliverable (RNF-02).

## Game Engine Core
Isolated game engine in `services/game/engine/GameEngine`.
`GameEngine` is the **sole entry point** for all game logic (Facade pattern).
Uses plain Java models only — no dependencies on repositories, JPA entities, WebSockets, or external APIs.
Validates every action via `RuleValidator` before applying it.
Returns a `GameResult` containing the updated state and a list of events for the WebSocket layer.

Turn phase logic uses the **State pattern**: `TurnPhaseState` interface with four concrete
implementations, one per phase (`DrawPhaseState`, `MainPhaseState`, `AttackPhaseState`,
`BetweenTurnsPhaseState`). Each implementation declares which actions are valid in that phase.
`RuleValidator` delegates to the active phase state — no switch statements needed.

Card effects use the **Strategy pattern**: `CardEffectStrategy` interface resolved at runtime
per card via `CardEffectStrategyResolver`. Each Trainer card effect or Ability effect is
encapsulated in its own strategy class (`HealStrategy`, `SearchDeckStrategy`, etc.).
`GameActionDispatcher` never switches on card names or subtypes directly.

## In-Memory Game State Models
Plain Java classes (not JPA entities) representing the full match state in memory:
- `GameState`: complete match state.
- `PlayerState`: per-player hand, deck, discard pile, prize cards, active Pokemon, bench, mulligan count.
- `PokemonInPlay`: Pokemon on the board with HP, damage counters, attached energies, tool, conditions, and turn entered.
- `TurnFlags`: per-turn action flags (hasDrawn, hasAttachedEnergy, hasRetreated, hasPlayedSupporter, hasPlayedStadium, hasAttacked).

## Setup and Turn Management
Initial setup flow: shuffle decks, draw 7 cards, mulligan processing, prize card separation (6 cards),
Active Pokemon and Bench placement, coin flip for first player.
Turn phase management: DRAW → MAIN → ATTACK → BETWEEN_TURNS using the TurnPhaseState pattern.
Starting player skips draw on their first turn.
Deck-empty on draw = loss.

## Attack Resolution Chain
10-step Chain of Responsibility pipeline (exact order mandatory):
1. Energy validation
2. Confusion check (coin flip)
3. Target selection
4. Pre-attack requirements
5. Attack modifiers
6. Damage calculation
7. Post-damage effects
8. Knockout check
9. Victory check
10. End turn

## Damage Calculator
Exact calculation order (mandatory):
1. Base damage
2. Attacker modifiers
3. Weakness × 2
4. Resistance − 20
5. Defender modifiers
6. Minimum 0 (applied last)

Converts final damage to damage counters: 1 counter per 10 damage points.

## Knockout and Victory
Knockout: `damageCounters * 10 >= HP` → discard Pokemon and attached cards.
Opponent takes 1 Prize card (2 if knocked out Pokemon is EX).
If owner has no Bench Pokemon → owner loses.

Victory conditions:
- Player takes last Prize card.
- Opponent has no Pokemon in play.
- Player must draw but deck is empty.
- Sudden Death: both conditions triggered simultaneously → new match with 1 Prize card each.

## Special Conditions
ASLEEP, BURNED, CONFUSED, PARALYZED, POISONED.
ASLEEP / CONFUSED / PARALYZED are mutually exclusive — newest replaces previous.
BURNED and POISONED are independent — can coexist with any condition.

Between-turns processing in fixed order (mandatory):
1. POISONED → +1 damage counter
2. BURNED → coin flip: TAILS → +2 damage counters
3. ASLEEP → coin flip: HEADS → wake up
4. PARALYZED → removed automatically

All conditions removed on retreat or evolution.

## WebSockets
STOMP over SockJS endpoint at `/ws`.
State synchronization to both clients after every valid action.
Per-player private topics to send safe views (own hand visible, opponent hand hidden).
Session tracking and reconnection: on reconnect, latest snapshot is loaded and sent to the player.
The `websocket` module depends on game module output.
The `game` module must NOT depend on `websocket`.

## Safe State Views
The backend always produces safe per-player views before sending state to clients.
Own hand: fully visible.
Opponent hand: count only — never card contents.
Deck order: count only — never revealed.
Prize card contents: hidden until game rules reveal them.
Board, discard pile, damage counters, and conditions: visible to both players.

## Test Coverage

| Component | Required coverage |
|-----------|------------------|
| Global project | ≥ 80% |
| RuleValidator | ≥ 90% |
| DamageCalculator | ≥ 90% |
| StatusEffectManager | ≥ 90% |

Coverage is enforced via JaCoCo and reported as a mandatory deliverable.
Each `TurnPhaseState` implementation must be tested independently.
Each `CardEffectStrategy` implementation must be tested independently.
Mandatory integration tests: full match, multiple mulligans, evolution, knockout, victory.
Mandatory E2E test: create deck → join match → execute one complete turn.