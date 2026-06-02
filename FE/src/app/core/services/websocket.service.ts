import { Injectable, signal, WritableSignal } from '@angular/core';

export type TurnPhase = 'SETUP' | 'DRAW' | 'MAIN' | 'ATTACK' | 'BETWEEN_TURNS';

export type SpecialCondition = 'ASLEEP' | 'BURNED' | 'POISONED' | 'CONFUSED' | 'PARALYZED';

export type CardSupertype = 'POKEMON' | 'TRAINER' | 'ENERGY';

/**
 * Representación simplificada de una Carta TCG.
 * @lucianopaz (Miembro 1) alimentará este catálogo.
 */
export interface CardDTO {
  id: string;          // UUID único de la instancia de carta
  name: string;
  supertype: CardSupertype;
  imageUrl?: string;   // URL de la imagen de pokemontcg.io
  hp?: number;         // HP base (solo si es POKEMON)
  stage?: string;      // BASIC, STAGE1, STAGE2 (solo si es POKEMON)
  retreatCost?: number;// Costo de retirada en cantidad de energías (solo si es POKEMON)
}

/**
 * TODO @damian (Miembro 7): Usar esta interfaz para renderizar los Pokémon en juego.
 * Muestra el daño acumulado, energías unidas y estados alterados en tiempo real.
 */
export interface PokemonInPlayDTO {
  id: string;                            // ID único de la instancia en juego para trackear componentes trackBy
  card: CardDTO;                         // Carta base (de acá sacás el nombre, HP base, etc.)
  damageCounters: number;                // Multiplicar por 10 para obtener el daño real (ej: 3 = 30 de daño)
  specialConditions: SpecialCondition[]; // Estados alterados activos. Renderizar overlays (dormido, paralizado, etc.)
  attachedEnergy: CardDTO[];             // Lista de cartas de Energía unidas a este Pokémon
  evolvedFrom?: CardDTO;                 // Carta base previa de la que evolucionó (útil para menús de devolución/logs)
}

/**
 * TODO @tomi (Miembro 5): Usar esta interfaz para armar la mesa de juego (Board Setup).
 * Contiene todas las zonas del campo para un jugador determinado.
 */
export interface PlayerBoardState {
  playerId: string;
  username: string;
  hand: CardDTO[];                       // Cartas en mano del jugador (ocultas para el oponente en el FE)
  active: PokemonInPlayDTO | null;       // Pokémon activo en el ring
  bench: (PokemonInPlayDTO | null)[];    // Banca: Array de longitud fija 5. Renderizar slots vacíos/llenos.
  prizes: CardDTO[];                     // Premios restantes (boca abajo, solo mostramos el dorso)
  discardPile: CardDTO[];                // Pila de descarte (pública, permite clickear para ver lista)
  deckCount: number;                     // Cantidad de cartas restantes en el mazo (para evitar DECK_OUT)
  mulligans: number;                     // Contador de mulligans durante la fase de SETUP
  isReady: boolean;                      // Flag de confirmación para pasar la fase de setup/mulligan
}

/**
 * TODO @tomi (Miembro 5) & @lucas (Miembro 4): 
 * Utilizar estos flags reactivos para habilitar/deshabilitar los botones de acción en la barra de control
 * (action-bar component) y prevenir envíos de acciones inválidas.
 */
export interface TurnFlags {
  canDrawCard: boolean;          // Habilitar botón de robar (fase DRAW)
  canAttachEnergy: boolean;      // Habilitar arrastrar energía (máx 1 por turno principal)
  canPlayBasicPokemon: boolean;  // Habilitar jugar Pokémon básico a la banca
  canRetreat: boolean;           // Habilitar botón de Retirada
  canAttack: boolean;            // Habilitar botones de ataque
  canEvolve: boolean;            // Habilitar menú contextual de Evolución
  canPlayTrainer: boolean;       // Habilitar jugar carta de Entrenador (TrainerCard)
}

/**
 * Estado global inmutable de la partida.
 * Expueto de forma reactiva por WebsocketService.gameState()
 */
export interface GameState {
  matchId: string | null;
  status: 'WAITING' | 'IN_PROGRESS' | 'FINISHED';
  currentTurnPlayerId: string | null;    // Compara con tu propio ID para saber si es "Tu Turno"
  phase: TurnPhase | null;
  turnNumber: number;
  players: PlayerBoardState[];           // players[0] suele ser el jugador local, players[1] el oponente (o viceversa)
  turnFlags: TurnFlags | null;           // Flags de control del turno activo
  winnerPlayerId: string | null;         // ID del ganador cuando status === 'FINISHED'
  logs: string[];                        // TODO @damian (Miembro 7): Alimentar el Log Visualizer en tiempo real con este array
}

/**
 * Core WebSocket service to handle real-time game communication.
 * Connects to the Spring Boot /ws endpoint using SockJS/STOMP.
 */
@Injectable({ providedIn: 'root' })
export class WebsocketService {
  // Central reactive signal for the game state that will feed the board UI (Member 5 & 7)
  readonly gameState: WritableSignal<GameState> = signal({
    matchId: null,
    status: 'WAITING',
    currentTurnPlayerId: null,
    phase: null,
    turnNumber: 0,
    players: [],
    turnFlags: null,
    winnerPlayerId: null,
    logs: []
  });

  readonly isConnected = signal(false);
  readonly isReconnecting = signal(false);

  // TODO: Add STOMP client instance
  // private stompClient: any;

  constructor() {
    // TODO: (Phase 5+) Initialize SockJS and STOMP client
    // const socket = new SockJS('/ws');
    // this.stompClient = Stomp.over(socket);
  }

  connect(): void {
    // TODO: Implement real connection with SockJS/STOMP
    // this.stompClient.connect({}, (frame: any) => {
    //   this.isConnected.set(true);
    //   this.isReconnecting.set(false);
    //   this.subscribeToGameState();
    // }, (error: any) => {
    //   this.handleDisconnect();
    // });
    
    // Mock connection
    this.isConnected.set(true);
    this.isReconnecting.set(false);
    console.log('[WebSocket Mock] Connected');
  }

  disconnect(): void {
    // TODO: Disconnect STOMP client cleanly
    // if (this.stompClient) {
    //   this.stompClient.disconnect();
    // }
    this.isConnected.set(false);
    this.isReconnecting.set(false);
    console.log('[WebSocket Mock] Disconnected');
  }

  private handleDisconnect(): void {
    this.isConnected.set(false);
    this.isReconnecting.set(true);
    
    // TODO: Implement exponential backoff for reconnection
    setTimeout(() => {
      console.log('[WebSocket Mock] Attempting to reconnect...');
      this.connect();
    }, 3000);
  }

  // private subscribeToGameState(): void {
  //   // TODO: Subscribe to the match topic based on current matchId
  //   this.stompClient.subscribe(`/topic/match/${this.gameState().matchId}`, (message: any) => {
  //     const state = JSON.parse(message.body);
  //     this.gameState.set(state);
  //   });
  // }
}
