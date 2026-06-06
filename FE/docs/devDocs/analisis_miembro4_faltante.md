# Análisis Miembro 4 (Lucas) — Qué falta para completar

## Estado actual: resumen rápido

| Área | Archivo | Estado |
|------|---------|--------|
| WebSocket service | [websocket.service.ts](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/core/services/websocket.service.ts) | 🟡 Mock — `connect()`, `disconnect()` y `subscribeToGameState()` son stubs |
| Action dispatcher | [action.service.ts](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/core/services/action.service.ts) | 🟡 Mock — `dispatch()` hace `console.log` |
| Lobby models | [lobby.models.ts](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/features/lobby/models/lobby.models.ts) | ✅ Completo |
| Lobby transport interface | [lobby.transport.ts](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/features/lobby/models/lobby.transport.ts) | ✅ Completo |
| Lobby mock service | [lobby-mock.service.ts](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/features/lobby/data-access/lobby-mock.service.ts) | ✅ Completo (mock) |
| Lobby page (UI + lógica) | [lobby-page.ts](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/features/lobby/pages/lobby-page/lobby-page.ts) / [lobby-page.html](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/features/lobby/pages/lobby-page/lobby-page.html) | ✅ Funcional (contra mock) |
| Routing lobby | [app.routes.ts](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/app.routes.ts) | ✅ Ruta `/lobby` existe |

---

## 🔴 Lo que falta — FRONTEND puro (no depende del backend)

Estas cosas se pueden hacer YA, sin esperar a nadie:

### 1. `GameState` interface incompleta
La interface en `websocket.service.ts` (línea 5-12) solo tiene:
```ts
matchId, status, currentTurnPlayerId, phase
```
**Falta**: todo el estado del tablero que Miembro 5 (Tomi) y Miembro 7 (Damián) van a necesitar para renderizar. Como mínimo:
- `players: PlayerBoardState[]` (mano, activo, banca, premios, descarte, mazo restante)
- `turnFlags` (qué acciones están habilitadas este turno)
- `gameLog` (últimas entradas del log para el visualizer de Damián)

> [!TIP]
> No necesitás el backend para esto — definí las interfaces TypeScript basándote en lo que dice el SDD del Miembro 5 (`GameState`, `PlayerState`, `PokemonInPlay`, `TurnFlags`).

### 2. Faltan tipos de acción en `action.service.ts`
Tiene 4 acciones: `AttachEnergy`, `PlayBasicPokemon`, `EndTurn`, `Attack`.

**Faltan** según el SDD del Miembro 6:
- `DrawCardRequest`
- `PlayTrainerRequest`
- `RetreatRequest`
- `UseAbilityRequest`
- `EvolveRequest`
- `SelectActivePokemonRequest` (para setup y cuando muere el activo)

### 3. No hay selector de mazos real
En [lobby-page.ts línea 26](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/src/app/features/lobby/pages/lobby-page/lobby-page.ts#L26) y en el template (líneas 70-77) el selector de deck es:
```html
<option value="deck-001">Starter Deck</option>
<option value="deck-002">Competitive Deck</option>
```
**Falta**: consumir el endpoint `GET /api/decks` (del Miembro 2 - Lucho) para listar los mazos **reales** del jugador.

### 4. No hay ruta ni navegación al juego
Cuando ambos jugadores están "ready", la partida debería arrancar y navegar a `/game/:matchId`. No existe:
- La ruta `/game/:matchId` en `app.routes.ts`
- La lógica de detección "todos listos → iniciar partida" (ni en mock ni en real)
- Un componente placeholder `GamePage` aunque sea vacío

### 5. No hay `LobbyHttpService` (servicio real contra API REST)
El lobby mock funciona 100% local, pero el backend expone endpoints REST (`POST /api/matches`, `POST /api/matches/{id}/join`). **Falta** un servicio que hable con esos endpoints y que implemente la misma interfaz `LobbyTransport`.

---

## 🟠 Lo que falta — Requiere BACKEND terminado (Miembro 4 BE)

Estas cosas no se pueden PROBAR sin el backend, pero se pueden PREPARAR:

### 6. WebSocket real (STOMP/SockJS)
Todo `websocket.service.ts` es mock. Necesita:
- Instalar dependencias: `@stomp/stompjs` + `sockjs-client`
- `connect()` real contra `/ws` del backend
- `subscribeToGameState()` suscribiéndose a `/topic/match/{matchId}`
- Reconexión con exponential backoff (no el `setTimeout(3000)` que hay ahora)
- Parsing del `GameSnapshot` JSON que envía el backend

**Depende de**: que el BE tenga `GameWebSocketController` configurado (Miembro 6 BE — Charli) y el endpoint `/ws` (config de Spring STOMP).

### 7. Action dispatch real
`dispatch()` en `action.service.ts` necesita enviar por STOMP a:
```
/app/matches/{matchId}/actions
```
con el DTO polimórfico serializado.

**Depende de**: `GameWebSocketController` del BE (Miembro 6) + `MatchPlayService` (Miembro 4 BE) + `GameEngine` (Miembro 6 BE).

### 8. Lobby contra API REST real
Reemplazar `LobbyMockService` por un `LobbyHttpService` que llame:
- `POST /api/matches` → crear partida
- `POST /api/matches/{id}/join` → unirse
- `GET /api/matches` → listar partidas disponibles

**Depende de**: `MatchController` del BE (Miembro 4 BE).

---

## 🔵 Lo que falta — BACKEND del Miembro 4

Según [resumen_responsabilidades.html](file:///C:/Users/noteb/OneDrive/Escritorio/tpi-pokemon-2w2-19/FE/docs/resumen_responsabilidades.html), TODO el backend del Miembro 4 está pendiente:

| Pieza | Qué es |
|-------|--------|
| `Match` entity | Con `@Version` para optimistic locking, `updatedAt` |
| `GameSnapshot` entity | Append-only (solo INSERT), JSON del estado completo |
| `GameLog` entity | Inmutable, registra cada acción con turnNumber, playerId, actionType, payload, timestamp |
| `MatchRepository` | JPA repo para Match |
| `GameLogRepository` | JPA repo para GameLog |
| `GameSnapshotRepository` | JPA repo para GameSnapshot |
| `MatchService` | Lógica de negocio para crear/unirse a partidas |
| `GameLogService` | Servicio para registrar acciones |
| `GamePersistenceService` | Guardar/cargar snapshots (crítico para RF-05 reconexión) |
| `MatchController` | `POST /api/matches`, `POST /api/matches/{id}/join`, `GET /api/matches` |
| DTOs | `CreateMatchRequest`, `JoinMatchRequest`, `MatchDTO`, `LobbyMatchDTO`, `GameLogEntryDTO` |
| `ConcurrentActionException` | HTTP 409 cuando `@Version` detecta colisión |

---

## 📋 Plan de acción recomendado (por prioridad)

### Podés hacer AHORA (Frontend puro):
1. **Completar la interface `GameState`** con las propiedades del tablero (PlayerState, PokemonInPlay, TurnFlags)
2. **Agregar los tipos de acción faltantes** en `action.service.ts`
3. **Crear la ruta `/game/:matchId`** con un componente placeholder
4. **Implementar lógica de "todos listos → navegar al juego"** en el lobby

### Podés PREPARAR (sin backend, pero con la interfaz lista):
5. **Crear `LobbyHttpService`** que implemente `LobbyTransport` pero llame a la API REST — deja un TODO para cuando el BE esté ready
6. **Implementar la conexión STOMP real** en `websocket.service.ts` — se puede escribir el código y testearlo cuando el BE levante

### Necesitás implementar en el BACKEND:
7. **Entities + Repositories** (Match, GameSnapshot, GameLog)
8. **Services** (MatchService, GameLogService, GamePersistenceService)
9. **MatchController** con los endpoints REST
10. **DTOs y ConcurrentActionException**
