# Architecture

## Layered Architecture
The backend follows a strict Controller / Service / Repository / Entity / DTO / Mapper separation.

## Base Package
All Java code lives under:

`ar.edu.utn.frc.tup.piii`

## Module Structure

- `common`: shared constants and health endpoint
- `configs`: Swagger, WebSocket, JPA, Jackson, and CORS configuration
- `controllers`: thin REST controllers — receive requests, delegate to services, return DTOs
- `dtos`: immutable records used as API input and output contracts
- `dtos/game/action`: strongly typed polymorphic action request DTOs (Jackson @JsonTypeInfo)
- `entities`: JPA entities mapped to the database — no business logic
- `enums`: all domain enumerations shared across modules
- `exceptions`: domain exceptions and `GlobalExceptionHandler`
- `repositories`: JPA repositories — queries only, no logic
- `services`: all business logic
- `services/game`: isolated in-memory game engine and game state models
- `services/game/turn`: TurnPhaseState interface and four concrete phase implementations
- `services/game/action/effect`: CardEffectStrategy interface and concrete effect strategies
- `validators`: deck validation rules
- `external`: pokemontcg.io API client — only module allowed to call the external API
- `websocket`: real-time STOMP communication layer

## Game Engine Isolation Rule
The Game Engine (`services/game/`) must remain fully independent from:
- Repositories and persistence entities
- Controllers
- WebSocket classes
- External API clients

The Game Engine uses plain Java models only.
The `websocket` module depends on the game module output.
The `game` module must NOT depend on `websocket`.

## Design Patterns Applied (RNF-04)

- **Facade** — `GameEngine` is the sole entry point for all game logic.
- **State** — `TurnPhaseState` interface with four concrete implementations (`DrawPhaseState`,
  `MainPhaseState`, `AttackPhaseState`, `BetweenTurnsPhaseState`). Each phase dictates which
  actions are valid — `RuleValidator` delegates to the current phase state instead of using a
  switch. `GameStatus` (WAITING / SETUP / ACTIVE / FINISHED) drives match lifecycle transitions.
- **Strategy** — `CardEffectStrategy` interface with concrete implementations per effect type
  (`HealStrategy`, `SearchDeckStrategy`, `DrawCardsStrategy`, etc.).
  `CardEffectStrategyResolver` finds the correct strategy per card at runtime.
  Prevents `GameActionDispatcher` from becoming an unmaintainable switch.
- **Chain of Responsibility** — attack resolution follows a fixed 10-step chain:
  energy validation → confusion check → target selection → pre-attack → modifiers →
  damage calculation → post-damage effects → knockout check → victory check → end turn.
- **Observer** — game events (knockout, prize taken, condition applied, turn end) are published
  to both clients via WebSocket after each action.
- **Repository** — data access for cards, decks, matches, logs, and snapshots.

## Persistence Strategy
- Relational tables for players, cards, decks, matches, and game logs.
- `Card` entity uses `SINGLE_TABLE` inheritance with a `dtype` discriminator column instead of
  `TABLE_PER_CLASS`. This avoids costly UNION queries in PostgreSQL on cross-supertype card
  searches (e.g. searching by name regardless of supertype).
- `Match` and `GameSnapshot` carry a `@Version int version` field for JPA optimistic locking.
  If two actions arrive simultaneously, the second transaction throws `OptimisticLockException`,
  caught and returned as `ConcurrentActionException` (HTTP 409 — client should retry).
- Full JSON snapshots (`GameSnapshot`) after every relevant action — sufficient to reconstruct
  the match at any point.
- Immutable game event logs (`GameLog`) for audit, review, and reconnection.

## Typed Action DTOs
Game actions sent by clients via WebSocket use a polymorphic DTO hierarchy.
`GameActionRequest` is an abstract class annotated with `@JsonTypeInfo` and `@JsonSubTypes`.
Jackson deserializes each incoming message directly into the correct typed subclass
(e.g. `AttachEnergyRequest`, `RetreatPokemonRequest`) based on the `actionType` field.
This eliminates `Map<String, Object>` payloads and produces accurate Swagger/OpenAPI documentation,
which is a mandatory deliverable (RNF-02).

## Reconnection Strategy
On reconnect, `ReconnectService` loads the latest `GameSnapshot`, deserializes the JSON back
into a `GameState` object, and sends the safe per-player view to the reconnecting client via WebSocket.

## WebSocket Role
WebSockets (STOMP over SockJS) provide bidirectional real-time communication:
- State synchronization to both clients after every valid action.
- Event notifications: turn start, attack resolved, knockout, prize taken, special condition, victory, mulligan.
- Private player queues for per-player safe views.

## Safe Game State Views
The backend must always produce safe state views before sending data to clients:

| Information | Own player | Opponent |
|-------------|-----------|---------|
| Hand contents | Visible | Hidden — count only |
| Deck order | Hidden — count only | Hidden — count only |
| Prize card contents | Hidden until revealed by rules | Hidden — count only |
| Active Pokemon | Visible | Visible |
| Bench | Visible | Visible |
| Discard pile | Visible | Visible |
| Damage counters | Visible | Visible |
| Special conditions | Visible | Visible |

## Backend as Source of Truth
The backend is the **only** source of truth for the game state at all times.
The frontend is a presentation layer only.
The frontend must never decide game rules or modify state locally.
All game actions are validated exclusively in the backend.