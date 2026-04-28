# Architecture

## Layered Architecture
The backend follows Controller / Service / Repository / Entity / DTO / Mapper separation.

## Module Structure
- `common`: shared constants and health endpoint
- `config`: Swagger and WebSocket config
- `exception`: API error model and global exception handling
- `game`: isolated game engine and game rule components
- `websocket`: real-time communication layer

## Game Engine Isolation Rule
The Game Engine must remain independent from repositories, controllers, persistence entities, WebSockets, and external API clients.

## Persistence Strategy
- Relational tables for players, cards, decks, and matches.
- JSON snapshots for full game state persistence.
- Immutable game event logs for audit and reconnection.

## WebSocket Role
WebSockets provide real-time match updates and event notifications to connected players.

## Safe Game State Views
The backend must produce safe state views:
- Own hand visible for owning player.
- Opponent hand hidden (count only).
- Deck order hidden.
- Prize card content hidden until revealed by game rules.
- Board and discard piles visible.
