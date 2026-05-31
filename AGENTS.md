# AGENTS.md — Pokemon TCG Project Instructions

## Project Overview
This repository contains a university project for building a digital version of Pokemon TCG.

The backend is located in:

`BE/`

Backend stack:
- Java 21
- Spring Boot 3.x
- Maven
- PostgreSQL
- Spring Data JPA
- Spring Validation
- Spring WebSocket with STOMP
- Springdoc OpenAPI / Swagger
- JUnit 5
- Mockito
- JaCoCo
- Spy

The frontend will be implemented separately and must not be created or modified unless explicitly requested.

---

## Main Rule
Everything must be written in English:
- Code
- Files
- Packages
- Classes
- Interfaces
- Methods
- Variables
- Constants
- Comments
- TODOs
- Database names
- Documentation
- Test names

Do not write code or comments in Spanish.

---

## Backend Location
All backend work must happen inside:

`BE/`

Do not create duplicate backend folders.
Do not move the backend outside `BE/`.

## Base Package
All Java code must remain under:

`BE/src/main/java/ar/edu/utn/frc/tup/piii`

## Build and Test Commands
Use these commands from inside `BE/`:

```bash
mvn clean test
mvn spring-boot:run
```

## Local URLs
Health check:

http://localhost:8080/api/health

Swagger UI:

http://localhost:8080/swagger-ui/index.html

---

## Product Requirements Summary
The project must implement a Pokemon TCG backend based on the XY rule set.

The backend must eventually support:
- Card catalog using pokemontcg.io v2
- Mandatory card set: xy1
- Local database cache for cards
- Deck Builder
- Deck validation
- Match creation and join flow
- Game setup
- Mulligan
- Turn management using State pattern (TurnPhaseState interface)
- Attack resolution using Chain of Responsibility (10-step chain)
- Damage calculation (exact order: base → attacker mods → weakness ×2 → resistance −20 → defender mods → min 0)
- Knockout process
- Special conditions
- Victory conditions
- Full game state persistence after every relevant action
- Immutable game event logs
- Real-time synchronization using WebSockets
- Safe state views per player
- Optimistic locking on Match and GameSnapshot to prevent race conditions
- Strongly typed action DTOs using Jackson polymorphism
- Unit and integration tests
- Swagger documentation
- JaCoCo coverage reports

The backend is the only source of truth. Game rules and validations must be executed by the backend, not by the frontend.

---

## Mandatory Deck Rules (RF-04)
- Exactly 60 cards
- Maximum 4 copies by card name
- Basic Energy cards have no copy limit
- Maximum 1 Ace Spec card
- At least 1 Basic Pokemon

---

## Match Statuses (RF-03)
Use only these statuses:

- `WAITING` — waiting for a second player to join
- `SETUP` — preparing the initial board (mulligan, placement, prize cards)
- `ACTIVE` — match in progress, includes the full turn cycle
- `FINISHED` — match ended with a winner determined

---

## Turn Phases (RF-01b)
Use only these phases:

- `DRAW`
- `MAIN`
- `ATTACK`
- `BETWEEN_TURNS`

Normal turn flow:

1. DRAW
2. MAIN
3. ATTACK
4. BETWEEN_TURNS
5. Switch current player → back to DRAW

---

## Special Conditions (RF-01e)
Use only these special conditions:

- `ASLEEP`
- `BURNED`
- `CONFUSED`
- `PARALYZED`
- `POISONED`

Mutual exclusivity rules:
- ASLEEP, CONFUSED, and PARALYZED are mutually exclusive — newest replaces previous.
- BURNED and POISONED are independent — can coexist with any condition.

Between-turns processing in fixed order (mandatory):
1. POISONED → +1 damage counter
2. BURNED → coin flip: TAILS → +2 damage counters
3. ASLEEP → coin flip: HEADS → wake up
4. PARALYZED → removed automatically

All conditions removed on retreat or evolution.

---

## Victory Types (RF-01f)
Use these victory types:

- `PRIZES` — player takes their last Prize card
- `KNOCKOUT_NO_BENCH` — opponent has no Pokemon in play to replace the Active Pokemon
- `DECK_OUT` — player must draw but deck is empty
- `SUDDEN_DEATH` — both conditions triggered simultaneously → new match with 1 Prize card each

---

## Architecture Rules
Architecture must follow this package structure:

```
ar.edu.utn.frc.tup.piii
├── common/           ← shared constants and health endpoint (GET /api/health)
├── configs/          ← Spring MVC, WebSocket, JPA, Jackson, OpenAPI configuration
├── controllers/      ← thin REST controllers
├── dtos/             ← immutable records, API contracts
│   └── game/
│       └── action/   ← strongly typed polymorphic action request DTOs
├── entities/         ← JPA entities, no business logic
├── enums/            ← all domain enumerations
├── exceptions/       ← domain exceptions and GlobalExceptionHandler
├── repositories/     ← JpaRepository, queries only
├── services/         ← all business logic
│   └── game/         ← in-memory game state and engine (NOT JPA entities)
│       ├── engine/   ← GameEngine (Facade)
│       ├── setup/    ← GameSetupService, MulliganService, CoinFlipService
│       ├── turn/     ← TurnManager + TurnPhaseState implementations (State pattern)
│       ├── action/   ← GameAction sealed interface, GameActionDispatcher
│       │   └── effect/ ← CardEffectStrategy interface + concrete strategies (Strategy pattern)
│       ├── rule/     ← RuleValidator, ValidationResult, RuleViolation
│       ├── attack/   ← 10-step Chain of Responsibility attack handlers
│       ├── damage/   ← DamageCalculator, DamageContext
│       ├── status/   ← StatusEffectManager, BetweenTurnsProcessor
│       ├── knockout/ ← KnockoutService, KnockoutResult
│       └── victory/  ← VictoryConditionChecker, VictoryResult
├── validators/       ← DeckValidatorService
├── websocket/        ← STOMP controllers, session manager, event publisher
│   └── event/        ← GameEvent hierarchy
└── external/         ← pokemontcg.io client (only module allowed to call the API)
```

Rules:
- Controllers must be thin — receive request, delegate to service, return DTO.
- Controllers must not contain business logic.
- Services coordinate use cases and contain all business logic.
- Validators contain validation rules (DeckValidatorService in `validators/`).
- Repositories only access persistence — no logic.
- DTOs are used for all API input and output.
- JPA entities must not be exposed directly in API responses.
- Mappers convert between entities, DTOs, and internal game models.
- Exceptions must be handled through `GlobalExceptionHandler`.
- Error messages must be clear, descriptive, and actionable (RNF-06).

---

## Game Engine Isolation Rule (RNF-04)
Game Engine classes (`services/game/`) must NOT depend on:
- Controllers
- WebSocket classes
- JPA entities
- Repositories
- Persistence services
- External APIs
- HTTP request/response objects

Game Engine classes must use plain Java models only.

The Game Engine exposes interfaces and result objects (`GameResult`, `GameEvent` list),
but it must not know how data is stored or transported.

The `websocket/` module depends on game module output.
The `game/` module must NOT depend on `websocket/`.

---

## Design Patterns (RNF-04)

### Facade
`GameEngine` is the sole entry point for all game logic.
No other class may orchestrate the game state directly.

### State
`TurnPhaseState` is an interface with four concrete implementations:
- `DrawPhaseState`
- `MainPhaseState`
- `AttackPhaseState`
- `BetweenTurnsPhaseState`

Each implementation declares which actions are valid in that phase.
`RuleValidator` delegates to the active phase state.
Do NOT use a switch on `TurnPhase` enum inside `RuleValidator` or `GameEngine`.

### Strategy
`CardEffectStrategy` is an interface with a `supports(CardDTO)` and `execute(...)` method.
Each Trainer card effect or Pokemon Ability effect is one concrete strategy class.
`CardEffectStrategyResolver` finds the correct strategy at runtime.
`GameActionDispatcher` must NOT switch on card names or subtypes directly.

### Chain of Responsibility
Attack resolution uses 10 handlers in fixed order (see Attack Resolution section).

### Observer
Game events are collected in `GameResult.events` and published by `WebSocketEventPublisher`
to both clients after every action.

### Repository
Standard Spring Data JPA repositories for all persistence access.

---

## Card Entity Inheritance
`Card` entity uses `SINGLE_TABLE` inheritance with a `dtype` discriminator column.

Do NOT use `TABLE_PER_CLASS`.

Reason: the card catalog is static and cross-supertype searches (e.g. by name regardless of type)
produce costly UNION queries with TABLE_PER_CLASS. SINGLE_TABLE resolves all searches in a
single table query.

---

## Concurrency Protection
`Match` and `GameSnapshot` entities must have a `@Version int version` field.

This enables JPA optimistic locking.
If two actions arrive simultaneously, the second transaction throws `OptimisticLockException`.
Catch it in `GlobalExceptionHandler` and return `ConcurrentActionException` (HTTP 409).
The client must retry the action.

---

## Typed Action DTOs
Game action requests sent via WebSocket must use a polymorphic DTO hierarchy.

`GameActionRequest` is an abstract class annotated with `@JsonTypeInfo` and `@JsonSubTypes`.
Jackson deserializes each incoming message directly into the correct typed subclass
based on the `actionType` discriminator field.

Do NOT use `Map<String, Object>` as the action payload.

Each action type has its own typed request class in `dtos/game/action/`:
- `DrawCardRequest`
- `PlayBasicPokemonRequest`
- `EvolvePokemonRequest`
- `AttachEnergyRequest`
- `PlayItemRequest`
- `PlaySupporterRequest`
- `PlayStadiumRequest`
- `AttachToolRequest`
- `RetreatPokemonRequest`
- `UseAbilityRequest`
- `DeclareAttackRequest`
- `EndTurnRequest`

---

## External Pokemon TCG API Rule
Only the `external/` module may call pokemontcg.io.

The Game Engine must never call the external Pokemon TCG API.
During a match, all card data must come from the local database cache.
Do NOT call pokemontcg.io in automated tests — mock `PokemonTcgApiClient`.

---

## Attack Resolution Order (RF-01c)
Use this exact 10-step order. No deviations allowed.

1. Validate Energy requirement on the Active Pokemon.
2. Resolve Confused condition if present (coin flip).
3. Validate target selection required by the attack.
4. Execute pre-attack requirements.
5. Apply effects that modify or cancel the attack.
6. Calculate and apply damage.
7. Apply post-damage effects.
8. Check and process Knockouts.
9. Check Victory conditions.
10. End turn automatically.

---

## Damage Calculation Order (RF-01c)
Use this exact order. No deviations allowed.

1. Base damage from the attack card.
2. Attacker modifiers (+/−).
3. Defender Weakness: × 2.
4. Defender Resistance: − 20.
5. Defender modifiers (+/−).
6. Minimum 0 — applied LAST, after all modifiers.
7. Convert to damage counters: 1 counter per 10 damage points.

---

## Persistence Strategy (RF-05)
Use relational tables for:
- users
- cards (SINGLE_TABLE with dtype discriminator)
- decks
- deck_cards
- matches (with @Version for optimistic locking)
- game_logs (immutable)
- game_snapshots (with @Version for optimistic locking)

Use JSON snapshots for:
- Full game state after every relevant action
- Sufficient to fully reconstruct the match on reconnection

Use immutable event logs for:
- Action history
- Audit
- Reconnection
- Match review

Do not delete or mutate game events once created.

---

## Security and Hidden Information (RNF-05)
The backend must never send the wrong information to the wrong player.

Never expose to the opponent:
- Hand contents
- Deck order
- Hidden Prize card contents

Allowed opponent information:
- Hand card count (integer only)
- Deck card count (integer only)
- Prize card count (integer only)
- Board Pokemon (Active and Bench) with HP, damage counters, energies, conditions, and tool
- Discard pile contents

Use safe state view DTOs (`PlayerViewDTO` for own player, `OpponentViewDTO` for opponent).
Do not return full internal `GameState` directly to clients.

---

## WebSocket Rules (RF-06)
WebSockets are used for real-time communication only.
The WebSocket layer may call application services or facades.
The Game Engine must not depend on WebSocket classes.

Expected destinations:

```
Client sends actions to:    /app/matches/{matchId}/actions
Client reconnects to:       /app/matches/{matchId}/reconnect
Public match topic:         /topic/matches/{matchId}
Private player queue:       /queue/matches/{matchId}/players/{playerId}
```

On reconnect: load latest `GameSnapshot`, deserialize `GameState`, send safe view to the player.

---

## Testing Rules (RNF-03 — mandatory)
Use:
- JUnit 5
- Mockito
- Spring Boot Test where needed
- JaCoCo
- Spy
- TDD

Coverage requirements (not optional — enforced via JaCoCo):

| Component | Required coverage |
|-----------|------------------|
| Global project | ≥ 80% |
| RuleValidator | ≥ 90% |
| DamageCalculator | ≥ 90% |
| StatusEffectManager | ≥ 90% |

Every business rule must have tests.
Each `TurnPhaseState` implementation must be tested independently.
Each `CardEffectStrategy` implementation must be tested independently.
`ConcurrentActionException` must be tested: simulate two simultaneous actions on the same match.

Do not call external APIs in automated tests.
Use mocks for external boundaries.
Use descriptive test names in English.
Follow Arrange / Act / Assert.
Use reflection for private methods where needed.

Mandatory integration tests must cover:
- Full match from start to finish
- Multiple mulligans
- Evolution
- Knockout
- Victory

Mandatory E2E test must cover:
- Create deck → join match → execute one complete turn

---

## Definition of Done
A task is done only when:
- Code is in English
- It compiles
- `mvn clean test` passes inside `BE/`
- No unrelated modules were modified
- DTOs are used instead of exposing entities
- Game action requests use typed polymorphic DTOs — no `Map<String, Object>`
- Business logic is not inside controllers
- Game Engine isolation is preserved
- Turn phase logic uses `TurnPhaseState` — no switch on `TurnPhase` enum
- Card effects use `CardEffectStrategy` — no switch on card names in dispatcher
- `Match` and `GameSnapshot` have `@Version` field
- `Card` uses `SINGLE_TABLE` inheritance
- New business rules have tests
- Errors are clear and actionable
- Documentation or TODOs are updated when needed

---

## Before Coding
Before making changes:

1. Inspect the current repository structure.
2. Identify the assigned module.
3. Explain which files will be modified.
4. Confirm that the task scope is limited.
5. Implement the smallest safe change.
6. Run `mvn clean test`.
7. Summarize what changed.

---

## Do Not Do
Do not:
- Implement the whole project in one prompt
- Modify unrelated modules
- Create frontend files
- Create Angular files
- Add Spanish names or comments
- Expose JPA entities directly
- Put business logic in controllers
- Make Game Engine depend on persistence, WebSockets, or external APIs
- Call external APIs from Game Engine
- Use `Map<String, Object>` as action payload
- Use `TABLE_PER_CLASS` inheritance on Card entity
- Use switch on `TurnPhase` enum instead of `TurnPhaseState`
- Use switch on card names/subtypes in `GameActionDispatcher`
- Delete tests
- Ignore failing tests
- Return full `GameState` directly to clients
