import { InjectionToken } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Room,
  Player,
  LobbyAction,
  ConnectionState
} from './lobby.models';

export const LOBBY_TRANSPORT = new InjectionToken<LobbyTransport>('LobbyTransport');

/**
 * Transport abstraction for lobby operations.
 * Implemented by LobbyWebSocketService (real WebSocket + STOMP), wired
 * via LOBBY_TRANSPORT in app.config.ts.
 */
export interface LobbyTransport {
  readonly connectionState$: Observable<ConnectionState>;
  readonly rooms$: Observable<Room[]>;
  readonly currentMatches$: Observable<Room[]>;


  createRoom(name: string, deckId: string): Promise<Room>;
  joinRoom(roomId: string, deckId: string): Promise<Room>;
  leaveRoom(roomId: string): Promise<void>;
  setReady(roomId: string, isReady: boolean): Promise<void>;
  reconnect(roomId: string, playerId: string): Promise<Room>;
  deleteMatch(roomId: string): Promise<void>;
  surrenderMatch(roomId: string): Promise<void>;

  disconnect(): void;
}
