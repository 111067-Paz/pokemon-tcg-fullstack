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

  // Derived directly from the backend status to prevent desynchronization
  readonly setupStep = computed<'COIN_FLIP' | 'DRAW_HAND' | 'MULLIGAN' | 'ACTIVE_SETUP' | 'PRIZES' | 'READY'>(() => {
    const status = this.gameState().status;
    if (status === 'SETUP' || status === 'COIN_FLIP_PENDING') {
      return 'COIN_FLIP';
    } else if (status === 'MULLIGAN_PENDING') {
      return 'MULLIGAN';
    } else {
      return 'READY';
    }
  });

  // Estado del juego centralizado reactivo
  // TODO: REMOVE AFTER TESTING — mock state with ability test data
  readonly gameState = signal<GameState>({
    matchId: 'match-1234',
    status: 'ACTIVE',
    currentPlayerId: 'player-1',
    turnNumber: 3,
    phase: 'MAIN',
    turnFlags: {
      ...INITIAL_TURN_FLAGS,
      canDrawCard: false,
      hasDrawnCard: true,
      canPlayBasicPokemon: true,
      canAttachEnergy: true,
      canPlayTrainer: true,
      canRetreat: true,
      canAttack: true,
      canEndTurn: true,
      canUseAbility: true   // ← TEST: ability FAB should appear
    },
    player: {
      id: 'player-1',
      name: 'Tomas (You)',
      active: {
        uuid: 'test-gengar-uuid-001',
        card: {
          id: 'xy4-34',
          name: 'Gengar EX',
          supertype: 'Pokémon',
          subtypes: ['Basic', 'EX'],
          hp: '170',
          types: ['Psychic'],
          imageUrl: 'https://images.pokemontcg.io/xy4/34.png',
          imageUrlSmall: 'https://images.pokemontcg.io/xy4/34.png',
          imageUrlHiRes: 'https://images.pokemontcg.io/xy4/34_hires.png',
          abilities: [
            {
              name: 'Shadow Steal',
              abilityType: 'Ability',
              effectText: 'Once during your turn (before your attack), you may move a Special Energy card from your opponent\'s Active Pokémon to one of their Benched Pokémon.'
            },
            {
              name: 'Hollow Cry',
              abilityType: 'Ability',
              effectText: 'Once during your turn (before your attack), if this Pokémon is your Active Pokémon, you may discard the top card of each player\'s deck.'
            }
          ],
          attacks: [
            { name: 'Night Attack', damage: '60', cost: ['Psychic', 'Colorless'] },
            { name: 'Terror Strike', damage: '130', cost: ['Psychic', 'Psychic', 'Colorless'] }
          ]
        },
        damageCounters: 3,
        specialConditions: [],
        attachedEnergies: [
          { id: 'energy-psy-1', name: 'Psychic Energy', supertype: 'Energy', subtypes: ['Basic'], types: ['Psychic'], imageUrl: '', imageUrlSmall: '', imageUrlHiRes: '' }
        ],
        isRevealed: true
      },
      bench: [
        {
          uuid: 'test-bench-001',
          card: {
            id: 'xy1-54',
            name: 'Pikachu',
            supertype: 'Pokémon',
            subtypes: ['Basic'],
            hp: '60',
            types: ['Lightning'],
            imageUrl: 'https://images.pokemontcg.io/xy1/54.png',
            imageUrlSmall: 'https://images.pokemontcg.io/xy1/54.png',
            imageUrlHiRes: 'https://images.pokemontcg.io/xy1/54.png',
            abilities: [],
            attacks: []
          },
          damageCounters: 0,
          specialConditions: [],
          attachedEnergies: [],
          isRevealed: true
        },
        null, null, null, null
      ],
      hand: [],
      prizes: Array(6).fill(null).map(() => ({ isRevealed: false })),
      deckCount: 43,
      discardPile: []
    },
    opponent: {
      id: 'player-2',
      name: 'Ash Ketchum',
      active: {
        uuid: 'opp-charizard-001',
        card: {
          id: 'xy1-11',
          name: 'Charizard EX',
          supertype: 'Pokémon',
          subtypes: ['Basic', 'EX'],
          hp: '180',
          types: ['Fire'],
          imageUrl: 'https://images.pokemontcg.io/xy1/11.png',
          imageUrlSmall: 'https://images.pokemontcg.io/xy1/11.png',
          imageUrlHiRes: 'https://images.pokemontcg.io/xy1/11_hires.png',
          abilities: [],
          attacks: []
        },
        damageCounters: 5,
        specialConditions: ['BURNED'],
        attachedEnergies: [],
        isRevealed: true
      },
      bench: Array(5).fill(null),
      handCount: 4,
      prizesCount: 5,
      deckCount: 38,
      discardPile: []
    },
    winnerId: null,
    victoryType: null,
    coinFlipResult: null,
    mulligansCount: { player: 0, opponent: 0 },
    mulliganRevealedCards: [],
    mulliganExtraDraws: 0,
    timeRemaining: 95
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
