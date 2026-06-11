# Spec-Driven Development (SDD) - Game Setup (Member 5)
**Module**: `game` / `setup`
**Goal**: Implement the in-memory game models and the initialization phase (SETUP) of a Pokémon TCG Match according to the XY ruleset (RF-01a, RF-01b).

## Architectural Constraints (MANDATORY)
1. **Functional Core**: All classes in `services/game/` MUST NOT depend on JPA entities, Repositories, WebSockets, or external APIs. They must use plain Java objects and DTOs only.
2. **Language**: All code, methods, variables, documentation, and tests MUST be in English.
3. **Information Hiding**: The backend MUST NEVER expose hidden information to the opponent (hand contents, deck order, face-down prize cards). Safe views must be used (RNF-05).

---

## Phase 1: Domain Models (In-Memory State)
**Location**: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/game/`
**Rules**: These are POJOs/Records. NO JPA annotations (`@Entity`, `@Table`, etc.).

### 1.1 `TurnFlags` (Class)
- `boolean hasDrawn`
- `boolean hasAttachedEnergy`
- `boolean hasRetreated`
- `boolean hasPlayedSupporter`
- `boolean hasPlayedStadium`
- `boolean hasAttacked`
- `public void reset()` -> sets all flags to false.

### 1.2 `PokemonInPlay` (Class)
- `UUID inPlayId` (unique identifier within the match)
- `CardDTO baseCard`
- `int currentHp`
- `int damageCounters` (1 counter = 10 damage)
- `List<CardDTO> attachedEnergies`
- `CardDTO attachedTool` (nullable)
- `Set<SpecialCondition> conditions`
- `int turnEnteredPlay`
- `boolean isActive`

### 1.3 `PlayerState` (Class)
- `Long userId`
- `List<CardDTO> hand`
- `Deque<CardDTO> deck` **(MUST be `Deque` / `ArrayDeque` for strict stack order semantics: `push()`, `poll()`, `peek()`)**
- `List<CardDTO> discardPile`
- `List<CardDTO> prizeCards` (Exactly 6 cards)
- `PokemonInPlay activePokemon` (nullable initially)
- `List<PokemonInPlay> bench` (max 5)
- `int mulliganCount`

### 1.4 `GameState` (Class)
- `Long matchId`
- `GameStatus status`
- `int turnNumber`
- `Long activePlayerId`
- `TurnPhase turnPhase`
- `PlayerState player1State`
- `PlayerState player2State`
- `CardDTO stadiumCard` (nullable)
- `TurnFlags turnFlags`
- `boolean isFirstTurnOfGame`

---

## Phase 2: Setup Utilities (Pure Logic)
**Location**: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/game/setup/`
**Rules**: Must be stateless services (Spring `@Component` or `@Service`). Must have 100% test coverage using JUnit 5 + Mockito.

### 2.1 `CoinFlipService`
- `public CoinFlipResult flip()`
- Returns `HEADS` or `TAILS` randomly. (Separate service allows easy mocking in tests).

### 2.2 `MulliganService`
- `public void processMulligan(PlayerState player, PlayerState opponent)`
- **Rule RF-01a**: Check if `player.getHand()` has at least one Basic Pokémon.
- If it does NOT:
    1. Log the hand reveal.
    2. Shuffle the hand back into the `deck`.
    3. Draw 7 new cards from the top of the `deck`.
    4. Increment `player.mulliganCount`.
    5. Repeat until the player has at least 1 Basic Pokémon.
    6. Opponent gets to draw `mulliganCount` extra cards (ask if they want to, or auto-draw based on detailed requirements, but logic must exist).

---

## Phase 3: The Setup Orchestrator
**Location**: `BE/src/main/java/ar/edu/utn/frc/tup/piii/services/game/setup/`

### 3.1 `GameSetupService`
- `public GameState setupGame(Long matchId, List<CardDTO> player1Deck, List<CardDTO> player2Deck, Long player1Id, Long player2Id)`
- **Execution Order**:
    1. Instantiate `GameState` and `PlayerState` for both players.
    2. Initialize decks as `ArrayDeque<CardDTO>` and shuffle them.
    3. Draw initial hands (7 cards each).
    4. Call `MulliganService.processMulligan()` for both players.
    5. Separate `prizeCards`: Pop 6 cards from the top of the deck for each player.
    6. Determine the starting player using `CoinFlipService.flip()`. Assign `activePlayerId`.
    7. Set `isFirstTurnOfGame` = true.
    8. Set `status` = `GameStatus.SETUP`.
    9. Return the fully constructed `GameState`.

---

## Phase 4: API & Safe Views (Imperative Shell / Transport Layer)
**Locations**:
- Controllers: `BE/src/main/java/ar/edu/utn/frc/tup/piii/controllers/`
- DTOs: `BE/src/main/java/ar/edu/utn/frc/tup/piii/dtos/game/`

### 4.1 Safe View DTOs (Data Transfer Objects)
- **`OpponentViewDTO` (Record)**:
    - `Long userId`
    - `int handSize` (NEVER the actual cards)
    - `int deckSize`
    - `int prizeCardsRemaining`
    - `PokemonInPlayDTO activePokemon`
    - `List<PokemonInPlayDTO> bench`
    - `List<CardDTO> discardPile`
- **`PlayerViewDTO` (Record)**:
    - Similar to `OpponentViewDTO`, but includes `List<CardDTO> hand` (sees their own cards).
- **`GameStateDTO` (Record)**:
    - `Long matchId`, `GameStatus status`, `TurnPhase turnPhase`, `Long activePlayerId`, `int turnNumber`
    - `PlayerViewDTO myView`
    - `OpponentViewDTO opponentView`

### 4.2 `GameStateController`
- Base Path: `@RequestMapping("/api/game")`
- `POST /{matchId}/setup/active-pokemon`: Player chooses their starting Active Pokémon from hand.
- `POST /{matchId}/setup/bench`: Player places up to 5 Basic Pokémon on the Bench.
- `POST /{matchId}/setup/ready`: Player signals they are done with setup. If both are ready, change match status to `ACTIVE`.
- `GET /{matchId}/state`: Returns the `GameStateDTO` explicitly mapped for the authenticated user making the request (using `PlayerViewDTO` for themselves and `OpponentViewDTO` for the rival).