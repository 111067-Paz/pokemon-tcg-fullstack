# Backend Code Review Checklist

## General
- [ ] Code is in English.
- [ ] Comments are in English.
- [ ] No Spanish names were added.
- [ ] The branch modifies only the assigned module.
- [ ] No frontend files were created.
- [ ] No unrelated code was rewritten.

## Architecture
- [ ] Controllers are thin — receive request, delegate to service, return DTO.
- [ ] Business logic is not inside controllers.
- [ ] Services contain all use case logic.
- [ ] `validators/DeckValidatorService` contains deck validation rules, not the DeckService.
- [ ] Repositories only access persistence — no logic.
- [ ] DTOs are used for all API input and output.
- [ ] JPA entities are never exposed directly from controllers.
- [ ] Mappers are used to convert between DTOs, entities, and plain game models.
- [ ] Game action requests use strongly typed polymorphic DTOs — no `Map<String, Object>` anywhere.

## Game Engine
- [ ] Game Engine classes do not depend on controllers.
- [ ] Game Engine classes do not depend on repositories.
- [ ] Game Engine classes do not depend on JPA entities.
- [ ] Game Engine classes do not depend on WebSockets.
- [ ] Game Engine classes do not call external APIs.
- [ ] Game Engine uses plain Java models only (`services/game/`).
- [ ] The `websocket/` package depends on game output — not the reverse.
- [ ] Turn phase logic uses TurnPhaseState implementations — no switch on TurnPhase enum in RuleValidator.
- [ ] Card effects use CardEffectStrategy — no switch on card name or subtype in GameActionDispatcher.

## Hidden Information Safety
- [ ] Opponent hand contents are never exposed — count only.
- [ ] Deck order is never exposed to any client.
- [ ] Prize card contents are hidden until game rules reveal them.
- [ ] Full internal `GameState` is never returned directly to clients.
- [ ] `OpponentViewDTO` contains `handSize` (int), never `hand` (List).

## Game Rules Correctness
- [ ] Attack resolution follows the exact 10-step order (RF-01c):
  1. Energy validation
  2. Confusion check
  3. Target selection
  4. Pre-attack requirements
  5. Attack modifiers
  6. Damage calculation
  7. Post-damage effects
  8. Knockout check
  9. Victory check
  10. End turn
- [ ] Damage calculation follows the exact order (RF-01c):
  base → attacker mods → weakness ×2 → resistance −20 → defender mods → min 0 (applied last)
- [ ] Between-turns processing follows the exact order (RF-01e):
  POISONED → BURNED → ASLEEP → PARALYZED
- [ ] ASLEEP / CONFUSED / PARALYZED are mutually exclusive (RF-01e).
- [ ] BURNED and POISONED can coexist with any condition (RF-01e).
- [ ] All conditions are removed on retreat (RF-01e).
- [ ] All conditions are removed on evolution (RF-01e).
- [ ] EX Pokemon award 2 Prize cards on knockout (RF-02).
- [ ] Starting player skips draw on their first turn (RF-01b).
- [ ] Starting player cannot attack on their first turn (RF-01b).
- [ ] Pokemon cannot evolve on the turn they entered play (RF-01b).
- [ ] Pokemon cannot evolve on the player's first turn (RF-01b).
- [ ] Only 1 energy attachment per turn (RF-01b).
- [ ] Only 1 Supporter per turn (RF-01b).
- [ ] Only 1 Stadium per turn (RF-01b).
- [ ] Only 1 retreat per turn (RF-01b).
- [ ] Bench limit is 5 Pokemon (RF-01b).
- [ ] Deck-empty on draw = that player loses (RF-01b).

## Database
- [ ] Existing shared migrations were not rewritten.
- [ ] New migrations use PostgreSQL-compatible SQL.
- [ ] Indexes and constraints are reasonable.
- [ ] No N+1 query problems.
- [ ] `Match` and `GameSnapshot` have `@Version int version` field for optimistic locking.
- [ ] `Card` entity uses `@Inheritance(strategy = SINGLE_TABLE)` with `@DiscriminatorColumn`.
- [ ] No UNION queries on card searches — all resolved via single-table discriminator.

## Testing
- [ ] `mvn clean test` passes with no failures.
- [ ] Unit tests were added for all business logic in this branch.
- [ ] External APIs (pokemontcg.io) are mocked in tests.
- [ ] Test names are descriptive and written in English.
- [ ] Tests cover invalid cases and boundary cases — not only happy paths.
- [ ] Global coverage remains at or above **80%**.
- [ ] `RuleValidator`, `DamageCalculator`, `StatusEffectManager` remain at or above **90%**.
- [ ] Each `TurnPhaseState` implementation is tested independently.
- [ ] Each `CardEffectStrategy` implementation is tested independently.
- [ ] `ConcurrentActionException` is tested: simulate two simultaneous actions on the same match.

## Error Messages
- [ ] Error messages are descriptive and actionable.
- [ ] No generic messages like "Validation error" or "Bad request".
- [ ] Example: "You cannot attack: your Active Pokemon needs 1 more Fire Energy."

## Documentation
- [ ] README or docs were updated if significant behavior was added or changed.
- [ ] TODOs are clear, specific, and actionable.
- [ ] Known limitations are documented.