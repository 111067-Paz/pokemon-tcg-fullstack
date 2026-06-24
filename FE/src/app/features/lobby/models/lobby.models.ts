import { signal, computed, WritableSignal } from '@angular/core';

/**
 * Connection status for the lobby transport layer.
 */
export type ConnectionStatus = 'disconnected' | 'connecting' | 'connected' | 'reconnecting' | 'error';

/**
 * Player representation in a room.
 */
export interface Player {
  id: string;
  username: string;
  deckId: string;
  isReady: boolean;
  joinedAt: Date;
}

/**
 * Room / Lobby room state.
 */
export interface Room {
  id: string;
  name: string;
  hostId: string;
  players: Player[];
  maxPlayers: number;
  status: 'WAITING' | 'SETUP' | 'COIN_FLIP_PENDING' | 'MULLIGAN_PENDING' | 'SETUP_PLACEMENT' | 'ACTIVE' | 'FINISHED';
  createdAt: Date;
}

/**
 * Actions that can be performed in the lobby.
 */
export type LobbyAction =
  | { type: 'create-room'; payload: { name: string; deckId: string } }
  | { type: 'join-room'; payload: { roomId: string; deckId: string } }
  | { type: 'leave-room'; payload: { roomId: string } }
  | { type: 'set-ready'; payload: { roomId: string; isReady: boolean } }
  | { type: 'reconnect'; payload: { roomId: string; playerId: string } };

/**
 * Current connection state exposed by the transport.
 */
export interface ConnectionState {
  status: ConnectionStatus;
  lastError?: string;
  currentRoomId?: string;
  currentPlayerId?: string;
}
