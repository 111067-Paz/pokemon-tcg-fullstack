import { Injectable, signal, computed, inject } from '@angular/core';
import { GameState, CardDTO, PokemonState, TurnFlags, MatchStatus, TurnPhase } from '../models/game.model';
import { CardService } from '../../pokedex/data-access/card.service';
import { AuthService } from '../../../core/services/auth.service';
import { WebsocketService } from '../../../core/services/websocket.service';
import { AlertService } from '../../../core/services/alert.service';

// Mock of realistic XY1 cards
const XY1_CARDS: CardDTO[] = [
  {
    id: 'xy1-30',
    name: 'Pikachu',
    supertype: 'Pokémon',
    subtypes: ['Basic'],
    hp: '60',
    types: ['Lightning'],
    imageUrl: 'https://images.pokemontcg.io/xy1/30.png',
    imageUrlSmall: 'https://images.pokemontcg.io/xy1/30_hier.png',
    imageUrlHiRes: 'https://images.pokemontcg.io/xy1/30_hires.png'
  },
  {
    id: 'xy1-26',
    name: 'Froakie',
    supertype: 'Pokémon',
    subtypes: ['Basic'],
    hp: '60',
    types: ['Water'],
    imageUrl: 'https://images.pokemontcg.io/xy1/26.png',
    imageUrlSmall: 'https://images.pokemontcg.io/xy1/26_hier.png',
    imageUrlHiRes: 'https://images.pokemontcg.io/xy1/26_hires.png'
  },
  {
    id: 'xy1-9',
    name: 'Chespin',
    supertype: 'Pokémon',
    subtypes: ['Basic'],
    hp: '60',
    types: ['Grass'],
    imageUrl: 'https://images.pokemontcg.io/xy1/9.png',
    imageUrlSmall: 'https://images.pokemontcg.io/xy1/9_hier.png',
    imageUrlHiRes: 'https://images.pokemontcg.io/xy1/9_hires.png'
  },
  {
    id: 'xy1-23',
    name: 'Fennekin',
    supertype: 'Pokémon',
    subtypes: ['Basic'],
    hp: '60',
    types: ['Fire'],
    imageUrl: 'https://images.pokemontcg.io/xy1/23.png',
    imageUrlSmall: 'https://images.pokemontcg.io/xy1/23_hier.png',
    imageUrlHiRes: 'https://images.pokemontcg.io/xy1/23_hires.png'
  },
  {
    id: 'xy1-120',
    name: 'Double Colorless Energy',
    supertype: 'Energy',
    subtypes: ['Special'],
    imageUrl: 'https://images.pokemontcg.io/xy1/120.png',
    imageUrlSmall: 'https://images.pokemontcg.io/xy1/120_hier.png',
    imageUrlHiRes: 'https://images.pokemontcg.io/xy1/120_hires.png'
  },
  {
    id: 'xy1-122',
    name: 'Professor Sycamore',
    supertype: 'Trainer',
    subtypes: ['Supporter'],
    imageUrl: 'https://images.pokemontcg.io/xy1/122.png',
    imageUrlSmall: 'https://images.pokemontcg.io/xy1/122_hier.png',
    imageUrlHiRes: 'https://images.pokemontcg.io/xy1/122_hires.png'
  },
  {
    id: 'xy1-125',
    name: 'Roller Skates',
    supertype: 'Trainer',
    subtypes: ['Item'],
    imageUrl: 'https://images.pokemontcg.io/xy1/125.png',
    imageUrlSmall: 'https://images.pokemontcg.io/xy1/125_hier.png',
    imageUrlHiRes: 'https://images.pokemontcg.io/xy1/125_hires.png'
  }
];

const INITIAL_TURN_FLAGS: TurnFlags = {
  canDrawCard: true,
  canPlayBasicPokemon: true,
  canEvolvePokemon: false,
  canAttachEnergy: true,
  canPlayTrainer: true,
  canRetreat: true,
  canUseAbility: false,
  canAttack: false,
  canEndTurn: true,
  hasDrawnCard: false,
  hasAttachedEnergy: false,
  hasRetreated: false,
  hasUsedAbility: false
};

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

  zoomCard(card: CardDTO | null): void {
    this.zoomedCard.set(card);
  }

  closeZoom(): void {
    this.zoomedCard.set(null);
  }

  // Cartas disponibles cargadas desde el backend (o fallback a XY1_CARDS)
  readonly availableCards = signal<CardDTO[]>(XY1_CARDS);

  // Internal step to control the initialization sequence (SETUP) in the frontend
  readonly setupStep = signal<'COIN_FLIP' | 'DRAW_HAND' | 'MULLIGAN' | 'ACTIVE_SETUP' | 'PRIZES' | 'READY'>('COIN_FLIP');

  // Estado del juego centralizado reactivo
  readonly gameState = signal<GameState>({
    matchId: 'match-1234',
    status: 'SETUP',
    currentPlayerId: '',
    turnNumber: 0,
    phase: 'DRAW',
    turnFlags: { ...INITIAL_TURN_FLAGS, canDrawCard: false },
    player: {
      id: 'player-1',
      name: 'Tomas (You)',
      active: null,
      bench: Array(5).fill(null),
      hand: [],
      prizes: Array(6).fill(null).map(() => ({ isRevealed: false })),
      deckCount: 53,
      discardPile: []
    },
    opponent: {
      id: 'player-2',
      name: 'Ash Ketchum',
      active: null,
      bench: Array(5).fill(null),
      handCount: 0,
      prizesCount: 6,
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
  });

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

  // --- MÉTODOS DE CONTROL PARA SETUP (MONEDA, MULLIGAN, DEALT) ---

  // 1. Lanzamiento de Moneda
  triggerCoinFlip(result: 'HEADS' | 'TAILS'): void {
    this.gameState.update(state => ({
      ...state,
      coinFlipResult: result,
      currentPlayerId: result === 'HEADS' ? this.myPlayerId() : state.opponent.id
    }));
  }

  proceedToDrawHand(): void {
    this.setupStep.set('DRAW_HAND');
  }

  // 2. Robar Mano Inicial (7 cartas)
  drawStartingHand(forceMulligan: boolean = false): void {
    let hand: CardDTO[] = [];
    const cards = this.availableCards();

    if (forceMulligan) {
      // Hand composed purely of Energy and Trainer cards (No Basic Pokémon)
      const nonBasics = cards.filter(c => !(c.supertype === 'Pokémon' && c.subtypes.includes('Basic')));
      const getNonBasic = () => {
        const pool = nonBasics.length > 0 ? nonBasics : cards;
        return { ...pool[Math.floor(Math.random() * pool.length)] };
      };
      hand = Array(7).fill(null).map(() => getNonBasic());

      this.gameState.update(state => ({
        ...state,
        player: { ...state.player, hand, deckCount: 53 },
        opponent: { ...state.opponent, handCount: 7, deckCount: 53 },
        mulligansCount: { ...state.mulligansCount, player: state.mulligansCount.player + 1 }
      }));
      this.setupStep.set('MULLIGAN');
    } else {
      // Standard hand with Basic Pokémon (Guarantees at least one Basic)
      const basics = cards.filter(c => c.supertype === 'Pokémon' && c.subtypes.includes('Basic'));
      const firstBasic = { ...(basics.length > 0 ? basics[Math.floor(Math.random() * basics.length)] : cards[0]) };
      hand = [
        firstBasic,
        ...Array(6).fill(null).map(() => ({ ...cards[Math.floor(Math.random() * cards.length)] }))
      ];

      this.gameState.update(state => ({
        ...state,
        player: { ...state.player, hand, deckCount: 53 },
        opponent: { ...state.opponent, handCount: 7, deckCount: 53 }
      }));

      // Simulate opponent mulligan if triggered randomly in mock
      const opponentMulligans = Math.random() > 0.5 ? 1 : 0;
      if (opponentMulligans > 0) {
        const oppRevealed = [
          { ...cards[Math.floor(Math.random() * cards.length)] },
          { ...cards[Math.floor(Math.random() * cards.length)] }
        ];
        this.gameState.update(state => ({
          ...state,
          mulligansCount: { ...state.mulligansCount, opponent: opponentMulligans },
          mulliganExtraDraws: opponentMulligans,
          mulliganRevealedCards: oppRevealed
        }));
        this.setupStep.set('MULLIGAN');
      } else {
        this.setupStep.set('ACTIVE_SETUP');
      }
    }
  }

  // 3. Declare another Mulligan for player (reset hand)
  resetMulliganHand(): void {
    this.gameState.update(state => ({
      ...state,
      mulligansCount: { ...state.mulligansCount, player: state.mulligansCount.player + 1 }
    }));
    // Deal a new hand containing basics to allow setup flow progression
    const cards = this.availableCards();
    const basics = cards.filter(c => c.supertype === 'Pokémon' && c.subtypes.includes('Basic'));
    const firstBasic = { ...(basics.length > 0 ? basics[Math.floor(Math.random() * basics.length)] : cards[0]) };
    const hand = [
      firstBasic,
      ...Array(6).fill(null).map(() => ({ ...cards[Math.floor(Math.random() * cards.length)] }))
    ];
    this.gameState.update(state => ({
      ...state,
      player: { ...state.player, hand }
    }));
    this.setupStep.set('ACTIVE_SETUP');
  }

  // 4. Robar cartas adicionales por Mulligan del oponente
  drawMulliganExtraCard(): void {
    const cards = this.availableCards();
    const extraCard = { ...cards[Math.floor(Math.random() * cards.length)] };
    this.gameState.update(state => {
      if (state.mulliganExtraDraws <= 0) return state;
      return {
        ...state,
        player: {
          ...state.player,
          hand: [...state.player.hand, extraCard],
          deckCount: state.player.deckCount - 1
        },
        mulliganExtraDraws: state.mulliganExtraDraws - 1
      };
    });
  }

  // 5. Finalizar Mulligan y pasar al Active Setup
  confirmMulliganDone(): void {
    this.gameState.update(state => ({
      ...state,
      mulliganExtraDraws: 0
    }));
    this.setupStep.set('ACTIVE_SETUP');
  }

  // 6. Configurar Pokémon Activo y Banca
  setPokemonActive(cardId: string): void {
    this.gameState.update(state => {
      const cardIndex = state.player.hand.findIndex(c => c.id === cardId);
      if (cardIndex === -1) return state;

      const card = state.player.hand[cardIndex];
      if (card.supertype !== 'Pokémon' || !card.subtypes.includes('Basic')) return state;

      const newHand = [...state.player.hand];
      newHand.splice(cardIndex, 1);

      const activeState: PokemonState = {
        uuid: crypto.randomUUID().substring(0, 8),
        card,
        damageCounters: 0,
        specialConditions: [],
        attachedEnergies: [],
        isRevealed: false
      };

      return {
        ...state,
        player: {
          ...state.player,
          hand: newHand,
          active: activeState
        }
      };
    });
  }

  // 7. Colocar en Banca
  placeOnBench(cardId: string, index: number): void {
    this.gameState.update(state => {
      if (index < 0 || index >= 5 || state.player.bench[index] !== null) return state;

      const cardIndex = state.player.hand.findIndex(c => c.id === cardId);
      if (cardIndex === -1) return state;

      const card = state.player.hand[cardIndex];
      if (card.supertype !== 'Pokémon' || !card.subtypes.includes('Basic')) return state;

      const newHand = [...state.player.hand];
      newHand.splice(cardIndex, 1);

      const benchState: PokemonState = {
        uuid: crypto.randomUUID().substring(0, 8),
        card,
        damageCounters: 0,
        specialConditions: [],
        attachedEnergies: [],
        isRevealed: false
      };

      const newBench = [...state.player.bench];
      newBench[index] = benchState;

      return {
        ...state,
        player: {
          ...state.player,
          hand: newHand,
          bench: newBench
        }
      };
    });
  }

  // Quitar de Banca de vuelta a mano (útil para corregir antes de iniciar)
  removeFormBench(index: number): void {
    this.gameState.update(state => {
      const pokemon = state.player.bench[index];
      if (!pokemon) return state;

      const newBench = [...state.player.bench];
      newBench[index] = null;

      return {
        ...state,
        player: {
          ...state.player,
          bench: newBench,
          hand: [...state.player.hand, pokemon.card]
        }
      };
    });
  }

  // 8. Confirm placement and pass to prizes setup
  confirmPlacement(): void {
    if (!this.gameState().player.active) {
      this.alertService.showWarning('You must place a Basic Pokémon in the Active slot before continuing.', 'INVALID PLACEMENT');
      return;
    }
    this.setupStep.set('PRIZES');

    // Prizes deal animation: simulate 1.5s and pass to READY
    setTimeout(() => {
      const cards = this.availableCards();
      const basics = cards.filter(c => c.supertype === 'Pokémon' && c.subtypes.includes('Basic'));
      const oppActiveCard = { ...(basics.length > 0 ? basics[Math.floor(Math.random() * basics.length)] : cards[0]) };
      const oppBenchCard = { ...(basics.length > 1 ? basics[Math.floor(Math.random() * (basics.length - 1)) + 1] : cards[0]) };

      // Place a generic basic Pokémon for the opponent in Active and Bench slots too
      this.gameState.update(state => {
        const oppActive: PokemonState = {
          uuid: 'opp-active-1',
          card: oppActiveCard,
          damageCounters: 0,
          specialConditions: [],
          attachedEnergies: [],
          isRevealed: false
        };
        const oppBench1: PokemonState = {
          uuid: 'opp-bench-1',
          card: oppBenchCard,
          damageCounters: 0,
          specialConditions: [],
          attachedEnergies: [],
          isRevealed: false
        };
        const newOppBench = [...state.opponent.bench];
        newOppBench[0] = oppBench1;

        return {
          ...state,
          opponent: {
            ...state.opponent,
            active: oppActive,
            bench: newOppBench
          }
        };
      });

      this.setupStep.set('READY');
    }, 2000);
  }

  // 9. Iniciar Partida Activa
  startMatch(): void {
    // Reveal all active and bench Pokémon placed in setup phase
    this.gameState.update(state => {
      const revealPokemon = (p: PokemonState | null): PokemonState | null => {
        if (!p) return null;
        return { ...p, isRevealed: true };
      };

      const pActive = revealPokemon(state.player.active);
      const pBench = state.player.bench.map(p => revealPokemon(p));
      const oActive = revealPokemon(state.opponent.active);
      const oBench = state.opponent.bench.map(p => revealPokemon(p));

      // Determine starter player based on coin flip result
      const starterId = state.coinFlipResult === 'HEADS' ? this.myPlayerId() : state.opponent.id;

      return {
        ...state,
        status: 'ACTIVE',
        phase: 'DRAW',
        currentPlayerId: starterId,
        turnNumber: 1,
        turnFlags: starterId === this.myPlayerId() ? { ...INITIAL_TURN_FLAGS, canDrawCard: true } : { ...INITIAL_TURN_FLAGS, canDrawCard: false },
        player: { ...state.player, active: pActive, bench: pBench },
        opponent: { ...state.opponent, active: oActive, bench: oBench }
      };
    });

    // Resetear el temporizador de cuenta regresiva
    this.resetTimer();
  }

  // --- MÉTODOS DE LA MESA ACTIVA (ACTION BAR & BUTTON BINDING) ---

  // Avanzar Fases del Turno
  nextPhase(): void {
    this.gameState.update(state => {
      let nextPhase: TurnPhase = 'DRAW';
      let flags = { ...state.turnFlags };

      if (state.phase === 'DRAW') {
        nextPhase = 'MAIN';
        // Al entrar a MAIN, se habilitan las acciones principales
        flags = {
          ...flags,
          canDrawCard: false,
          hasDrawnCard: true,
          canPlayBasicPokemon: true,
          canAttachEnergy: !flags.hasAttachedEnergy,
          canPlayTrainer: true,
          canRetreat: !flags.hasRetreated,
          canAttack: true,
          canEndTurn: true
        };
      } else if (state.phase === 'MAIN') {
        nextPhase = 'ATTACK';
        // En ATTACK solo podés atacar o finalizar el turno
        flags = {
          ...flags,
          canPlayBasicPokemon: false,
          canAttachEnergy: false,
          canPlayTrainer: false,
          canRetreat: false,
          canAttack: true,
          canEndTurn: true
        };
      } else if (state.phase === 'ATTACK') {
        nextPhase = 'BETWEEN_TURNS';
        flags = {
          ...flags,
          canAttack: false,
          canEndTurn: false
        };
        // Simulate automatic transition to opponent's DRAW phase
        setTimeout(() => {
          this.switchTurn();
        }, 1500);
      }

      return {
        ...state,
        phase: nextPhase,
        turnFlags: flags
      };
    });
  }

  // Cambiar Turno
  switchTurn(): void {
    this.gameState.update(state => {
      const nextPlayerId = state.currentPlayerId === this.myPlayerId() ? state.opponent.id : this.myPlayerId();
      const isNextMyTurn = nextPlayerId === this.myPlayerId();

      return {
        ...state,
        currentPlayerId: nextPlayerId,
        turnNumber: isNextMyTurn ? state.turnNumber + 1 : state.turnNumber,
        phase: 'DRAW',
        turnFlags: isNextMyTurn
          ? { ...INITIAL_TURN_FLAGS, canDrawCard: true }
          : { ...INITIAL_TURN_FLAGS, canDrawCard: false }
      };
    });

    this.resetTimer();
  }

  // Acciones en la barra de control para el jugador
  executeDrawCard(): void {
    this.gameState.update(state => {
      if (!state.turnFlags.canDrawCard) return state;

      const deck = [...state.player.hand];
      const cards = this.availableCards();
      const drawnCard = { ...cards[Math.floor(Math.random() * cards.length)] };

      return {
        ...state,
        turnFlags: {
          ...state.turnFlags,
          canDrawCard: false,
          hasDrawnCard: true
        },
        player: {
          ...state.player,
          hand: [...state.player.hand, drawnCard],
          deckCount: state.player.deckCount - 1
        }
      };
    });

    // Auto advance to MAIN phase after drawing
    setTimeout(() => {
      if (this.gameState().phase === 'DRAW') {
        this.nextPhase();
      }
    }, 800);
  }

  executeAttachEnergy(): void {
    this.gameState.update(state => {
      if (!state.turnFlags.canAttachEnergy || !state.player.active) return state;

      // Check for energy cards in hand
      const energyIndex = state.player.hand.findIndex(c => c.supertype === 'Energy');
      if (energyIndex === -1) {
        this.alertService.showWarning('You do not have Energy cards in your hand to attach.', 'ENERGY ATTACHMENT');
        return state;
      }

      const newHand = [...state.player.hand];
      const energyCard = newHand.splice(energyIndex, 1)[0];

      const activeState = {
        ...state.player.active,
        attachedEnergies: [...state.player.active.attachedEnergies, energyCard]
      };

      return {
        ...state,
        turnFlags: {
          ...state.turnFlags,
          canAttachEnergy: false,
          hasAttachedEnergy: true
        },
        player: {
          ...state.player,
          hand: newHand,
          active: activeState
        }
      };
    });
  }

  executeRetreat(): void {
    this.gameState.update(state => {
      if (state.player.active && !state.turnFlags.canRetreat) return state;

      // Check for available Pokémon on Bench to retreat
      const benchIndex = state.player.bench.findIndex(p => p !== null);
      if (benchIndex === -1) {
        this.alertService.showWarning('You do not have any Pokémon on the Bench to retreat.', 'RETREAT FAILED');
        return state;
      }

      const activePokemon = state.player.active;
      const bPokemon = state.player.bench[benchIndex]!;

      // Intercambiar
      const newBench = [...state.player.bench];
      if (activePokemon) {
        newBench[benchIndex] = activePokemon;
      } else {
        newBench[benchIndex] = null;
      }

      return {
        ...state,
        turnFlags: {
          ...state.turnFlags,
          canRetreat: activePokemon ? false : state.turnFlags.canRetreat,
          hasRetreated: activePokemon ? true : state.turnFlags.hasRetreated
        },
        player: {
          ...state.player,
          active: bPokemon,
          bench: newBench
        }
      };
    });
  }

  executeAttack(): void {
    if (!this.gameState().turnFlags.canAttack) return;
    this.alertService.showInfo('[DEV MOCK] Resolving 30 damage on the opponent — no WebSocket connection, this is a simulated result.', 'OFFLINE MODE');

    // Simular daño al oponente
    this.gameState.update(state => {
      if (!state.opponent.active) return state;

      const oppActive = {
        ...state.opponent.active,
        damageCounters: state.opponent.active.damageCounters + 3
      };

      return {
        ...state,
        opponent: {
          ...state.opponent,
          active: oppActive
        }
      };
    });

    // Auto avanzar al final del turno
    this.nextPhase();
  }

  // --- GESTIÓN DE TIEMPO / CUENTA REGRESIVA ---

  private startCountdown(): void {
    if (this.timerInterval) clearInterval(this.timerInterval);

    this.timerInterval = setInterval(() => {
      if (this.gameState().status === 'ACTIVE') {
        this.gameState.update(state => {
          if (state.timeRemaining <= 1) {
            // Time limit reached, force end of turn
            if (this.wsService.isConnected()) {
              if (this.isMyTurn()) {
                this.wsService.send(`/app/matches/${state.matchId}/actions`, {
                  type: 'END_TURN'
                });
              }
              return {
                ...state,
                timeRemaining: 120
              };
            } else {
              setTimeout(() => {
                this.switchTurn();
              }, 0);
              return {
                ...state,
                timeRemaining: 120
              };
            }
          }
          return {
            ...state,
            timeRemaining: state.timeRemaining - 1
          };
        });
      }
    }, 1000);
  }

  private resetTimer(): void {
    this.gameState.update(state => ({
      ...state,
      timeRemaining: 120
    }));
  }

  ngOnDestroy(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
    }
  }
}
