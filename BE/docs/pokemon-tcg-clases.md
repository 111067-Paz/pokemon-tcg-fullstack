# Pokémon TCG — Project Class Specification

*This document describes the base classes needed to implement the Pokémon Trading Card Game (TCG).*
*Each class includes attributes, methods, and associated responsibilities according to the XY1 ruleset.*

---

## Class "Match"

*The `Match` class represents the full state of a match between two players.*
*It holds both players, their decks, match status, and the event history.*

### Attributes:
- `id (Long)`: Unique match identifier.
- `player1 (User)`: First player of the match.
- `player2 (User)`: Second player (nullable until they join).
- `deck1 (Deck)`: First player's deck.
- `deck2 (Deck)`: Second player's deck (nullable).
- `status (GameStatus)`: Current match status (WAITING, SETUP, ACTIVE, FINISHED).
- `createdAt (LocalDateTime)`: Match creation timestamp.
- `startedAt (LocalDateTime)`: Match start timestamp (nullable).
- `finishedAt (LocalDateTime)`: Match end timestamp (nullable).
- `updatedAt (LocalDateTime)`: Last update timestamp — updated on every action to trigger the @Version bump.
- `winnerId (Long)`: Winner's user ID (nullable).
- `version (int)`: @Version for JPA optimistic locking — prevents race conditions when two players send simultaneous actions.

### Methods (in MatchService):
- `createMatch(Long userId, CreateMatchRequest req)`: Creates a new match.
- `joinMatch(Long matchId, Long userId, JoinMatchRequest req)`: Allows a second player to join.
- `getAvailableMatches()`: Lists matches in WAITING status.
- `getMatch(Long matchId)`: Retrieves match data by ID.
- `getMatchEvents(Long matchId)`: Retrieves the immutable event history of a match.

---

## Class "GameState"

*The `GameState` class represents the complete state of a match in memory during execution.*
*It is NOT a JPA entity — it lives in memory and is persisted as JSON in GameSnapshot after each relevant action (RF-05).*

### Attributes:
- `matchId (Long)`: ID of the match this state belongs to.
- `status (GameStatus)`: Current match status.
- `turnNumber (int)`: Current turn number.
- `activePlayerId (Long)`: ID of the player whose turn it is.
- `turnPhase (TurnPhase)`: Current turn phase (DRAW, MAIN, ATTACK, BETWEEN_TURNS).
- `player1State (PlayerState)`: First player's in-memory state.
- `player2State (PlayerState)`: Second player's in-memory state.
- `stadiumCard (CardDTO)`: Active stadium card on the shared board (nullable).
- `turnFlags (TurnFlags)`: Tracks per-turn limited actions (energy attached, retreated, etc.).
- `isFirstTurnOfGame (boolean)`: Indicates the first turn of the game (skip draw, block attack).

### Methods (in GameEngine):
- `processAction(GameState currentState, Long playerId, GameAction action)`: Computes the new state from an action. Does not persist — only returns the result.

---

## Class "MatchPlayService" (Imperative Shell)

*Orchestrates all I/O around the pure GameEngine.*
*The only class that connects the game rules engine to the database and WebSockets.*
*Pattern: Functional Core (GameEngine) / Imperative Shell (MatchPlayService).*

### Methods (in services/):
- `handleAction(Long matchId, Long playerId, GameActionRequest request)`: Loads the latest snapshot, calls GameEngine, saves the result, and publishes events via WebSocket.

---

## Class "PlayerState"

*Represents the complete state of a player during an active match.*
*Holds their hand, in-play deck, discard pile, prize cards, active Pokemon, and bench.*

### Attributes:
- `userId (Long)`: Player's user ID.
- `hand (List<CardDTO>)`: Cards in the player's hand.
- `deck (Deque<CardDTO>)`: In-play deck as a stack structure (ArrayDeque). Index 0 is the top. Use `poll()` to draw, `push()` to place on top, `peek()` to look without removing. Rationale: the deck has strict order semantics — drawing always takes from the top. Deque makes these operations explicit and O(1). Note: the persisted Deck entity in DB uses List<DeckCard> — this Deque only exists in memory during the match.
- `discardPile (List<CardDTO>)`: Discarded cards.
- `prizeCards (List<CardDTO>)`: 6 face-down prize cards (RF-01a).
- `activePokemon (PokemonInPlay)`: Active Pokemon in play (nullable).
- `bench (List<PokemonInPlay>)`: Benched Pokemon (max 5 — RF-01b).
- `mulliganCount (int)`: Number of mulligans this player has performed (RF-01a).

### Methods (in GameSetupService, GameActionDispatcher):
- `drawCard()`: Draws a card from the top of the deck (poll()).
- `discardCard(CardDTO card)`: Sends a card to the discard pile.
- `takePrizeCards(int count)`: Takes N prize cards.
- `hasPokemonInPlay()`: Returns true if the player has any Pokemon in play (active or bench).

---

## Class "PokemonInPlay"

*Represents a specific Pokemon on the board during a match.*
*Holds dynamic state: damage, special conditions, attached energies, tool, etc.*

### Attributes:
- `inPlayId (UUID)`: Unique ID of this Pokemon within the match.
- `baseCard (CardDTO)`: The Pokemon card data.
- `currentHp (int)`: Current HP of the Pokemon.
- `damageCounters (int)`: Damage counters on this Pokemon (1 counter = 10 damage — RF-01c).
- `attachedEnergies (List<CardDTO>)`: Energy cards attached to this Pokemon.
- `attachedTool (CardDTO)`: Pokemon Tool attached to this Pokemon (nullable).
- `conditions (Set<SpecialCondition>)`: Active special conditions (ASLEEP, BURNED, CONFUSED, PARALYZED, POISONED).
- `turnEnteredPlay (int)`: Turn number when this Pokemon entered play (used to validate evolution restrictions — RF-01b).
- `isActive (boolean)`: Whether this Pokemon is the Active Pokemon.

### Methods (in StatusEffectManager, KnockoutService):
- `takeDamage(int amount)`: Adds damage counters.
- `heal(int amount)`: Removes damage counters.
- `applyCondition(SpecialCondition cond)`: Applies a special condition.
- `removeAllConditions()`: Clears all conditions (on retreat or evolution — RF-01e).
- `isKnockedOut()`: Returns true if damageCounters * 10 >= currentHp.

---

## Class "TurnFlags"

*Tracks which once-per-turn limited actions have already been performed (RF-01b).*

### Attributes:
- `hasDrawn (boolean)`: Has the player already drawn a card this turn?
- `hasAttachedEnergy (boolean)`: Has the player already attached 1 energy this turn?
- `hasRetreated (boolean)`: Has the player already retreated this turn?
- `hasPlayedSupporter (boolean)`: Has the player already played 1 Supporter this turn?
- `hasPlayedStadium (boolean)`: Has the player already played 1 Stadium this turn?
- `hasAttacked (boolean)`: Has the player already attacked this turn?

### Methods (in TurnManager):
- `reset()`: Resets all flags to false at the start of a new turn.

---

## Class "Card"

*Abstract class representing any card in the game.*
*Uses SINGLE_TABLE inheritance with a dtype discriminator column.*
*Rationale: xy1 catalog is static and searches are mostly cross-type. SINGLE_TABLE avoids costly UNION queries in PostgreSQL that TABLE_PER_CLASS would generate.*

### Attributes:
- `id (UUID)`: Unique identifier.
- `dtype (String)`: Type discriminator ("POKEMON", "ENERGY", "TRAINER").
- `apiId (String)`: Unique ID from pokemontcg.io (e.g. "xy1-1").
- `name (String)`: Card name.
- `imageUrlSmall (String)`: Small image URL.
- `imageUrlLarge (String)`: Large image URL.
- `setCode (String)`: Set code (e.g. "xy1").
- `setName (String)`: Set name.
- `supertype (CardSupertype)`: Main type (POKEMON, ENERGY, TRAINER).
- `subtypes (List<String>)`: Subtypes (e.g. "Stage1", "Water", "Item").

### Methods (in CardCacheService):
- None specific — this is a data entity.

---

## Class "PokemonCard"

*Extends Card. Represents a Pokemon card with battle attributes.*

### Attributes:
- `hp (int)`: Hit points of the Pokemon.
- `stage (PokemonStage)`: Evolution stage (BASIC, STAGE_1, STAGE_2, EX, MEGA).
- `evolvesFrom (String)`: Name of the base Pokemon it evolves from (nullable).
- `isEx (boolean)`: Is a Pokemon-EX — awards 2 prize cards when knocked out (RF-02).
- `isMega (boolean)`: Is a Mega Evolution.
- `retreatCost (int)`: Number of energies required to retreat.
- `weakness (String)`: Weakness type (e.g. "Fire").
- `weaknessMult (int)`: Weakness multiplier (always 2 in the XY ruleset).
- `resistance (String)`: Resistance type (e.g. "Psychic").
- `resistanceValue (int)`: Resistance modifier (always -20 in the XY ruleset).
- `attacks (List<Attack>)`: Attacks this Pokemon can perform.
- `abilities (List<Ability>)`: Abilities this Pokemon has.

---

## Class "EnergyCard"

*Extends Card. Represents an energy card.*

### Attributes:
- `energyType (EnergyType)`: Energy type (FIRE, WATER, GRASS, LIGHTNING, PSYCHIC, FIGHTING, DARKNESS, METAL, FAIRY, DRAGON, COLORLESS).
- `isBasic (boolean)`: Is basic energy — no copy limit in a deck (RF-04).

---

## Class "TrainerCard"

*Extends Card. Represents a Trainer card.*

### Attributes:
- `trainerSubtype (TrainerSubtype)`: Subtype (ITEM, SUPPORTER, STADIUM, POKEMON_TOOL, ACE_SPEC).
- `effectText (String)`: Descriptive text of the card's effect.

---

## Class "Attack"

*Represents an attack a Pokemon can perform. Own entity with @ManyToOne to PokemonCard.*

### Attributes:
- `id (Long)`: Unique identifier.
- `name (String)`: Attack name.
- `baseDamage (int)`: Base damage of the attack.
- `effectText (String)`: Additional effect text.
- `energyCost (List<EnergyType>)`: Energies required to use this attack.
- `pokemonCard (PokemonCard)`: The Pokemon this attack belongs to.

---

## Class "Ability"

*Represents a Pokemon Ability. Own entity with @ManyToOne to PokemonCard.*

### Attributes:
- `id (Long)`: Unique identifier.
- `name (String)`: Ability name.
- `abilityType (String)`: Type of ability ("Ability" or "Ancient Trait").
- `effectText (String)`: Effect description.
- `pokemonCard (PokemonCard)`: The Pokemon this ability belongs to.

---

## Class "Deck" (Persisted Deck)

*Represents the persisted definition of a 60-card deck built by a player.*
*This class lives in the database. It is NOT used directly during a match — GameSetupService expands it into memory.*

### Attributes:
- `id (Long)`: Unique deck identifier.
- `name (String)`: Deck name.
- `owner (User)`: The player who owns this deck.
- `isValid (boolean)`: Does the deck pass all validation rules? (RF-04).
- `createdAt (LocalDateTime)`: Creation timestamp.
- `updatedAt (LocalDateTime)`: Last modification timestamp.
- `deckCards (List<DeckCard>)`: Cards in the deck with their quantities. List is correct here — no stack semantics needed for the persisted deck.

### Methods (in DeckService):
- `createDeck(Long userId, DeckRequest req)`: Creates a new deck.
- `updateDeck(Long deckId, Long userId, DeckRequest req)`: Updates an existing deck.
- `deleteDeck(Long deckId, Long userId)`: Deletes a deck.
- `addCardsToDeck(Long deckId, List<DeckCardRequest> cards)`: Adds cards to the deck.
- `removeCardFromDeck(Long deckId, UUID cardId)`: Removes a card from the deck.

---

## Class "DeckCard"

*Represents a card inside a persisted deck, with its quantity.*

### Attributes:
- `id (Long)`: Unique identifier.
- `deck (Deck)`: The deck this card belongs to.
- `card (Card)`: The referenced card.
- `quantity (int)`: Number of copies (max 4, except Basic Energy which has no limit — RF-04).

---

## Class "User"

*Represents a system user who can build decks and play matches.*

### Attributes:
- `id (Long)`: Unique identifier.
- `username (String)`: Username (unique).
- `email (String)`: Email address (unique).
- `passwordHash (String)`: Hashed password.
- `createdAt (LocalDateTime)`: Registration timestamp.
- `role (String)`: User role ("PLAYER", extensible).

### Methods (in UserService):
- `createUser(CreateUserRequest req)`: Registers a new user.
- `findById(Long id)`: Retrieves a user by ID.
- `findAll()`: Lists all users.

---

## Class "GameLog"

*Immutably records every action performed during a match (RF-05).*
*Source for audit, match review, and player reconnection.*

### Attributes:
- `id (Long)`: Unique identifier.
- `match (Match)`: The match this event belongs to.
- `turnNumber (int)`: Turn number when the action occurred.
- `playerId (Long)`: ID of the player who performed the action.
- `actionType (GameActionType)`: Action type (DRAW_CARD, ATTACK, etc.).
- `payload (String)`: JSON with action details.
- `description (String)`: Human-readable event description.
- `timestamp (LocalDateTime)`: Event timestamp (@CreationTimestamp).

### Methods (in GameLogService):
- `log(...)`: Creates a new immutable event record.
- `findByMatch(Long matchId)`: Retrieves all events for a match ordered by timestamp.

---

## Class "GameSnapshot"

*Persists the full match state as JSON for reconnection and reconstruction (RF-05).*
*Append-only — only INSERT, never UPDATE. Therefore it has NO @Version.*
*Concurrency control is handled via @Version on the Match entity.*

### Attributes:
- `id (Long)`: Unique identifier.
- `match (Match)`: The match this snapshot belongs to.
- `snapshotData (String)`: Full serialized JSON of the GameState (@Lob).
- `createdAt (LocalDateTime)`: Snapshot creation timestamp (@CreationTimestamp).

### Methods (in GamePersistenceService):
- `saveSnapshot(Long matchId, GameState state)`: Persists the current state as a new snapshot.
- `getLatestSnapshot(Long matchId)`: Returns the JSON of the most recent snapshot.

---

## Class "GameAction"

*Sealed interface representing an action a player can perform.*
*Uses Jackson @JsonTypeInfo polymorphism for strict typing — no Map<String, Object>.*

### Action types:
- `DrawCard`: Draw a card from the deck.
- `PlayBasicPokemon`: Place a Basic Pokemon on the Bench.
- `EvolvePokemon`: Evolve a Pokemon in play.
- `AttachEnergy`: Attach an energy card to a Pokemon.
- `PlayItem`: Play an Item Trainer card.
- `PlaySupporter`: Play a Supporter Trainer card (limit 1 per turn).
- `PlayStadium`: Play a Stadium Trainer card (limit 1 per turn).
- `AttachTool`: Attach a Pokemon Tool to a Pokemon.
- `RetreatPokemon`: Retreat the Active Pokemon (limit 1 per turn).
- `UseAbility`: Use a Pokemon Ability.
- `DeclareAttack`: Declare an attack (ends the turn automatically).
- `EndTurn`: End the turn manually.

---

## Class "RuleValidator"

*@Component. Validates that each action complies with the game rules before executing it.*
*Delegates to TurnPhaseState to determine valid actions in the current phase — no switch on the TurnPhase enum.*
*Mandatory ≥ 90% test coverage (RNF-03).*

### Methods (in services/game/rule/):
- `validateAction(GameState state, Long playerId, GameAction action)`: Validates a complete action.
- `validateDrawCard(GameState state, Long playerId)`: Checks DRAW phase and non-empty deck.
- `validatePlayBasicPokemon(GameState state, PlayBasicPokemon action)`: Checks bench is not full and card is Basic Pokemon.
- `validateEvolvePokemon(GameState state, EvolvePokemon action)`: Checks Pokemon has been in play ≥ 1 turn and it is not the player's first turn (RF-01b).
- `validateAttachEnergy(GameState state, AttachEnergy action)`: Checks no energy has been attached this turn.
- `validateRetreat(GameState state, RetreatPokemon action)`: Checks no retreat this turn and sufficient energies.
- `validatePlayTrainer(GameState state, GameAction action)`: Checks Supporter and Stadium per-turn limits.
- `validateDeclareAttack(GameState state, Long playerId)`: Checks it is not the first turn of the game and the Active Pokemon can attack.

---

## Class "TurnManager"

*@Component. Manages turn phases and their transitions.*

### Methods (in services/game/turn/):
- `startTurn(GameState state)`: Starts a turn — if it is the first turn of the game, skips draw and goes directly to MAIN.
- `endTurn(GameState state)`: Ends the turn, switches the active player, and increments turnNumber.
- `advancePhase(GameState state, TurnPhase next)`: Transitions to the next phase.
- `currentPhaseState(GameState state)`: Returns the TurnPhaseState implementation for the current phase.

---

## Class "TurnPhaseState" (Interface — State Pattern)

*Interface that defines which actions are valid in each turn phase.*
*State pattern (RNF-04): avoids switches on the TurnPhase enum in RuleValidator and GameEngine.*
*Has 4 concrete implementations: DrawPhaseState, MainPhaseState, AttackPhaseState, BetweenTurnsPhaseState.*

### Methods:
- `canDraw()`: Can the player draw a card?
- `canPlayBasicPokemon()`: Can the player place a Basic Pokemon on the Bench?
- `canEvolve()`: Can the player evolve a Pokemon?
- `canAttachEnergy()`: Can the player attach an energy?
- `canPlayTrainer()`: Can the player play a Trainer card?
- `canRetreat()`: Can the player retreat?
- `canUseAbility()`: Can the player use an ability?
- `canAttack()`: Can the player attack?
- `canEndTurn()`: Can the player end the turn?
- `getPhase()`: Returns the TurnPhase associated with this implementation.

---

## Class "DamageCalculator"

*@Component. Calculates final damage applying modifiers in the exact order required by the ruleset.*
*Mandatory ≥ 90% test coverage (RNF-03).*

*Exact order (RF-01c):*
*1. Base damage → 2. Attacker modifiers → 3. Weakness ×2 → 4. Resistance −20 → 5. Defender modifiers → 6. Minimum 0 (applied last).*

### Methods (in services/game/damage/):
- `calculate(AttackContext ctx)`: Calculates final damage and updates the defender's damageCounters.

---

## Class "StatusEffectManager"

*@Component. Manages the application, removal, and between-turns processing of special conditions.*
*Mandatory ≥ 90% test coverage (RNF-03).*
*ASLEEP, CONFUSED, and PARALYZED are mutually exclusive — the newest replaces the previous.*
*BURNED and POISONED are independent — can coexist with any other condition.*
*Fixed between-turns processing order (RF-01e): POISONED → BURNED → ASLEEP → PARALYZED.*

### Methods (in services/game/status/):
- `applyCondition(PokemonInPlay pokemon, SpecialCondition cond)`: Applies a condition respecting mutual exclusivity.
- `removeAllConditions(PokemonInPlay pokemon)`: Clears all conditions (on retreat or evolution — RF-01e).
- `processAllConditions(GameState state)`: Processes all active conditions in the fixed ruleset order between turns.

---

## Class "KnockoutService"

*@Component. Detects and processes Pokemon knockouts after damage is applied.*

### Methods (in services/game/knockout/):
- `checkAndProcessKnockouts(GameState state)`: Checks all Pokemon in play and processes any that are knocked out.
- `isPokemonKnockedOut(PokemonInPlay p)`: Returns true if damageCounters * 10 >= currentHp (RF-01d).

---

## Class "VictoryConditionChecker"

*@Component. Checks all victory conditions after each action.*

### Methods (in services/game/victory/):
- `check(GameState state)`: Returns Optional<VictoryResult> if a winner is determined.
- `checkPrizesWin(GameState state)`: Did any player take their last prize card? (RF-01f).
- `checkKnockoutWin(GameState state)`: Does any player have no Pokemon left in play? (RF-01f).
- `checkDeckOutWin(GameState state)`: Must any player draw but their deck is empty? (RF-01f).
- `checkSuddenDeath(GameState state)`: Did both conditions trigger simultaneously? → Sudden Death (RF-01f).

---

## Class "GameEngine" (Functional Core)

*@Component. Pure functional core — receives a state, computes the new state, and returns it.*
*Does not persist, does not publish WebSocket messages, does not call repositories.*
*100% unit-testable without any infrastructure mocks.*
*Facade pattern (RNF-04) — sole entry point for all game rule logic.*

### Methods (in services/game/engine/):
- `processAction(GameState currentState, Long playerId, GameAction action)`: Validates the action, executes it, checks for victory, and returns GameResult. Never calls any repository or persistence service.

---

## Class "GameEvent"

*Abstract class. Base for all events published to clients via WebSocket.*

### Subclasses:
- `GameStateChangedEvent`: State changed — sends a personalized safe view to each player.
- `TurnStartEvent`: A new turn begins.
- `AttackResolvedEvent`: An attack was resolved.
- `KnockoutEvent`: A Pokemon was knocked out (includes prizes awarded: 1 or 2 if EX).
- `PrizeTakenEvent`: A prize card was taken.
- `SpecialConditionEvent`: A special condition was applied or removed.
- `VictoryEvent`: Match ended with a winner.
- `MulliganEvent`: A player performed a mulligan.

---

## Class "WebSocketEventPublisher"

*@Component. Converts the GameResult's event list into STOMP messages for clients.*

### Methods (in websocket/):
- `publish(Long matchId, GameState state, List<GameEvent> events)`: Sends each event to the correct destination. GameStateChangedEvents are sent individually to each player (own hand visible, opponent hand hidden — RNF-05).

---

## Class "CardEffectStrategy" (Interface — Strategy Pattern)

*Defines the contract for Trainer card effects and Pokemon Ability effects.*
*Strategy pattern (RNF-04): prevents GameActionDispatcher from having a giant switch on card names.*
*CardEffectStrategyResolver finds the correct strategy at runtime.*

### Concrete implementations:
- `HealStrategy`: Heals HP from a target Pokemon.
- `SearchDeckStrategy`: Searches the deck for a specific card.
- `DrawCardsStrategy`: Draws N cards from the deck.
- `EnergyRecycleStrategy`: Recovers energy cards from the discard pile.
- `BenchDamageStrategy`: Applies damage to all Benched Pokemon.

### Methods:
- `execute(GameState state, Long playerId, CardDTO card)`: Executes the card effect on the game state.
- `supports(CardDTO card)`: Returns true if this strategy applies to the given card.

---

## Enumerations

### GameStatus
- `WAITING`: Waiting for a second player to join.
- `SETUP`: Preparing the board (mulligan, Pokemon placement, prize cards).
- `ACTIVE`: Match in progress.
- `FINISHED`: Match ended with a winner determined.

### TurnPhase
- `DRAW`: Card draw phase.
- `MAIN`: Main phase (optional actions).
- `ATTACK`: Attack phase.
- `BETWEEN_TURNS`: Between-turns processing (special conditions, knockouts, victory check).

### SpecialCondition
- `ASLEEP`: Cannot attack or retreat. Flip coin between turns: HEADS → wake up.
- `BURNED`: Flip coin between turns: TAILS → 2 damage counters.
- `CONFUSED`: When attacking, flip coin: TAILS → attack fails, attacker gets 3 damage counters.
- `PARALYZED`: Cannot attack or retreat. Removed automatically between turns.
- `POISONED`: 1 damage counter added between turns (no coin flip).

### GameActionType
- `DRAW_CARD, PLAY_BASIC_POKEMON, EVOLVE_POKEMON, ATTACH_ENERGY, PLAY_ITEM, PLAY_SUPPORTER, PLAY_STADIUM, ATTACH_TOOL, RETREAT_POKEMON, USE_ABILITY, DECLARE_ATTACK, END_TURN, PRIZE_TAKEN, KNOCKOUT, MULLIGAN, GAME_START, GAME_END`.

### VictoryType
- `PRIZES`: Player took their last prize card.
- `KNOCKOUT_NO_BENCH`: Opponent has no Pokemon to replace their knocked out Active Pokemon.
- `DECK_OUT`: Player must draw but their deck is empty.
- `SUDDEN_DEATH`: Both conditions triggered simultaneously — new match with 1 prize card each.

---

## Main services by layer

### Persistence Layer (Repositories)
- `CardRepository`
- `UserRepository`
- `DeckRepository`
- `DeckCardRepository`
- `MatchRepository`
- `GameLogRepository`
- `GameSnapshotRepository`

### Application Service Layer
- `CardCacheService` — imports and caches cards from pokemontcg.io
- `UserService`
- `DeckService`
- `DeckValidatorService`
- `MatchService`
- `MatchPlayService` — imperative shell: orchestrates load, engine, persistence
- `GameLogService`
- `GamePersistenceService`
- `GameStateService`
- `ReconnectService`

### Game Engine Layer (services/game/)
- `GameSetupService`, `MulliganService`, `CoinFlipService`
- `TurnManager`, `TurnPhaseState` (interface + 4 implementations)
- `RuleValidator`, `GameActionDispatcher`, `CardEffectStrategyResolver`
- `AttackChainBuilder` (10 handlers — Chain of Responsibility)
- `DamageCalculator`
- `StatusEffectManager`, `BetweenTurnsProcessor`
- `KnockoutService`, `VictoryConditionChecker`
- `GameEngine` (pure functional core)

### WebSocket Layer
- `GameWebSocketController`
- `WebSocketSessionManager`
- `WebSocketEventPublisher`
- `StompEventListener`

---

## Architecture summary

```
Controller (REST / WebSocket)
    ↓
MatchPlayService (Imperative Shell)
    ├→ GamePersistenceService   (loads snapshot from DB)
    ├→ GameEngine               (pure functional core — computes new state)
    │       ├→ RuleValidator
    │       ├→ GameActionDispatcher
    │       │       └→ CardEffectStrategyResolver + Strategies
    │       ├→ DamageCalculator
    │       ├→ StatusEffectManager
    │       ├→ KnockoutService
    │       └→ VictoryConditionChecker
    ├→ GamePersistenceService   (saves snapshot to DB)
    ├→ GameLogService           (records immutable event)
    └→ WebSocketEventPublisher  (publishes events to clients)
```

**GameEngine never depends on:**
- Repositories or persistence services
- Controllers or WebSockets
- External APIs
- JPA entities

**GameSnapshot never has @Version** — it is append-only (INSERT only).
**@Version lives on Match** — triggers the optimistic lock on every action.

---

*End of class specification document.*