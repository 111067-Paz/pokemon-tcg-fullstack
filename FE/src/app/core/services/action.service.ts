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

export interface DeclareAttackRequest extends BaseActionRequest {
  type: 'DECLARE_ATTACK';
  attackIndex: number;    // Índice del ataque seleccionado (0 o 1)
  targetPokemonId?: string; // Opcional, si el ataque permite elegir un objetivo en la banca
  chosenAttackIndex?: number;
  chooseOption?: boolean;
  targetPokemonIds?: string[];
}

export interface DrawCardRequest extends BaseActionRequest {
  type: 'DRAW_CARD';      // Robar carta en la fase de robar (si el flujo requiere acción explícita)
}

export interface PlayItemRequest extends BaseActionRequest {
  type: 'PLAY_ITEM';
  itemCardId: string;
  targetPokemonId?: string;
}

export interface PlaySupporterRequest extends BaseActionRequest {
  type: 'PLAY_SUPPORTER';
  supporterCardId: string;
  targetPokemonId?: string;
}

export interface PlayStadiumRequest extends BaseActionRequest {
  type: 'PLAY_STADIUM';
  stadiumCardId: string;
}

export interface AttachToolRequest extends BaseActionRequest {
  type: 'ATTACH_TOOL';
  toolCardId: string;
  targetPokemonId: string;
}

export interface RetreatPokemonRequest extends BaseActionRequest {
  type: 'RETREAT_POKEMON';
  activePokemonId: string;        // ID de la instancia del Pokémon activo que se retira
  targetBenchPokemonId: string;   // ID del Pokémon de la banca que va a pasar a ser activo
  energyCardIdsToDiscard: string[]; // IDs de las cartas de energía unidas que se descartan como costo
}

export interface UseAbilityRequest extends BaseActionRequest {
  type: 'USE_ABILITY';
  pokemonId: string;       // ID de la instancia del Pokémon que posee la habilidad
  abilityIndex: number;    // Índice de la habilidad en la lista de abilities de la carta
  sourcePokemonId?: string;
  targetPokemonId?: string;
}

export interface EvolvePokemonRequest extends BaseActionRequest {
  type: 'EVOLVE_POKEMON';
  pokemonInPlayId: string; // ID de la instancia en juego (activo o banca) que va a evolucionar
  evolutionCardId: string; // ID de la carta de evolución en la mano
}

export interface SelectActivePokemonRequest extends BaseActionRequest {
  type: 'SELECT_ACTIVE_POKEMON';
  pokemonCardId: string;   // ID de la carta (si es desde la mano en setup) o de la instancia (si es desde la banca)
  isFromBench: boolean;    // true si se promueve desde banca (tras un K.O.), false si se coloca de la mano (setup inicial)
}

export interface ResolveMulliganRequest extends BaseActionRequest {
  type: 'MULLIGAN_DECISION';
  needsMulligan: boolean;
}

export interface SetupPlacementRequest extends BaseActionRequest {
  type: 'SETUP_PLACEMENT';
  activeCardId: string;     // instanceId (UUID) de la carta básica elegida como Activo
  benchCardIds: string[];   // instanceIds (UUID) de las cartas básicas elegidas para la Banca
}

export interface SurrenderRequest extends BaseActionRequest {
  type: 'SURRENDER';
}

export type GameActionRequest =
  | AttachEnergyRequest
  | PlayBasicPokemonRequest
  | EndTurnRequest
  | DeclareAttackRequest
  | DrawCardRequest
  | PlayItemRequest
  | PlaySupporterRequest
  | PlayStadiumRequest
  | AttachToolRequest
  | RetreatPokemonRequest
  | UseAbilityRequest
  | EvolvePokemonRequest
  | SelectActivePokemonRequest
  | ResolveMulliganRequest
  | SetupPlacementRequest
  | SurrenderRequest;

/**
 * Dispatcher service to send actions from the UI to the backend via WebSocket.
 */
@Injectable({ providedIn: 'root' })
export class ActionService {
  private wsService = inject(WebsocketService);

  dispatch(matchId: string, action: any): void {
    if (!this.wsService.isConnected()) {
      console.warn('[ActionService] Cannot dispatch action: WebSocket is disconnected');
      return;
    }

    // Transform actions to match backend DTO field names and types
    let payload = { ...action };

    if (action.type === 'PLAY_BASIC_POKEMON') {
      // Backend expects: cardId (UUID)
      payload = {
        type: 'PLAY_BASIC_POKEMON',
        cardId: action.pokemonCardId
      };
    } else if (action.type === 'ATTACH_ENERGY') {
      // Backend expects: energyCardId (UUID), targetPokemonId (Long)
      payload = {
        type: 'ATTACH_ENERGY',
        energyCardId: action.energyCardId,
        targetPokemonId: this.getJavaUuidHashCode(action.pokemonId)
      };
    } else if (action.type === 'DECLARE_ATTACK') {
      payload = {
        type: 'DECLARE_ATTACK',
        attackIndex: action.attackIndex,
        targetPokemonId: action.targetPokemonId ? this.getJavaUuidHashCode(action.targetPokemonId) : null,
        chosenAttackIndex: action.chosenAttackIndex !== undefined ? action.chosenAttackIndex : null,
        chooseOption: action.chooseOption !== undefined ? action.chooseOption : null,
        targetPokemonIds: action.targetPokemonIds ? action.targetPokemonIds.map((uuid: string) => this.getJavaUuidHashCode(uuid)) : null
      };
    } else if (action.type === 'END_TURN') {
      payload = {
        type: 'END_TURN'
      };
    } else if (action.type === 'DRAW_CARD') {
      payload = {
        type: 'DRAW_CARD'
      };
    } else if (action.type === 'RETREAT') {
      payload = {
        type: 'RETREAT',
        replacementPokemonId: this.getJavaUuidHashCode(action.replacementPokemonId)
      };
    } else if (action.type === 'PLAY_ITEM') {
      payload = {
        type: 'PLAY_ITEM',
        cardId: action.itemCardId,
        targetPokemonId: action.targetPokemonId ? this.getJavaUuidHashCode(action.targetPokemonId) : null
      };
    } else if (action.type === 'PLAY_SUPPORTER') {
      payload = {
        type: 'PLAY_SUPPORTER',
        cardId: action.supporterCardId,
        targetPokemonId: action.targetPokemonId ? this.getJavaUuidHashCode(action.targetPokemonId) : null
      };
    } else if (action.type === 'PLAY_STADIUM') {
      payload = {
        type: 'PLAY_STADIUM',
        cardId: action.stadiumCardId
      };
    } else if (action.type === 'ATTACH_TOOL') {
      payload = {
        type: 'ATTACH_TOOL',
        cardId: action.toolCardId,
        targetPokemonId: this.getJavaUuidHashCode(action.targetPokemonId)
      };
    } else if (action.type === 'USE_ABILITY') {
      payload = {
        type: 'USE_ABILITY',
        pokemonId: this.getJavaUuidHashCode(action.pokemonId),
        abilityIndex: action.abilityIndex,
        sourcePokemonId: action.sourcePokemonId ? this.getJavaUuidHashCode(action.sourcePokemonId) : null,
        targetPokemonId: action.targetPokemonId ? this.getJavaUuidHashCode(action.targetPokemonId) : null
      };
    } else if (action.type === 'MULLIGAN_DECISION') {
      payload = {
        type: 'MULLIGAN_DECISION',
        needsMulligan: action.needsMulligan
      };
    } else if (action.type === 'SETUP_PLACEMENT') {
      // Backend matches cards by their instance UUID (raw string), like PLAY_BASIC_POKEMON
      payload = {
        type: 'SETUP_PLACEMENT',
        activeCardId: action.activeCardId,
        benchCardIds: action.benchCardIds || []
      };
    } else if (action.type === 'EVOLVE_POKEMON') {
      payload = {
        type: 'EVOLVE_POKEMON',
        cardId: action.evolutionCardId,
        targetPokemonId: this.getJavaUuidHashCode(action.pokemonInPlayId)
      };
    } else if (action.type === 'SURRENDER') {
      payload = {
        type: 'SURRENDER'
      };
    }

    this.wsService.send(`/app/matches/${matchId}/actions`, payload);
    console.log(`[ActionService] Action dispatched to match ${matchId}:`, payload);
  }

  private getJavaUuidHashCode(uuidStr: string): number {
    const hex = uuidStr.replace(/-/g, '');
    if (hex.length !== 32) return 0;

    const mostSigHex = hex.substring(0, 16);
    const leastSigHex = hex.substring(16, 32);

    const mostSig = BigInt('0x' + mostSigHex);
    const leastSig = BigInt('0x' + leastSigHex);

    const hilo = mostSig ^ leastSig;

    const high32 = Number(hilo >> 32n) & 0xffffffff;
    const low32 = Number(hilo & 0xffffffffn) & 0xffffffff;

    const hash = high32 ^ low32;
    return (hash << 0);
  }
}
