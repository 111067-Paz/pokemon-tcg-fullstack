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
 * This interface allows swapping the mock implementation
 * with a real WebSocket transport later without touching consumers.
 *
 * TODO (Member 4): Replace LobbyMockService with real WebSocket + STOMP implementation.
 * The interface contract must remain identical.
 */
export interface LobbyTransport {
  readonly connectionState$: Observable<ConnectionState>;
  readonly rooms$: Observable<Room[]>;

  createRoom(name: string, deckId: string): Promise<Room>;
  joinRoom(roomId: string, deckId: string): Promise<Room>;
  leaveRoom(roomId: string): Promise<void>;
  setReady(roomId: string, isReady: boolean): Promise<void>;
  reconnect(roomId: string, playerId: string): Promise<Room>;

  disconnect(): void;
}
