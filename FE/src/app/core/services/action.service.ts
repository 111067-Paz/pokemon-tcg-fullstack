import { Injectable, inject, effect } from '@angular/core';
import { WebsocketService } from './websocket.service';

// Polymorphic action types (Strictly typed, zero `any`)
export interface BaseActionRequest {
  type: string;
  playerId: string;
}

export interface AttachEnergyRequest extends BaseActionRequest {
  type: 'ATTACH_ENERGY';
  pokemonId: string;      // Instance ID of the Pokémon on the board
  energyCardId: string;   // ID of the Energy card in hand
}

export interface PlayBasicPokemonRequest extends BaseActionRequest {
  type: 'PLAY_BASIC_POKEMON';
  pokemonCardId: string;  // ID of the Pokémon card in hand
  benchIndex: number;     // Bench slot index (0 to 4)
}

export interface EndTurnRequest extends BaseActionRequest {
  type: 'END_TURN';
}

export interface DeclareAttackRequest extends BaseActionRequest {
  type: 'DECLARE_ATTACK';
  attackIndex: number;    // Index of the selected attack (0 or 1)
  targetPokemonId?: string; // Optional, if the attack allows choosing a target on the bench
  chosenAttackIndex?: number;
  chooseOption?: boolean;
  targetPokemonIds?: string[];
}

export interface DrawCardRequest extends BaseActionRequest {
  type: 'DRAW_CARD';      // Draw a card during the draw phase (if the flow requires an explicit action)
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
  activePokemonId: string;        // Instance ID of the active Pokémon that retreats
  targetBenchPokemonId: string;   // ID of the bench Pokémon that will become active
  energyCardIdsToDiscard: string[]; // IDs of the attached energy cards discarded as retreat cost
}

export interface UseAbilityRequest extends BaseActionRequest {
  type: 'USE_ABILITY';
  pokemonId: string;       // Instance ID of the Pokémon that owns the ability
  abilityIndex: number;    // Index of the ability in the card's ability list
  sourcePokemonId?: string;
  targetPokemonId?: string;
}

export interface EvolvePokemonRequest extends BaseActionRequest {
  type: 'EVOLVE_POKEMON';
  pokemonInPlayId: string; // Instance ID of the in-play Pokémon (active or bench) to evolve
  evolutionCardId: string; // ID of the evolution card in hand
}

export interface SelectActivePokemonRequest extends BaseActionRequest {
  type: 'SELECT_ACTIVE_POKEMON';
  pokemonCardId: string;   // Card ID (from hand during setup) or instance ID (from bench)
  isFromBench: boolean;    // true if promoted from bench (after a K.O.), false if placed from hand (initial setup)
}

export interface ResolveMulliganRequest extends BaseActionRequest {
  type: 'MULLIGAN_DECISION';
  needsMulligan: boolean;
}

export interface SetupPlacementRequest extends BaseActionRequest {
  type: 'SETUP_PLACEMENT';
  activeCardId: string;     // instanceId (UUID) of the basic card chosen as Active
  benchCardIds: string[];   // instanceIds (UUID) of the basic cards chosen for the Bench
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

  // Tracks the most recently dispatched action so it can be retried once if the
  // backend rejects it with a 409 (optimistic-lock conflict on the match row —
  // e.g. two players confirming SETUP_PLACEMENT at the same instant). Without
  // this, the WS dispatch is fire-and-forget: the losing player's action is
  // silently dropped server-side and the match can get stuck forever waiting
  // for an action that already "succeeded" from the client's point of view.
  private lastDispatch: { matchId: string; payload: unknown } | null = null;
  private retriedLastDispatch = false;

  constructor() {
    effect(() => {
      const error = this.wsService.lastActionError();
      if (!error || !this.lastDispatch || this.retriedLastDispatch) {
        return;
      }
      if (error.status === 409) {
        this.retriedLastDispatch = true;
        const { matchId, payload } = this.lastDispatch;
        console.warn('[ActionService] Action conflicted (409), retrying once:', error.message);
        setTimeout(() => {
          this.wsService.send(`/app/matches/${matchId}/actions`, payload);
        }, 300 + Math.random() * 300);
      }
    });
  }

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
    this.lastDispatch = { matchId, payload };
    this.retriedLastDispatch = false;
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
