# Backend Modules

## Backend Foundation
Spring Boot app bootstrap, configuration, common constants, health endpoint, and global exception handling.

## Card Catalog
Handles local card cache and import placeholders for mandatory set `xy1` from `pokemontcg.io v2`.

## Player Management
Player creation and listing placeholders.

## Deck Builder
Deck CRUD and validation scaffolding with XY constraints placeholders.

## Match Management
Match lifecycle, participants, state snapshots, and event repositories.

## Game Engine Core
Isolated engine interfaces and placeholder implementation without persistence coupling.

## Setup and Turn Management
Setup flow scaffolding (mulligan, prizes, coin flip) and turn phase structures.

## Attack and Damage
Attack resolution pipeline placeholders and damage calculator contracts.

## Knockout and Victory
Knockout service scaffold and victory condition models.

## Special Conditions
Status effect lifecycle scaffolding and between-turn processor placeholders.

## Persistence and Event Logs
Relational core data + JSON snapshots + immutable game events.

## WebSockets
STOMP endpoints and notification placeholder services for real-time updates.

## Safe State Views
View models for public/private game state projections to protect hidden information.

## Testing and Documentation
Initial test placeholders and module documentation.

## Coverage TODO
TODO: enforce minimum 80% global coverage.
