import { Injectable, inject } from '@angular/core';
import { WebsocketService } from './websocket.service';

// Polymorphic action types (Strictly typed, zero `any`)
export interface BaseActionRequest {
  type: string;
  playerId: string;
}

export interface AttachEnergyRequest extends BaseActionRequest {
  type: 'ATTACH_ENERGY';
  pokemonId: string;
  energyCardId: string;
}

export interface PlayBasicPokemonRequest extends BaseActionRequest {
  type: 'PLAY_BASIC_POKEMON';
  pokemonCardId: string;
  benchIndex: number; // 0 to 4
}

export interface EndTurnRequest extends BaseActionRequest {
  type: 'END_TURN';
}

export interface AttackRequest extends BaseActionRequest {
  type: 'ATTACK';
  attackIndex: number;
  targetPokemonId?: string; // Optional if targeting bench, otherwise active
}

export type GameActionRequest = 
  | AttachEnergyRequest 
  | PlayBasicPokemonRequest 
  | EndTurnRequest
  | AttackRequest;

/**
 * Dispatcher service to send actions from the UI to the backend via WebSocket.
 */
@Injectable({ providedIn: 'root' })
export class ActionService {
  private wsService = inject(WebsocketService);

  dispatch(matchId: string, action: GameActionRequest): void {
    if (!this.wsService.isConnected()) {
      console.warn('[ActionService] Cannot dispatch action: WebSocket is disconnected');
      return;
    }

    // TODO: (Phase 5+) Send action via STOMP to the backend
    // this.wsService.stompClient.send(`/app/matches/${matchId}/actions`, {}, JSON.stringify(action));
    
    console.log(`[ActionService Mock] Action sent to match ${matchId}:`, action);
  }
}
