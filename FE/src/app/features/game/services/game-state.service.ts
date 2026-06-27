import { Injectable, signal, computed, inject } from '@angular/core';
import { GameState, CardDTO } from '../models/game.model';
import { CardService } from '../../pokedex/data-access/card.service';
import { AuthService } from '../../../core/services/auth.service';
import { WebsocketService } from '../../../core/services/websocket.service';
import { AlertService } from '../../../core/services/alert.service';



@Injectable({
  providedIn: 'root'
})
export class GameStateService {
  private readonly cardService = inject(CardService);
  private readonly authService = inject(AuthService);
  private readonly wsService = inject(WebsocketService);
  private readonly alertService = inject(AlertService);

  // Dynamic player ID derived from the authenticated trainer session
  readonly myPlayerId = computed(() => {
    const user = this.authService.currentPlayer();
    return user ? user.userId.toString() : 'player-1';
  });

  // Señal para controlar la carta en zoom detallado
  readonly zoomedCard = signal<CardDTO | null>(null);
  readonly showPokemonSprites = signal<boolean>(true);
  readonly cardlessActive = signal<boolean>(false);

  zoomCard(card: CardDTO | null): void {
    this.zoomedCard.set(card);
  }

  closeZoom(): void {
    this.zoomedCard.set(null);
  }

  readonly availableCards = signal<CardDTO[]>([]);

  // Derived directly from the backend status to prevent desynchronization
  readonly setupStep = computed<'MULLIGAN' | 'ACTIVE_SETUP' | 'READY'>(() => {
    const status = this.gameState().status;
    if (status === 'MULLIGAN_PENDING') {
      return 'MULLIGAN';
    } else if (status === 'SETUP_PLACEMENT' || status === 'SETUP') {
      return 'ACTIVE_SETUP';
    } else {
      return 'READY';
    }
  });


  // Estado del juego centralizado reactivo
  private static createInitialState(): GameState {
    return {
      matchId: '',
      status: 'WAITING',
      currentPlayerId: '',
      turnNumber: 1,
      phase: 'DRAW',
      turnFlags: {
        canDrawCard: false,
        canPlayBasicPokemon: false,
        canEvolvePokemon: false,
        canAttachEnergy: false,
        canPlayTrainer: false,
        canRetreat: false,
        canUseAbility: false,
        canAttack: false,
        canEndTurn: false,
        hasDrawnCard: false,
        hasAttachedEnergy: false,
        hasRetreated: false,
        hasUsedAbility: false
      },
      player: {
        id: '',
        name: 'Player 1',
        active: null,
        bench: Array(5).fill(null),
        hand: [],
        prizes: Array(6).fill(null).map(() => ({ isRevealed: false })),
        deckCount: 60,
        discardPile: []
      },
      opponent: {
        id: '',
        name: 'Player 2',
        active: null,
        bench: Array(5).fill(null),
        handCount: 0,
        prizesCount: 0,
        deckCount: 60,
        discardPile: []
      },
      winnerId: null,
      victoryType: null,
      coinFlipResult: null,
      mulligansCount: { player: 0, opponent: 0 },
      mulliganRevealedCards: [],
      mulliganExtraDraws: 0,
      timeRemaining: 120
    };
  }

  readonly gameState = signal<GameState>(GameStateService.createInitialState());

  // Clears any leftover state from a previous match (e.g. a stale 'FINISHED'
  // status and old board) before a new matchId starts loading. Without this,
  // board-page briefly re-renders the previous match's victory screen/board
  // for one frame while the new match's WS state is still in flight.
  resetState(): void {
    this.gameState.set(GameStateService.createInitialState());
  }


  // Señales Computadas Útiles
  readonly isMyTurn = computed(() => {
    return this.gameState().status === 'ACTIVE' && this.gameState().currentPlayerId === this.myPlayerId();
  });

  readonly currentPhase = computed(() => this.gameState().phase);
  readonly matchStatus = computed(() => this.gameState().status);

  // Temporizador regresivo interno para demo
  private timerInterval?: any;

  constructor() {
    // Dynamically initialize the local player info based on the authenticated session
    const user = this.authService.currentPlayer();
    if (user) {
      this.gameState.update(state => ({
        ...state,
        currentPlayerId: user.userId.toString(),
        player: {
          ...state.player,
          id: user.userId.toString(),
          name: user.username
        }
      }));
    }
    
    this.startCountdown();
    this.loadRealCards();
  }

  private loadRealCards(): void {
    this.cardService.getCards({}).subscribe({
      next: (backendCards) => {
        if (backendCards && backendCards.length > 0) {
          const mapped: CardDTO[] = backendCards.map(c => ({
            id: c.id,
            name: c.name,
            supertype: c.supertype === 'POKEMON' ? 'Pokémon' : c.supertype === 'TRAINER' ? 'Trainer' : 'Energy',
            subtypes: c.subtypes || [],
            hp: c.hp?.toString(),
            types: c.pokemonType ? [c.pokemonType] : c.energyType ? [c.energyType] : [],
            imageUrl: c.imageUrlLarge || c.imageUrlSmall,
            imageUrlSmall: c.imageUrlSmall,
            imageUrlHiRes: c.imageUrlLarge,
            attacks: c.attacks || [],
            abilities: c.abilities || []
          }));
          this.availableCards.set(mapped);
          console.log(`[GameStateService] Loaded ${mapped.length} real cards from backend.`);
        }
      },
      error: (err) => {
        console.warn('[GameStateService] Error connecting to backend. Using card mock fallback.', err);
      }
    });
  }

  // NOTE: All game actions (draw, attach energy, attack, retreat, evolve, end
  // turn, phase changes, etc.) are authoritative on the SERVER. Per the TPI spec
  // (RF-06 / RNF-05): "El frontend no debe tomar decisiones de juego ni modificar
  // el estado localmente — solo presenta lo que el servidor indica." Components
  // dispatch the action over WebSocket and the board re-renders from the secure
  // server view pushed back via WebsocketService.gameState. There is intentionally
  // NO local simulation of game state here.

  // --- GESTIÓN DE TIEMPO / CUENTA REGRESIVA (display only) ---

  private startCountdown(): void {
    if (this.timerInterval) clearInterval(this.timerInterval);

    this.timerInterval = setInterval(() => {
      if (this.gameState().status === 'ACTIVE') {
        this.gameState.update(state => {
          if (state.timeRemaining <= 1) {
            // Time limit reached: ask the SERVER to end the turn (it is the
            // authority). We never switch turns locally.
            if (this.wsService.isConnected() && this.isMyTurn()) {
              this.wsService.send(`/app/matches/${state.matchId}/actions`, {
                type: 'END_TURN'
              });
            }
            return {
              ...state,
              timeRemaining: 120
            };
          }
          return {
            ...state,
            timeRemaining: state.timeRemaining - 1
          };
        });
      }
    }, 1000);
  }

  ngOnDestroy(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
    }
  }
}
