# Game Rules Contract — Pokemon TCG Backend

## Purpose
This document is the shared rule contract for implementing the backend Game Engine.

The backend is the only source of truth.
The frontend must never decide game rules.
Game Engine code must validate every game action.
The Game Engine must remain isolated from controllers, repositories, JPA entities, WebSockets, and external APIs.

## Match States
The only valid match states are:

- WAITING: waiting for a second player
- SETUP: preparing the initial board
- ACTIVE: match in progress
- FINISHED: match ended with a winner

## Turn Phases
The only valid turn phases are:

- DRAW
- MAIN
- ATTACK
- BETWEEN_TURNS

Normal turn flow:

1. DRAW
2. MAIN
3. ATTACK
4. BETWEEN_TURNS
5. Switch current player

## Initial Setup Rules
- Each player shuffles their 60-card deck.
- Each player draws 7 cards.
- If a player has no Basic Pokemon in the initial hand, that player must mulligan.
- Mulligan means:
  - reveal the hand
  - shuffle the hand back into the deck
  - draw 7 new cards
  - repeat until the player has at least one Basic Pokemon
- Track mulligan count per player.
- The opponent may draw 1 extra card for each mulligan.
- Each player chooses 1 Basic Pokemon as Active Pokemon.
- Each player may place up to 5 Basic Pokemon on the Bench.
- Each player places 6 Prize cards from the top of their deck.
- A coin flip determines the starting player.
- Both players reveal their Pokemon before the match becomes ACTIVE.

## Draw Phase Rules
- The current player draws 1 card at the start of the turn.
- The starting player does not draw on their first turn.
- If a player must draw and the deck is empty, that player loses.

## Main Phase Rules
Allowed optional actions:

- Play Basic Pokemon to Bench.
- Evolve Pokemon.
- Attach 1 Energy card per turn.
- Play Trainer cards.
- Retreat Active Pokemon once per turn.
- Use Pokemon Abilities.

Restrictions:

- Bench limit is 5 Pokemon.
- Energy attachment is limited to 1 per turn.
- Supporter cards are limited to 1 per turn.
- Stadium cards are limited to 1 per turn.
- Retreat is limited to 1 per turn.
- A Pokemon cannot evolve on the same turn it entered play.
- A player cannot evolve Pokemon on that player's first turn.
- Special Conditions are removed when a Pokemon evolves.
- Special Conditions are removed when a Pokemon retreats.

## Attack Phase Rules
- A player may attack with the Active Pokemon.
- The starting player cannot attack on their first turn.
- Attack ends the turn automatically.
- The backend must validate that the Active Pokemon has the required Energy.
- If the Active Pokemon is Confused, flip a coin:
  - heads: continue attack
  - tails: attack fails, attacker receives 3 damage counters, turn ends
- Then resolve target selection, pre-attack effects, damage calculation, post-damage effects, knockout checks, and victory checks.

## Attack Resolution Order
Use this exact order:

1. Validate Energy requirement.
2. Resolve Confused condition if present.
3. Validate target selection.
4. Execute pre-attack requirements.
5. Apply attack modifiers.
6. Calculate and apply damage.
7. Apply post-damage effects.
8. Check Knockout.
9. Check Victory.
10. End turn.

## Damage Calculation Rules
- Start with base damage.
- Apply attacker modifiers.
- Apply Weakness as x2.
- Apply Resistance as -20.
- Minimum final damage is 0.
- Apply defender modifiers.
- Convert final damage into damage counters.
- 1 damage counter equals 10 damage.

## Knockout Rules
- A Pokemon is knocked out when damageCounters * 10 >= HP.
- The knocked out Pokemon goes to discard pile.
- All attached cards go to discard pile.
- Opponent takes 1 Prize card.
- Opponent takes 2 Prize cards if the knocked out Pokemon is Pokemon-EX.
- The owner must replace the Active Pokemon with a Benched Pokemon.
- If the owner has no Pokemon in play to replace the Active Pokemon, that owner loses.

## Special Conditions
Conditions:

- ASLEEP
- BURNED
- CONFUSED
- PARALYZED
- POISONED

Rules:

- ASLEEP, CONFUSED and PARALYZED are mutually exclusive.
- The newest one replaces the previous one.
- BURNED and POISONED can coexist with any other condition.
- POISONED adds 1 damage counter between turns.
- BURNED flips a coin between turns:
  - tails: add 2 damage counters
  - heads: no burn damage
- ASLEEP flips a coin between turns:
  - heads: remove ASLEEP
  - tails: remain ASLEEP
- PARALYZED is removed between turns at the end of the affected turn.
- CONFUSED is resolved when attempting to attack.
- All Special Conditions are removed when the Pokemon retreats.
- All Special Conditions are removed when the Pokemon evolves.

## Between Turns Processing Order
Use this exact order:

1. POISONED
2. BURNED
3. ASLEEP
4. PARALYZED
5. Ability/effect hooks
6. Knockout check
7. Victory check

## Victory and Defeat Rules
- Victory by Prize cards: a player takes the last Prize card.
- Victory by total knockout: the opponent has no Pokemon in play.
- Defeat by empty deck: a player must draw but the deck is empty.
- Sudden Death: if both players satisfy victory conditions simultaneously, start a new match with 1 Prize card each.

## Deck Rules
- A valid deck has exactly 60 cards.
- Maximum 4 copies by card name.
- Basic Energy cards have no copy limit.
- Maximum 1 Ace Spec card.
- At least 1 Basic Pokemon.
- Deck validation must happen in the backend.

## Hidden Information Rules
Never expose to the opponent:

- Hand contents
- Deck order
- Hidden Prize card contents

Allowed opponent information:

- Hand count
- Deck count
- Prize card count
- Board Pokemon
- Discard pile

## Implementation Rules
- Do not implement game rules in controllers.
- Do not implement game rules in WebSocket classes.
- Do not call repositories from Game Engine classes.
- Do not call external APIs from Game Engine classes.
- Use plain Java models inside the Game Engine.
- Add unit tests for every rule.
- Prefer small classes and small methods.
- Do not implement unrelated modules in the same task.

## Testing Requirements
Tests must cover:

- Happy paths
- Invalid actions
- Boundary cases
- Hidden information safety
- State transitions
