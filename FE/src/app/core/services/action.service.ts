import { Injectable, inject } from '@angular/core';
import { WebsocketService } from './websocket.service';

// Polymorphic action types (Strictly typed, zero `any`)
export interface BaseActionRequest {
  type: string;
  playerId: string;
}

export interface AttachEnergyRequest extends BaseActionRequest {
  type: 'ATTACH_ENERGY';
  pokemonId: string;      // ID de la instancia del Pokémon en mesa
  energyCardId: string;   // ID de la carta de Energía en mano
}

export interface PlayBasicPokemonRequest extends BaseActionRequest {
  type: 'PLAY_BASIC_POKEMON';
  pokemonCardId: string;  // ID de la carta Pokémon en mano
  benchIndex: number;     // Índice del slot de banca (0 a 4)
}

export interface EndTurnRequest extends BaseActionRequest {
  type: 'END_TURN';
}

export interface AttackRequest extends BaseActionRequest {
  type: 'ATTACK';
  attackIndex: number;    // Índice del ataque seleccionado (0 o 1)
  targetPokemonId?: string; // Opcional, si el ataque permite elegir un objetivo en la banca
}

export interface DrawCardRequest extends BaseActionRequest {
  type: 'DRAW_CARD';      // Robar carta en la fase de robar (si el flujo requiere acción explícita)
}

export interface PlayTrainerRequest extends BaseActionRequest {
  type: 'PLAY_TRAINER';
  trainerCardId: string;  // ID de la carta de Entrenador en mano
  targetPokemonId?: string; // Opcional, si la carta de entrenador se aplica a un Pokémon específico
}

export interface RetreatRequest extends BaseActionRequest {
  type: 'RETREAT';
  activePokemonId: string;        // ID de la instancia del Pokémon activo que se retira
  targetBenchPokemonId: string;   // ID del Pokémon de la banca que va a pasar a ser activo
  energyCardIdsToDiscard: string[]; // IDs de las cartas de energía unidas que se descartan como costo
}

export interface UseAbilityRequest extends BaseActionRequest {
  type: 'USE_ABILITY';
  pokemonId: string;      // ID del Pokémon que posee la habilidad
  abilityId: string;      // ID de la habilidad a activar
  targetPokemonId?: string; // Opcional, si la habilidad requiere un objetivo
}

export interface EvolveRequest extends BaseActionRequest {
  type: 'EVOLVE';
  pokemonInPlayId: string; // ID de la instancia en juego (activo o banca) que va a evolucionar
  evolutionCardId: string; // ID de la carta de evolución en la mano
}

export interface SelectActivePokemonRequest extends BaseActionRequest {
  type: 'SELECT_ACTIVE_POKEMON';
  pokemonCardId: string;   // ID de la carta (si es desde la mano en setup) o de la instancia (si es desde la banca)
  isFromBench: boolean;    // true si se promueve desde banca (tras un K.O.), false si se coloca de la mano (setup inicial)
}

export type GameActionRequest = 
  | AttachEnergyRequest 
  | PlayBasicPokemonRequest 
  | EndTurnRequest
  | AttackRequest
  | DrawCardRequest
  | PlayTrainerRequest
  | RetreatRequest
  | UseAbilityRequest
  | EvolveRequest
  | SelectActivePokemonRequest;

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
