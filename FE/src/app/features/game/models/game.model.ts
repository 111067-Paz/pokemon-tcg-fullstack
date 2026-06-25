export type MatchStatus = 'WAITING' | 'SETUP' | 'ACTIVE' | 'FINISHED';

export type GameStatus = 'WAITING' | 'SETUP' | 'COIN_FLIP_PENDING' | 'MULLIGAN_PENDING' | 'SETUP_PLACEMENT' | 'ACTIVE' | 'FINISHED';

export type TurnPhase = 'DRAW' | 'MAIN' | 'ATTACK' | 'BETWEEN_TURNS';

export type SpecialCondition = 'ASLEEP' | 'BURNED' | 'CONFUSED' | 'PARALYZED' | 'POISONED';

export type VictoryType = 'PRIZES' | 'KNOCKOUT_NO_BENCH' | 'DECK_OUT' | 'SUDDEN_DEATH' | 'SURRENDER';

export interface CardDTO {
  id: string;
  name: string;
  supertype: string; // 'Pokémon' | 'Trainer' | 'Energy'
  subtypes: string[]; // ['Basic'], ['Stage 1'], ['Item'], etc.
  hp?: string;
  types?: string[]; // ['Lightning'], ['Water'], etc.
  rules?: string[];
  imageUrl: string;
  imageUrlSmall: string;
  imageUrlHiRes: string;
  attacks?: any[];
  abilities?: { name: string; abilityType?: string; effectText?: string; optional?: boolean }[];
  evolvesFrom?: string;
}

export interface PokemonState {
  uuid: string; // Identificador único de la instancia en juego
  card: CardDTO;
  damageCounters: number; // 1 counter = 10 damage
  specialConditions: SpecialCondition[];
  attachedEnergies: CardDTO[];
  attachedTool?: CardDTO;
  isRevealed: boolean;
}

export interface TurnFlags {
  canDrawCard: boolean;
  canPlayBasicPokemon: boolean;
  canEvolvePokemon: boolean;
  canAttachEnergy: boolean;
  canPlayTrainer: boolean;
  canRetreat: boolean;
  canUseAbility: boolean;
  canAttack: boolean;
  canEndTurn: boolean;
  hasDrawnCard: boolean;
  hasAttachedEnergy: boolean;
  hasRetreated: boolean;
  hasUsedAbility: boolean;
}

export interface PlayerView {
  id: string;
  name: string;
  active: PokemonState | null;
  bench: (PokemonState | null)[]; // Max 5 slots
  hand: CardDTO[];
  prizes: { isRevealed: boolean; card?: CardDTO }[]; // 6 Prize slots, normally face down
  deckCount: number;
  discardPile: CardDTO[];
}

export interface OpponentView {
  id: string;
  name: string;
  active: PokemonState | null;
  bench: (PokemonState | null)[]; // Max 5 slots
  handCount: number;
  prizesCount: number;
  deckCount: number;
  discardPile: CardDTO[];
}

export interface GameState {
  matchId: string;
  status: GameStatus;
  currentPlayerId: string; // Quien tiene el turno activo
  turnNumber: number;
  phase: TurnPhase;
  turnFlags: TurnFlags;
  player: PlayerView;
  opponent: OpponentView;
  winnerId: string | null;
  victoryType: VictoryType | null;
  coinFlipResult: 'HEADS' | 'TAILS' | null;
  mulligansCount: {
    player: number;
    opponent: number;
  };
  mulliganRevealedCards: CardDTO[]; // Cartas reveladas por el oponente en su Mulligan
  mulliganExtraDraws: number; // Cuántas cartas extra puede robar este jugador por mulligans del oponente
  timeRemaining: number; // Tiempo restante del turno en segundos
}
