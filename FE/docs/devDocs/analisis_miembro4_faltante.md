# Member 4 Analysis — What is still missing on the FE side

## Current status summary

| Area | File | Status |
|------|------|--------|
| WebSocket service | `FE/src/app/core/services/websocket.service.ts` | 🟡 Still a mock transport, but the shared `GameState` model is now much richer |
| Action dispatcher | `FE/src/app/core/services/action.service.ts` | 🟡 Still a mock dispatch, but all required action DTOs are already declared |
| Lobby transport abstraction | `FE/src/app/features/lobby/models/lobby.transport.ts` | ✅ Complete |
| Lobby mock service | `FE/src/app/features/lobby/data-access/lobby-mock.service.ts` | ✅ Complete for local development |
| Lobby page | `FE/src/app/features/lobby/pages/lobby-page/lobby-page.ts` / `.html` | ✅ Functional with mock transport and auto-navigation to game |
| Game page | `FE/src/app/features/game/pages/game-page/game-page.ts` / `.html` | ✅ Present as a placeholder/entry point for the match view |
| Routing | `FE/src/app/app.routes.ts` | ✅ `/game/:matchId` already exists |
| Deck service | `FE/src/app/core/services/deck.service.ts` | ✅ Real REST client for decks already exists |

---

## What is already in place

### 1. `GameState` is no longer minimal
`websocket.service.ts` already defines:
- `players: PlayerBoardState[]`
- `turnFlags: TurnFlags | null`
- `logs: string[]`
- `winnerPlayerId`
- `turnNumber`

This means the FE can already model most of the board state needed by Members 5 and 7.

### 2. Action DTOs are already declared
`action.service.ts` already includes typed request interfaces for:
- `AttachEnergyRequest`
- `PlayBasicPokemonRequest`
- `EndTurnRequest`
- `AttackRequest`
- `DrawCardRequest`
- `PlayTrainerRequest`
- `RetreatRequest`
- `UseAbilityRequest`
- `EvolveRequest`
- `SelectActivePokemonRequest`

So the missing part is not the DTO shape anymore — it is the real transport to the backend.

### 3. Lobby flow is already wired for local development
The lobby screen already:
- creates rooms
- joins rooms
- leaves rooms
- toggles ready state
- reconnects
- redirects to `/game/:matchId` when the room becomes `starting` or `in-progress`

The mock service also injects a richer `GameState` into `WebsocketService` when everyone is ready.

### 4. Deck access exists on the FE
`DeckService` already talks to `/api/decks` and supports:
- list decks
- get deck by id
- create deck
- update deck
- delete deck
- validate deck

So the old gap about “no deck service” is obsolete.

---

## What is still missing on the FE

### 1. Real WebSocket transport
`websocket.service.ts` is still a mock implementation.

Missing:
- real SockJS/STOMP integration
- connection to the backend `/ws`
- subscription to the match topic
- real reconnect strategy
- real parsing of the backend snapshot payload

### 2. Real action dispatch
`action.service.ts` still logs the action instead of sending it.

Missing:
- actual STOMP send to `/app/matches/{matchId}/actions`
- connection with the backend polymorphic action DTOs

### 3. Lobby transport is still local-only
`LobbyMockService` works, but there is still no real transport implementation.

Missing:
- a real `LobbyTransport` implementation that talks to the backend
- swap from mock service to real service through the app configuration

### 4. The lobby still uses a static deck selector
Even though `DeckService` exists, `LobbyPage` still starts with:
```ts
selectedDeckId = signal('deck-001');
```

Missing:
- loading the player’s real decks from the API
- binding the selector to real deck data

### 5. Game page is still a thin shell
`GamePage` exists, but it is only an entry point.

Missing:
- actual board rendering
- action bar
- player/opponent views
- log visualizer
- turn phase UI

---

## What this means for Member 4

The FE is **past the “missing basic structure” stage**.

The remaining work is mainly:
1. replace mocks with real transports
2. connect lobby and game to the backend
3. build the actual match UI on top of the richer state model that already exists

In other words: the project no longer lacks the data contracts — it lacks the production wiring and the real match UI.

---

## Recommended next steps

1. Replace the static deck selector in `LobbyPage` with real decks from `DeckService`.
2. Implement a real `LobbyTransport`.
3. Implement real STOMP connection and action dispatch.
4. Start rendering the actual game board in `GamePage`.
