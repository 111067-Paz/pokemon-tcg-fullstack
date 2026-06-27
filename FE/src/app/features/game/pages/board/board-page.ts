import {
  ChangeDetectionStrategy, ChangeDetectorRef, Component,
  DestroyRef, inject, OnInit, signal, ElementRef, ViewChild, HostListener,
  computed, effect
} from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs/operators';
import { GameStateService } from '../../services/game-state.service';
import { WebsocketService } from '../../../../core/services/websocket.service';
import { AuthService } from '../../../../core/services/auth.service';
import { ActionService } from '../../../../core/services/action.service';
import { AlertService } from '../../../../core/services/alert.service';
import { ActionBarComponent } from '../../components/action-bar/action-bar';
import { SetupArenaComponent } from '../../components/setup/setup-arena';
import { BattleArenaComponent } from '../../components/battle-arena/battle-arena';
import { CoinFlipComponent } from '../../components/coin-flip/coin-flip';
import { MatchResultModalComponent } from '../../components/match-result-modal/match-result-modal';

import { NgClass, NgOptimizedImage } from '@angular/common';
import { ModalComponent } from '../../../../shared/components/modal/modal';
import { ParticleEngine } from '../../services/particle-engine';
import { CardDetailComponent } from '../../../pokedex/components/card-detail/card-detail.component';
import { Card } from '../../../pokedex/domain/card.model';
import { CardService } from '../../../pokedex/data-access/card.service';

export interface ChatMessage {
  id: string;
  senderId: string;
  senderName: string;
  content: string;
  timestamp: number;
}

export interface MatchLogEntry {
  id: string;
  timestamp: string;
  message: string;
  type: string;
}

import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-board-page',
  imports: [
    ActionBarComponent,
    SetupArenaComponent,
    BattleArenaComponent,
    CoinFlipComponent,
    MatchResultModalComponent,
    ModalComponent,
    NgClass,
    CardDetailComponent,
    TranslatePipe,
    NgOptimizedImage
  ],
  templateUrl: './board-page.html',
  styleUrl: './board-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BoardPage implements OnInit {
  private static readonly TABLET_BREAKPOINT_PX = 1024;
  private readonly route = inject(ActivatedRoute);
  private readonly wsService = inject(WebsocketService);
  private readonly authService = inject(AuthService);
  private readonly actionService = inject(ActionService);
  private readonly alertService = inject(AlertService);
  private readonly http = inject(HttpClient);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);
  private readonly gameState$ = toObservable(this.wsService.gameState);
  private currentMatch: any = null;

  readonly gameStateService = inject(GameStateService);
  private readonly cardService = inject(CardService);

  readonly selectedDetailCard = signal<Card | null>(null);
  readonly isDetailModalOpen = computed(() => this.selectedDetailCard() !== null);

  // Reactive signals derived from global game state
  readonly gameState = this.gameStateService.gameState;
  readonly matchStatus = this.gameStateService.matchStatus;
  readonly isMyTurn = this.gameStateService.isMyTurn;
  readonly myPlayerId = this.gameStateService.myPlayerId;
  readonly currentPhase = this.gameStateService.currentPhase;

  readonly isLogOpen = signal(false);
  readonly isChatOpen = signal(false);
  readonly hasUnreadMessages = signal(false);

  // Chat message state and connection status
  readonly chatMessages = signal<ChatMessage[]>([]);
  readonly isConnected = this.wsService.isConnected;

  // Match logs state
  readonly matchLogs = signal<MatchLogEntry[]>([]);

  // Coin Flip Overlay State
  readonly activeCoins = signal<{ result: 'HEADS' | 'TAILS', animClass: string }[] | null>(null);
  readonly showCoinOverlay = signal<boolean>(false);
  private coinFlipTimeout: any = null;

  // ViewChild references for auto-scrolling
  @ViewChild('chatMessagesContainer') private chatMessagesContainer?: ElementRef;
  @ViewChild('logsContainer') private logsContainer?: ElementRef;

  // Trainer target selection states
  readonly isTrainerTargetOpen = signal(false);
  readonly trainerTargetTitle = signal('');
  readonly trainerTargetOptions = signal<any[]>([]);
  readonly pendingTrainerCard = signal<any | null>(null);

  // Retreat selection states
  readonly isRetreatSelectionOpen = signal(false);
  readonly availableBenchPokemon = signal<any[]>([]);

  // Promotion selection states
  readonly isPromotionModalDismissed = signal(false);

  readonly shouldPromptPromotion = computed(() => {
    const state = this.gameState();
    if (!state) return false;
    return state.status === 'ACTIVE' &&
           state.player &&
           state.phase !== 'DRAW' &&
           state.player.active === null &&
           state.player.bench.some(p => p !== null);
  });

  readonly isPromotionSelectorOpen = computed(() => this.shouldPromptPromotion() && !this.isPromotionModalDismissed());

  private readonly promotionResetEffect = effect(() => {
    if (this.shouldPromptPromotion()) {
      this.isPromotionModalDismissed.set(false);
    }
  });

  // Attack selection states
  readonly isAttackSelectionOpen = signal(false);
  readonly attackOptions = signal<{ index: number; name: string; damage: string; cost: string[]; text?: string }[]>([]);

  // Forced-switch target selection states (e.g. Volbeat's "Luring Glow")
  readonly isSwitchTargetSelectionOpen = signal(false);
  readonly switchTargetOptions = signal<any[]>([]);
  private pendingSwitchAttackIndex = 0;

  // Multi-target selection states (for Lapras and M-Blastoise-EX)
  readonly isMultiTargetSelectionOpen = signal(false);
  readonly multiTargetTitle = signal('');
  readonly multiTargetDescription = signal('');
  readonly multiTargetOptions = signal<any[]>([]);
  readonly multiTargetMaxCount = signal(1);
  readonly selectedMultiTargetUuids = signal<string[]>([]);
  private pendingMultiTargetAttackIndex = 0;

  // Ability selection modal state
  readonly isAbilitySelectionOpen = signal(false);

  // Data-driven computed signals for active Pokemon abilities
  // Derives typed ability objects from the card model — no switch on ability names
  readonly activeAbilities = computed(() => {
    const active = this.gameState().player.active;
    if (!active?.card.abilities?.length) return [];
    return active.card.abilities
      .filter((ab: any) => ab.optional === true || (ab.optional === undefined && (ab.effectText ?? ab.text ?? '').toLowerCase().includes('you may')))
      .map((ab: any, index: number) => ({
        index,
        name: ab.name as string,
        text: (ab.effectText ?? ab.text ?? ab.description ?? '') as string,
        canUse: this.gameState().turnFlags.canUseAbility
      }));
  });

  // Determines FAB behavior: null = hide, 'direct' = dispatch immediately, 'select' = open selection modal
  readonly abilityCta = computed(() => {
    const abs = this.activeAbilities();
    if (abs.length === 0) return null;
    return abs.length === 1 ? 'direct' : 'select';
  });

  // Guards the ability FAB render: only visible during MAIN phase when it's my turn
  readonly isAbilityFabVisible = computed(() =>
    this.isMyTurn() &&
    this.gameState().status === 'ACTIVE' &&
    this.currentPhase() === 'MAIN' &&
    this.abilityCta() !== null
  );
  // Ability target selection states
  readonly isAbilityTargetSelectionOpen = signal(false);
  readonly abilityTargetSelectionStep = signal<'source' | 'target'>('source');
  readonly abilitySourcePokemonId = signal<string | null>(null);
  readonly abilityTargetOptions = signal<any[]>([]);
  readonly abilityTargetTitle = signal('');
  readonly abilityTargetDescription = signal('');
  readonly pendingAbilityPokemonId = signal<string | null>(null);
  readonly pendingAbilityIndex = signal<number>(0);

  // Simisage's Torment selection states
  readonly isTormentSelectionOpen = signal(false);
  readonly tormentOptions = signal<{ index: number; name: string }[]>([]);
  private pendingTormentAttackIndex = 0;

  // Gogoat's Charge Dash selection states
  readonly isChargeDashPromptOpen = signal(false);
  private pendingChargeDashAttackIndex = 0;

  // Magcargo's Magma Mantle selection states
  readonly isMagmaMantlePromptOpen = signal(false);
  private pendingMagmaMantleAttackIndex = 0;

  // Attacks whose effect requires choosing one of the opponent's Benched Pokémon
  private readonly ATTACKS_REQUIRING_SWITCH_TARGET = new Set(['Luring Glow']);

  // Active attack elemental animation overlay state
  readonly activeAttackEffect = signal<{ target: 'player' | 'opponent', type: string } | null>(null);
  readonly shakeScreen = signal<boolean>(false);

  // ViewChild and Canvas properties for particle rendering
  @ViewChild('particlesCanvas') particlesCanvas!: ElementRef<HTMLCanvasElement>;
  private canvasContext: CanvasRenderingContext2D | null = null;
  private readonly particleEngine = new ParticleEngine();
  private animStartX = 0;
  private animStartY = 0;
  private animEndX = 0;
  private animEndY = 0;
  private animationFrameId: number | null = null;
  private isAnimating = false;
  private animationStartTime = 0;
  private animationDuration = 1500;
  private shakeTriggered = false;

  @HostListener('window:resize')
  onResize(): void {
    this.resizeCanvas();
    if (this.isAnimating) {
      this.computeAnimPositions();
    }
  }

  private resizeCanvas(): void {
    const canvas = this.particlesCanvas?.nativeElement;
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    canvas.width = rect.width;
    canvas.height = rect.height;
  }

  // Visual control of the start of the battle persisted in localStorage to prevent flickering on F5
  readonly battleStarted = signal<boolean>(false);
  readonly showStartAnimation = signal<boolean>(true);

  onStartGameConfirmed(): void {
    const matchId = this.route.snapshot.paramMap.get('matchId');
    if (matchId) {
      localStorage.setItem(`tcg_battle_started_${matchId}`, 'true');
    }
    this.battleStarted.set(true);
  }

  onStartAnimationContinue(): void {
    const matchId = this.route.snapshot.paramMap.get('matchId');
    if (matchId) {
      localStorage.setItem(`tcg_coin_flip_shown_${matchId}`, 'true');
    }
    this.showStartAnimation.set(false);
  }

  constructor() {
    effect(() => {
      const zoomedCard = this.gameStateService.zoomedCard();
      if (zoomedCard) {
        this.cardService.getCards({ name: zoomedCard.name }).subscribe({
          next: (cards) => {
            if (cards && cards.length > 0) {
              this.selectedDetailCard.set(cards[0]);
            } else {
              this.selectedDetailCard.set(null);
            }
          },
          error: (err) => {
            console.error('Error fetching card details:', err);
            this.selectedDetailCard.set(null);
          }
        });
      } else {
        this.selectedDetailCard.set(null);
      }
    });
  }

  ngOnInit(): void {
    const matchId = this.route.snapshot.paramMap.get('matchId');
    console.log(`[BoardPage] Route matchId: ${matchId}`);

    if (matchId) {
      // Hydrate state from localStorage
      const wasStarted = localStorage.getItem(`tcg_battle_started_${matchId}`) === 'true';
      this.battleStarted.set(wasStarted);
      this.showStartAnimation.set(localStorage.getItem(`tcg_coin_flip_shown_${matchId}`) !== 'true');

      if (wasStarted) {
        // Pre-set status to ACTIVE to avoid layout flickering (flickering between setup-arena and battle-arena)
        this.gameStateService.gameState.update(state => ({
          ...state,
          status: 'ACTIVE'
        }));
      } else {
        // Clear any leftover state from a previous match (e.g. stale 'FINISHED'
        // status and old board) so the new match doesn't briefly flash the
        // previous match's victory screen while its WS state is in flight.
        this.gameStateService.resetState();
      }

      // Update the matchId in mock state in case it's used for display
      this.gameStateService.gameState.update(state => ({
        ...state,
        matchId: matchId
      }));

      const currentPlayer = this.authService.currentPlayer();
      const playerId = currentPlayer ? String(currentPlayer.userId) : null;

      if (playerId) {
        // Fetch match details to resolve usernames dynamically
        const headers = { 'Authorization': `Bearer ${currentPlayer?.token}` };
        this.http.get<any>(`/api/matches/${matchId}`, { headers }).subscribe({
          next: (match) => {
            console.log('[BoardPage] Fetched match details:', match);
            this.currentMatch = match;
            this.gameStateService.gameState.update(state => {
              const updated = { ...state };
              const myIdStr = String(playerId);
              const p1IdStr = String(match.player1Id);
              const p2IdStr = String(match.player2Id);

              if (myIdStr === p1IdStr) {
                updated.player.name = match.player1Username || 'Player 1';
                updated.opponent.name = match.player2Username || 'Player 2';
              } else if (myIdStr === p2IdStr) {
                updated.player.name = match.player2Username || 'Player 2';
                updated.opponent.name = match.player1Username || 'Player 1';
              }
              return updated;
            });
            this.cdr.markForCheck();
          },
          error: (err) => {
            console.error('[BoardPage] Error fetching match details:', err);
          }
        });

        // Connect WebSocket and subscribe to the match if not already connected
        if (!this.wsService.isConnected()) {
          this.wsService.connect();
        }
        this.wsService.subscribeToMatch(matchId, playerId);

        // Load chat history from local storage
        const savedChat = localStorage.getItem(`tcg_chat_${matchId}`);
        if (savedChat) {
          try {
            this.chatMessages.set(JSON.parse(savedChat));
          } catch (e) {
            console.error('Error parsing saved chat messages', e);
          }
        }

        // Subscribe to chat topic
        const chatTopicSub = this.wsService.subscribeToTopic(`/topic/matches/${matchId}/chat`, (msg: any) => {
          this.handleIncomingChatMessage(msg);
        });

        // Fetch match logs from backend database
        this.http.get<any[]>(`/api/matches/${matchId}/events`, { headers }).subscribe({
          next: (logs) => {
            const mappedLogs = logs.map(l => this.mapLogEntryDto(l));

            // Build initial setup logs
            const initialLogs: MatchLogEntry[] = [];
            initialLogs.push({
              id: 'init-conn',
              timestamp: '00:00:00',
              message: 'Connection established with the Match room.',
              type: 'SYSTEM'
            });

            const coin = this.gameState().coinFlipResult;
            if (coin) {
              initialLogs.push({
                id: 'init-coin',
                timestamp: '00:00:01',
                message: `Coin flip resolved: ${coin === 'HEADS' ? 'HEADS' : 'TAILS'}.`,
                type: 'COIN_FLIP'
              });
            }

            this.matchLogs.set([...initialLogs, ...mappedLogs]);
            this.cdr.markForCheck();
            this.scrollToBottomLogs();
          },
          error: (err) => {
            console.error('[BoardPage] Error fetching match logs:', err);
          }
        });

        // Subscribe to public match topic for events (like INVALID_ACTION and ATTACK_RESOLVED)
        const publicTopicSub = this.wsService.subscribeToTopic(`/topic/matches/${matchId}`, (event: any) => {
          if (event) {
            // Live append to match logs
            this.handleIncomingGameEvent(event);

            if (event.type === 'INVALID_ACTION' && String(event.playerId) === playerId) {
              this.alertService.showError(event.message, 'INVALID ACTION');
            } else if (event.type === 'ATTACK_RESOLVED') {
              this.triggerAttackAnimation(event);
            } else if (event.type === 'COIN_FLIP') {
              this.triggerCoinFlipAnimation(event);
            } else if (event.type === 'ABILITY_USED' && String(event.playerId) === playerId) {
              this.alertService.showSuccess(event.message, 'ABILITY USED');
            } else if (event.type === 'ABILITY_FAILED' && String(event.playerId) === playerId) {
              this.alertService.showWarning(event.message, 'ABILITY FAILED');
            }
          }
        });
        this.destroyRef.onDestroy(() => {
          publicTopicSub.unsubscribe();
          chatTopicSub.unsubscribe();
          this.stopAnimation();
        });

        // Listen to real-time GameState from backend and sync into GameStateService
        // The backend sends a secure per-player view via the private queue channel
        this.gameState$
          .pipe(
            filter(state => state !== null),
            takeUntilDestroyed(this.destroyRef)
          )
          .subscribe(backendState => {
            if (!backendState) return;
            console.log('[BoardPage] Received real GameState from backend:', backendState);

            // Map the backend GameStateDTO fields to our frontend GameState model
            // The backend uses different field names (player1State/player2State → player/opponent)
            this.syncBackendState(backendState, playerId);
            this.cdr.markForCheck();
          });


      }
    }
  }

  /**
   * Maps a backend GameStateDTO to the frontend GameState model and updates
   * the GameStateService signal. The backend sends player-specific views so
   * each player sees their own hand and the opponent's limited info.
   */
  private syncBackendState(backendState: any, myPlayerId: string): void {
    if (!backendState) return;

    // The backend GameStateDTO structure (from WebSocketEventPublisher):
    const bs = backendState as any;
    console.log('[BoardPage Debug] bs.status:', bs.status, 'bs.coinFlipResult:', bs.coinFlipResult);

    const oldState = this.gameStateService.gameState();
    const oldPlayerPrizes = oldState?.player?.prizes?.length ?? 0;
    const oldOpponentPrizes = oldState?.opponent?.prizesCount ?? 0;

    this.gameStateService.gameState.update(currentFrontendState => {
      const updated = { ...currentFrontendState };

      // Sync match-level fields
      if (bs.matchId !== undefined) updated.matchId = String(bs.matchId);
      if (bs.status !== undefined) {
        updated.status = bs.status;
        if (bs.status === 'FINISHED') {
          this.showStartAnimation.set(false);
        }
      }
      if (bs.turnNumber !== undefined) {
        updated.turnNumber = bs.turnNumber;
        if (bs.turnNumber > 1) {
          this.showStartAnimation.set(false);
        }
      }
      if (bs.activePlayerId !== undefined) {
        const newActivePlayerId = String(bs.activePlayerId);
        if (updated.currentPlayerId !== newActivePlayerId) {
          updated.timeRemaining = 120;
        }
        updated.currentPlayerId = newActivePlayerId;
      }
      if (bs.turnPhase !== undefined) updated.phase = bs.turnPhase;
      if (bs.coinFlipResult !== undefined) updated.coinFlipResult = bs.coinFlipResult;
      if (bs.winnerId !== undefined) updated.winnerId = bs.winnerId ? String(bs.winnerId) : null;
      if (bs.victoryType !== undefined) updated.victoryType = bs.victoryType;

      // Sync player view (own secure info)
      const p = bs.player || bs.myView;
      if (p) {
        updated.player = {
          ...updated.player,
          id: String(p.userId ?? updated.player.id),
          hand: (p.hand ?? []).map((c: any) => this.mapBackendCard(c)),
          deckCount: p.deckSize ?? p.deckCount ?? updated.player.deckCount,
          discardPile: (p.discardPile ?? []).map((c: any) => this.mapBackendCard(c)),
          active: p.activePokemon ? this.mapBackendPokemon(p.activePokemon) : null,
          bench: this.padBench((p.bench ?? []).map((pk: any) => pk ? this.mapBackendPokemon(pk) : null)),
          prizes: Array(p.prizeCardsCount ?? p.prizeCount ?? 6).fill({ isRevealed: false })
        };
      }

      // Sync opponent view (limited info — no hand contents, no deck order)
      const o = bs.opponent || bs.opponentView;
      if (o) {
        updated.opponent = {
          ...updated.opponent,
          id: String(o.userId ?? updated.opponent.id),
          handCount: o.handSize ?? o.handCount ?? updated.opponent.handCount,
          deckCount: o.deckSize ?? o.deckCount ?? updated.opponent.deckCount,
          prizesCount: o.prizeCardsCount ?? o.prizeCount ?? updated.opponent.prizesCount,
          discardPile: (o.discardPile ?? []).map((c: any) => this.mapBackendCard(c)),
          active: o.activePokemon ? this.mapBackendPokemon(o.activePokemon) : null,
          bench: this.padBench((o.bench ?? []).map((pk: any) => pk ? this.mapBackendPokemon(pk) : null))
        };
      }

      // Sync mulligans count from players' views
      if (p || o) {
        updated.mulligansCount = {
          player: p?.mulliganCount ?? currentFrontendState.mulligansCount.player,
          opponent: o?.mulliganCount ?? currentFrontendState.mulligansCount.opponent
        };
      }

      // Apply dynamic usernames from Match details if available
      if (this.currentMatch) {
        const myIdStr = String(myPlayerId);
        const p1IdStr = String(this.currentMatch.player1Id);
        const p2IdStr = String(this.currentMatch.player2Id);

        if (myIdStr === p1IdStr) {
          updated.player.name = this.currentMatch.player1Username || 'Player 1';
          updated.opponent.name = this.currentMatch.player2Username || 'Player 2';
        } else if (myIdStr === p2IdStr) {
          updated.player.name = this.currentMatch.player2Username || 'Player 2';
          updated.opponent.name = this.currentMatch.player1Username || 'Player 1';
        }
      }

      // Sync turnFlags from backend
      const tf = bs.turnFlags;
      if (tf) {
        const hasDrawn = tf.hasDrawn ?? tf.has_drawn ?? false;
        const hasAttachedEnergy = tf.hasAttachedEnergy ?? tf.has_attached_energy ?? false;
        const hasRetreated = tf.hasRetreated ?? tf.has_retreated ?? false;
        const hasAttacked = tf.hasAttacked ?? tf.has_attacked ?? false;
        const hasUsedAbility = tf.hasUsedAbility ?? tf.has_used_ability ?? false;
        const isFirstTurnOfGame = bs.firstTurnOfGame ?? bs.isFirstTurnOfGame ?? bs.is_first_turn_of_game ?? false;

        updated.turnFlags = {
          canDrawCard: bs.turnPhase === 'DRAW' && !hasDrawn,
          canPlayBasicPokemon: bs.turnPhase === 'MAIN',
          canEvolvePokemon: bs.turnPhase === 'MAIN' && !isFirstTurnOfGame,
          canAttachEnergy: bs.turnPhase === 'MAIN' && !hasAttachedEnergy,
          canPlayTrainer: bs.turnPhase === 'MAIN',
          canRetreat: bs.turnPhase === 'MAIN' && !hasRetreated,
          canUseAbility: bs.turnPhase === 'MAIN' && !hasUsedAbility,
          canAttack: (bs.turnPhase === 'MAIN' || bs.turnPhase === 'ATTACK') && !hasAttacked,
          canEndTurn: bs.turnPhase === 'MAIN' || bs.turnPhase === 'ATTACK',
          hasDrawnCard: hasDrawn,
          hasAttachedEnergy: hasAttachedEnergy,
          hasRetreated: hasRetreated,
          hasUsedAbility: hasUsedAbility
        };
      }

      return updated;
    });

    const newState = this.gameStateService.gameState();
    if (oldState && oldState.status === 'ACTIVE' && newState && newState.status === 'ACTIVE') {
      const newPlayerPrizes = newState.player?.prizes?.length ?? 0;
      const newOpponentPrizes = newState.opponent?.prizesCount ?? 0;

      if (oldPlayerPrizes > 0 && newPlayerPrizes < oldPlayerPrizes) {
        const diff = oldPlayerPrizes - newPlayerPrizes;
        const oldHandIds = new Set((oldState.player?.hand ?? []).map((c: any) => c.id));
        const newCards = (newState.player?.hand ?? []).filter((c: any) => !oldHandIds.has(c.id));

        if (newCards.length > 0) {
          const cardNames = newCards.map((c: any) => c.name).join(', ');
          this.alertService.showSuccess(`You took ${diff} Prize Card${diff > 1 ? 's' : ''}: ${cardNames}!`, 'PRIZE TAKEN');
        } else {
          this.alertService.showSuccess(`You took ${diff} Prize Card${diff > 1 ? 's' : ''}!`, 'PRIZE TAKEN');
        }
      }
      if (oldOpponentPrizes > 0 && newOpponentPrizes < oldOpponentPrizes) {
        const diff = oldOpponentPrizes - newOpponentPrizes;
        this.alertService.showWarning(`Opponent took ${diff} Prize Card${diff > 1 ? 's' : ''}!`, 'PRIZE TAKEN');
      }
    }
  }

  private mapBackendCard(card: any): any {
    if (!card) return null;
    let supertype = card.supertype ?? '';
    if (supertype === 'POKEMON') supertype = 'Pokémon';
    else if (supertype === 'ENERGY') supertype = 'Energy';
    else if (supertype === 'TRAINER') supertype = 'Trainer';

    return {
      id: String(card.id ?? card.instanceId ?? card.apiId ?? ''),
      name: card.name ?? '',
      supertype: supertype,
      subtypes: card.subtypes ?? [],
      hp: card.hp ? String(card.hp) : undefined,
      types: card.pokemonType ? [card.pokemonType] : card.energyType ? [card.energyType] : [],
      imageUrl: card.imageUrlLarge ?? card.imageUrlSmall ?? '',
      imageUrlSmall: card.imageUrlSmall ?? '',
      imageUrlHiRes: card.imageUrlLarge ?? '',
      attacks: card.attacks || [],
      abilities: card.abilities || []
    };
  }

  private mapBackendPokemon(pk: any): any {
    if (!pk) return null;
    return {
      uuid: String(pk.inPlayId ?? pk.uuid ?? ''),
      card: this.mapBackendCard(pk.baseCard ?? pk.card),
      damageCounters: pk.damageCounters ?? 0,
      specialConditions: pk.conditions ?? pk.specialConditions ?? [],
      attachedEnergies: (pk.attachedEnergies ?? []).map((e: any) => this.mapBackendCard(e)),
      attachedTool: pk.attachedTool ? this.mapBackendCard(pk.attachedTool) : undefined,
      isRevealed: true
    };
  }

  // Below the `lg` breakpoint (tablet portrait/landscape), the Log and Chat
  // panels are each ~w-64/w-72 wide; having both open at once on a ~768-1024px
  // viewport overlaps the battle board underneath. Keep them mutually
  // exclusive on those viewports instead of stacking side by side.

  toggleLog(): void {
    this.isLogOpen.update(v => !v);
    if (this.isLogOpen()) {
      if (window.innerWidth < BoardPage.TABLET_BREAKPOINT_PX) {
        this.isChatOpen.set(false);
      }
      this.scrollToBottomLogs();
    }
  }

  toggleChat(): void {
    this.isChatOpen.update(v => !v);
    if (this.isChatOpen()) {
      this.hasUnreadMessages.set(false);
      if (window.innerWidth < BoardPage.TABLET_BREAKPOINT_PX) {
        this.isLogOpen.set(false);
      }
      this.scrollToBottom();
    }
  }

  sendChatMessage(content: string): void {
    const trimmed = content.substring(0, 50).trim();
    if (!trimmed) return;

    const matchId = this.gameState().matchId;
    const player = this.gameState().player;
    if (!matchId || !player) return;

    const message: ChatMessage = {
      id: `${Date.now()}-${Math.random().toString(36).substring(2, 9)}`,
      senderId: player.id,
      senderName: player.name || 'You',
      content: trimmed,
      timestamp: Date.now()
    };

    this.wsService.send(`/topic/matches/${matchId}/chat`, message);
  }

  private handleIncomingChatMessage(message: any): void {
    if (!message || !message.id) return;
    const matchId = this.gameState().matchId;
    this.chatMessages.update(messages => {
      if (messages.some(m => m.id === message.id)) {
        return messages;
      }
      const updated = [...messages, message];
      localStorage.setItem(`tcg_chat_${matchId}`, JSON.stringify(updated));

      const myIdStr = String(this.myPlayerId() || '');
      const senderIdStr = String(message.senderId || '');
      if (!this.isChatOpen() && myIdStr !== senderIdStr) {
        this.hasUnreadMessages.set(true);
      }

      return updated;
    });
    this.scrollToBottom();
  }

  private scrollToBottom(): void {
    setTimeout(() => {
      if (this.chatMessagesContainer) {
        const element = this.chatMessagesContainer.nativeElement;
        element.scrollTop = element.scrollHeight;
      }
    }, 100);
  }

  private handleIncomingGameEvent(event: any): void {
    if (!event) return;
    // Don't add INVALID_ACTION to public logs list
    if (event.type === 'INVALID_ACTION') return;

    const mapped = this.mapGameEvent(event);
    this.matchLogs.update(logs => [...logs, mapped]);
    this.scrollToBottomLogs();
  }

  private formatLogMessage(message: string, eventPlayerId: string | number | null | undefined): string {
    if (!message) return '';
    if (!eventPlayerId) return message;

    const eventPlayerIdStr = String(eventPlayerId);
    const myIdStr = this.myPlayerId();
    const playerState = this.gameState().player;
    const opponentState = this.gameState().opponent;

    let displayName = 'Player';
    if (eventPlayerIdStr === String(playerState.id)) {
      displayName = playerState.name || 'You';
    } else if (eventPlayerIdStr === String(opponentState.id)) {
      displayName = opponentState.name || 'Opponent';
    }

    if (message.startsWith('Player ')) {
      return message.replace(/^Player /, `${displayName} `);
    }
    return message;
  }

  private mapLogEntryDto(dto: any): MatchLogEntry {
    let formattedTime = '00:00:00';
    if (dto.timestamp) {
      try {
        const date = new Date(dto.timestamp);
        if (!isNaN(date.getTime())) {
          formattedTime = date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false });
        } else if (typeof dto.timestamp === 'string') {
          const parts = dto.timestamp.split('T');
          if (parts.length > 1) {
            formattedTime = parts[1].split('.')[0];
          }
        }
      } catch (e) {
        console.error('Error parsing log entry timestamp', e);
      }
    }

    const type = dto.actionType || 'UNKNOWN';
    const rawMessage = dto.description || '';
    const formattedMessage = this.formatLogMessage(rawMessage, dto.playerId);

    return {
      id: String(dto.id || `${Date.now()}-${Math.random()}`),
      timestamp: formattedTime,
      message: formattedMessage,
      type: type
    };
  }

  private mapGameEvent(event: any): MatchLogEntry {
    const formattedTime = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false });
    const type = event.type || 'UNKNOWN';
    const rawMessage = event.message || '';
    const formattedMessage = this.formatLogMessage(rawMessage, event.playerId);

    return {
      id: `${Date.now()}-${Math.random().toString(36).substring(2, 9)}`,
      timestamp: formattedTime,
      message: formattedMessage,
      type: type
    };
  }

  private scrollToBottomLogs(): void {
    setTimeout(() => {
      if (this.logsContainer) {
        const element = this.logsContainer.nativeElement;
        element.scrollTop = element.scrollHeight;
      }
    }, 100);
  }

  private padBench(benchList: any[]): any[] {
    const padded = [...benchList];
    while (padded.length < 5) {
      padded.push(null);
    }
    return padded;
  }

  isCardInHand(cardId: string): boolean {
    return this.gameState().player.hand.some(c => c.id === cardId);
  }

  playBasicPokemonToBench(card: any): void {
    const matchId = this.gameState().matchId;
    const playerId = this.gameState().player.id;
    const bench = this.gameState().player.bench;
    const firstEmptyIndex = bench.findIndex(s => s === null);

    if (firstEmptyIndex === -1) {
      this.alertService.showWarning('Your bench is full.', 'BENCH FULL');
      return;
    }

    // Server-authoritative: dispatch only. ActionService no-ops if disconnected.
    this.actionService.dispatch(matchId, {
      type: 'PLAY_BASIC_POKEMON',
      playerId: playerId,
      pokemonCardId: card.id,
      benchIndex: firstEmptyIndex
    });
    this.gameStateService.closeZoom();
  }

  attachEnergyToActive(card: any): void {
    const matchId = this.gameState().matchId;
    const playerId = this.gameState().player.id;
    const active = this.gameState().player.active;

    if (!active) {
      this.alertService.showWarning('There is no active Pokémon.', 'NO ACTIVE POKEMON');
      return;
    }

    // Server-authoritative: dispatch only. ActionService no-ops if disconnected.
    this.actionService.dispatch(matchId, {
      type: 'ATTACH_ENERGY',
      playerId: playerId,
      pokemonId: active.uuid,
      energyCardId: card.id
    });
    this.gameStateService.closeZoom();
  }

  isCardOnBench(cardId: string): boolean {
    return this.gameState().player.bench.some(p => p && p.card.id === cardId);
  }

  retreatToBenchPokemon(card: any): void {
    const benchPokemon = this.gameState().player.bench.find(p => p && p.card.id === card.id);
    if (!benchPokemon) return;

    const matchId = this.gameState().matchId;
    const playerId = this.gameState().player.id;

    // Server-authoritative: dispatch only. ActionService no-ops if disconnected.
    this.actionService.dispatch(matchId, {
      type: 'RETREAT',
      playerId: playerId,
      replacementPokemonId: benchPokemon.uuid
    });
    this.gameStateService.closeZoom();
  }

  playTrainerCard(card: any): void {
    const matchId = this.gameState().matchId;
    const playerId = this.gameState().player.id;

    const nameLower = card.name.toLowerCase();
    const isSelfTargetingCard = nameLower === 'potion' || nameLower === 'max elixir' ||
      nameLower === 'cassius' || nameLower === 'casio' ||
      nameLower === 'evosoda' || nameLower === 'malla evolutiva';
    const subtypesLower = card.subtypes.map((s: string) => s.toLowerCase());
    const isToolCard = subtypesLower.includes('pokémon tool') || subtypesLower.includes('pokemon tool');

    const active = this.gameState().player.active;
    const bench = this.gameState().player.bench.filter(p => p !== null);

    // Determine if we need to select a target from multiple choices
    if ((isSelfTargetingCard || isToolCard) && bench.length > 0) {
      const options: any[] = [];
      if (active) {
        options.push({
          uuid: active.uuid,
          name: active.card.name,
          imageUrlSmall: active.card.imageUrlSmall,
          hp: active.card.hp,
          damageCounters: active.damageCounters,
          type: 'Active'
        });
      }
      bench.forEach(p => {
        options.push({
          uuid: p.uuid,
          name: p.card.name,
          imageUrlSmall: p.card.imageUrlSmall,
          hp: p.card.hp,
          damageCounters: p.damageCounters,
          type: 'Bench'
        });
      });

      this.pendingTrainerCard.set(card);
      this.trainerTargetTitle.set(`SELECT TARGET FOR ${card.name.toUpperCase()}`);
      this.trainerTargetOptions.set(options);
      this.isTrainerTargetOpen.set(true);
      this.gameStateService.closeZoom();
      return;
    }

    // Default target resolution (no choice needed or not self-targeting/tool)
    let targetId: string | undefined = undefined;
    if (isSelfTargetingCard || isToolCard) {
      targetId = active?.uuid;
    } else if (nameLower === 'team flare grunt' || nameLower === 'recluta del team flare') {
      const opponentActive = this.gameState().opponent.active;
      targetId = opponentActive?.uuid;
    }

    this.executeTrainerCardPlay(card, targetId);
    this.gameStateService.closeZoom();
  }

  closeTrainerTargetSelection(): void {
    this.isTrainerTargetOpen.set(false);
    this.pendingTrainerCard.set(null);
  }

  selectTrainerTarget(targetUuid: string): void {
    const card = this.pendingTrainerCard();
    if (!card) return;

    this.isTrainerTargetOpen.set(false);
    this.pendingTrainerCard.set(null);
    this.gameStateService.closeZoom();

    this.executeTrainerCardPlay(card, targetUuid);
  }

  private executeTrainerCardPlay(card: any, targetId: string | undefined): void {
    const matchId = this.gameState().matchId;
    const playerId = this.gameState().player.id;

    // Server-authoritative: dispatch only. ActionService no-ops if disconnected.
    const subtypesLower = card.subtypes.map((s: string) => s.toLowerCase());
    if (subtypesLower.includes('pokémon tool') || subtypesLower.includes('pokemon tool')) {
      this.actionService.dispatch(matchId, {
        type: 'ATTACH_TOOL',
        playerId: playerId,
        toolCardId: card.id,
        targetPokemonId: targetId
      });
    } else if (subtypesLower.includes('item')) {
      this.actionService.dispatch(matchId, {
        type: 'PLAY_ITEM',
        playerId: playerId,
        itemCardId: card.id,
        targetPokemonId: targetId
      });
    } else if (subtypesLower.includes('supporter')) {
      this.actionService.dispatch(matchId, {
        type: 'PLAY_SUPPORTER',
        playerId: playerId,
        supporterCardId: card.id,
        targetPokemonId: targetId
      });
    } else if (subtypesLower.includes('stadium')) {
      this.actionService.dispatch(matchId, {
        type: 'PLAY_STADIUM',
        playerId: playerId,
        stadiumCardId: card.id
      });
    }
  }

  openRetreatSelection(bench: any[]): void {
    this.availableBenchPokemon.set(bench);
    this.isRetreatSelectionOpen.set(true);
  }

  closeRetreatSelection(): void {
    this.isRetreatSelectionOpen.set(false);
  }

  selectRetreatTarget(target: any): void {
    this.isRetreatSelectionOpen.set(false);
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'RETREAT',
      playerId: this.gameState().player.id,
      replacementPokemonId: target.uuid
    });
  }

  openAttackSelectionModal(options: { index: number; name: string; damage: string; cost: string[]; text?: string }[]): void {
    this.attackOptions.set(options);
    this.isAttackSelectionOpen.set(true);
  }

  closeAttackSelection(): void {
    this.isAttackSelectionOpen.set(false);
  }

  selectAttack(attackIndex: number): void {
    this.isAttackSelectionOpen.set(false);
    const attackName = this.attackOptions().find(o => o.index === attackIndex)?.name;

    if (attackName && this.ATTACKS_REQUIRING_SWITCH_TARGET.has(attackName)) {
      this.openSwitchTargetSelectionModal(attackIndex);
      return;
    }

    if (attackName && attackName.toLowerCase() === 'torment') {
      this.openTormentSelectionModal(attackIndex);
      return;
    }

    if (attackName && attackName.toLowerCase() === 'charge dash') {
      this.openChargeDashPrompt(attackIndex);
      return;
    }

    if (attackName && attackName.toLowerCase() === 'seafaring') {
      const options = this.gameState().player.bench.filter(p => p !== null);
      if (options.length > 0) {
        this.openMultiTargetSelectionModal(
          attackIndex,
          'SEAFARING: SELECT ENERGY TARGETS',
          'Choose up to 3 of your Benched Pokémon to prioritize for attaching Water Energy (one for each heads flipped):',
          options,
          3
        );
        return;
      }
    }

    if (attackName && attackName.toLowerCase() === 'hydro bombard') {
      const options = this.gameState().opponent.bench.filter(p => p !== null);
      if (options.length > 0) {
        this.openMultiTargetSelectionModal(
          attackIndex,
          'HYDRO BOMBARD: SELECT BENCH TARGETS',
          'Choose 2 of your opponent\'s Benched Pokémon to deal 30 damage to each:',
          options,
          2
        );
        return;
      }
    }

    if (attackName && attackName.toLowerCase() === 'magma mantle') {
      this.openMagmaMantlePrompt(attackIndex);
      return;
    }

    if (attackName && (
      attackName.toLowerCase() === 'rapid spin' ||
      attackName.toLowerCase() === 'bounce' ||
      attackName.toLowerCase() === 'energy glide'
    )) {
      const options = this.gameState().player.bench.filter(p => p !== null);
      if (options.length > 0) {
        this.openMultiTargetSelectionModal(
          attackIndex,
          `${attackName.toUpperCase()}: SELECT BENCH TARGET`,
          `Choose one of your Benched Pokémon to switch with your Active Pokémon:`,
          options,
          1
        );
        return;
      }
    }

    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DECLARE_ATTACK',
      playerId: this.gameState().player.id,
      attackIndex: attackIndex
    });
  }

  openMagmaMantlePrompt(attackIndex: number): void {
    this.pendingMagmaMantleAttackIndex = attackIndex;
    this.isMagmaMantlePromptOpen.set(true);
  }

  closeMagmaMantlePrompt(): void {
    this.isMagmaMantlePromptOpen.set(false);
  }

  selectMagmaMantleOption(useDiscard: boolean): void {
    this.isMagmaMantlePromptOpen.set(false);
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DECLARE_ATTACK',
      playerId: this.gameState().player.id,
      attackIndex: this.pendingMagmaMantleAttackIndex,
      chooseOption: useDiscard
    });
  }

  openMultiTargetSelectionModal(attackIndex: number, title: string, description: string, options: any[], maxCount: number): void {
    this.pendingMultiTargetAttackIndex = attackIndex;
    this.multiTargetTitle.set(title);
    this.multiTargetDescription.set(description);
    this.multiTargetOptions.set(options);
    this.multiTargetMaxCount.set(maxCount);
    this.selectedMultiTargetUuids.set([]);
    this.isMultiTargetSelectionOpen.set(true);
  }

  closeMultiTargetSelection(): void {
    this.isMultiTargetSelectionOpen.set(false);
  }

  toggleMultiTargetSelection(uuid: string): void {
    const selected = [...this.selectedMultiTargetUuids()];
    const index = selected.indexOf(uuid);
    if (index > -1) {
      selected.splice(index, 1);
    } else {
      if (selected.length < this.multiTargetMaxCount()) {
        selected.push(uuid);
      }
    }
    this.selectedMultiTargetUuids.set(selected);
  }

  confirmMultiTargetSelection(): void {
    this.isMultiTargetSelectionOpen.set(false);
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DECLARE_ATTACK',
      playerId: this.gameState().player.id,
      attackIndex: this.pendingMultiTargetAttackIndex,
      targetPokemonIds: this.selectedMultiTargetUuids()
    });
  }

  openTormentSelectionModal(attackIndex: number): void {
    this.pendingTormentAttackIndex = attackIndex;
    const opponentActive = this.gameState().opponent.active;
    if (opponentActive && opponentActive.card && opponentActive.card.attacks) {
      const options = opponentActive.card.attacks.map((att: any, idx: number) => ({
        index: idx,
        name: att.name
      }));
      this.tormentOptions.set(options);
      this.isTormentSelectionOpen.set(true);
    } else {
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'DECLARE_ATTACK',
        playerId: this.gameState().player.id,
        attackIndex: attackIndex
      });
    }
  }

  closeTormentSelection(): void {
    this.isTormentSelectionOpen.set(false);
  }

  selectTormentOption(opponentAttackIndex: number): void {
    this.isTormentSelectionOpen.set(false);
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DECLARE_ATTACK',
      playerId: this.gameState().player.id,
      attackIndex: this.pendingTormentAttackIndex,
      chosenAttackIndex: opponentAttackIndex
    });
  }

  openChargeDashPrompt(attackIndex: number): void {
    this.pendingChargeDashAttackIndex = attackIndex;
    this.isChargeDashPromptOpen.set(true);
  }

  closeChargeDashPrompt(): void {
    this.isChargeDashPromptOpen.set(false);
  }

  selectChargeDashOption(useBoost: boolean): void {
    this.isChargeDashPromptOpen.set(false);
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DECLARE_ATTACK',
      playerId: this.gameState().player.id,
      attackIndex: this.pendingChargeDashAttackIndex,
      chooseOption: useBoost
    });
  }

  openSwitchTargetSelectionModal(attackIndex: number): void {
    this.pendingSwitchAttackIndex = attackIndex;
    this.switchTargetOptions.set(this.gameState().opponent.bench.filter(p => p !== null));
    this.isSwitchTargetSelectionOpen.set(true);
  }

  closeSwitchTargetSelection(): void {
    this.isSwitchTargetSelectionOpen.set(false);
  }

  selectSwitchTarget(target: any): void {
    this.isSwitchTargetSelectionOpen.set(false);
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DECLARE_ATTACK',
      playerId: this.gameState().player.id,
      attackIndex: this.pendingSwitchAttackIndex,
      targetPokemonId: target.uuid
    });
  }

  triggerCoinFlipAnimation(event: any): void {
    if (this.coinFlipTimeout) {
      clearTimeout(this.coinFlipTimeout);
      this.coinFlipTimeout = null;
    }

    const message = event.message || '';
    const matches = message.match(/\b(HEADS|TAILS)\b/gi);
    if (matches && matches.length > 0) {
      const outcomes = matches.map((m: string) => m.toUpperCase() as 'HEADS' | 'TAILS');
      const coins = outcomes.map((res: 'HEADS' | 'TAILS') => ({
        result: res,
        animClass: res === 'HEADS' ? 'animate-flip-heads' : 'animate-flip-tails'
      }));

      this.activeCoins.set(coins);
      this.showCoinOverlay.set(true);

      this.coinFlipTimeout = setTimeout(() => {
        this.showCoinOverlay.set(false);
        this.coinFlipTimeout = setTimeout(() => {
          this.activeCoins.set(null);
        }, 300);
      }, 3500);
    }
  }

  triggerAttackAnimation(event: any): void {
    const currentPlayer = this.authService.currentPlayer();
    const myPlayerId = currentPlayer ? String(currentPlayer.userId) : null;
    if (!myPlayerId) return;

    const attackerPlayerId = event.playerId ? String(event.playerId) : null;
    const isMyAttack = attackerPlayerId === myPlayerId;
    const target = isMyAttack ? 'opponent' : 'player';

    const attacker = isMyAttack ? this.gameState().player.active : this.gameState().opponent.active;
    if (!attacker) return;

    const elementType = attacker.card.types?.[0]?.toLowerCase() || 'colorless';

    // Set signals to trigger any conditional component rendering if needed
    this.activeAttackEffect.set({ target, type: elementType });
    this.cdr.markForCheck();

    // Start high-performance Canvas particle physics system
    this.startParticlesAnimation(elementType, target);

    // Auto-dismiss the attack effect after 1.5 seconds
    setTimeout(() => {
      this.activeAttackEffect.set(null);
      this.cdr.markForCheck();
    }, 1500);
  }

  private startParticlesAnimation(type: string, target: 'player' | 'opponent'): void {
    // Stop any currently running animation
    this.stopAnimation();

    const canvas = this.particlesCanvas?.nativeElement;
    if (!canvas) return;

    this.canvasContext = canvas.getContext('2d');
    if (!this.canvasContext) return;

    this.resizeCanvas();
    this.isAnimating = true;
    this.particleEngine.reset();
    this.animationStartTime = 0;
    this.shakeTriggered = false;
    this.computeAnimPositions();

    // Start the render loop
    this.animationFrameId = requestAnimationFrame((t) => this.animate(t));
  }

  /**
   * Resolves the attacker/defender card centers from the DOM once per attack
   * instead of on every animation frame (the highest-impact perf fix: this used
   * to force a synchronous layout reflow ~120+ times per attack).
   */
  private computeAnimPositions(): void {
    const canvas = this.particlesCanvas?.nativeElement;
    if (!canvas) return;

    const isMyAttack = this.activeAttackEffect()?.target === 'opponent';

    const attackerSelector = isMyAttack
      ? 'section[aria-label="My Active Pokémon"] article'
      : 'section[aria-label="Opponent\'s Active Pokémon"] article';
    const defenderSelector = isMyAttack
      ? 'section[aria-label="Opponent\'s Active Pokémon"] article'
      : 'section[aria-label="My Active Pokémon"] article';

    const startCenter = this.getCardCenter(attackerSelector);
    const endCenter = this.getCardCenter(defenderSelector);

    this.animStartX = startCenter ? startCenter.x : canvas.width / 2;
    this.animStartY = startCenter ? startCenter.y : (isMyAttack ? canvas.height * 0.75 : canvas.height * 0.25);
    this.animEndX = endCenter ? endCenter.x : canvas.width / 2;
    this.animEndY = endCenter ? endCenter.y : (isMyAttack ? canvas.height * 0.25 : canvas.height * 0.75);
  }

  stopAnimation(): void {
    this.isAnimating = false;
    if (this.animationFrameId !== null) {
      cancelAnimationFrame(this.animationFrameId);
      this.animationFrameId = null;
    }
    const canvas = this.particlesCanvas?.nativeElement;
    if (canvas && this.canvasContext) {
      this.canvasContext.clearRect(0, 0, canvas.width, canvas.height);
    }
    this.particleEngine.reset();
    this.shakeScreen.set(false);
  }

  private animate(timestamp: number): void {
    if (!this.isAnimating) return;

    if (!this.animationStartTime) {
      this.animationStartTime = timestamp;
    }

    const elapsed = timestamp - this.animationStartTime;
    const progress = Math.min(elapsed / this.animationDuration, 1);

    const ctx = this.canvasContext;
    const canvas = this.particlesCanvas?.nativeElement;
    if (!ctx || !canvas) {
      this.stopAnimation();
      return;
    }

    ctx.clearRect(0, 0, canvas.width, canvas.height);

    const startX = this.animStartX;
    const startY = this.animStartY;
    const endX = this.animEndX;
    const endY = this.animEndY;

    const type = this.activeAttackEffect()?.type || 'colorless';

    // Screen shake triggers on impact (approx 500ms into attack)
    if (elapsed >= 500 && !this.shakeTriggered) {
      this.shakeTriggered = true;
      this.shakeScreen.set(true);
      setTimeout(() => {
        this.shakeScreen.set(false);
      }, 400);
    }

    // Dynamic emitters based on element type
    this.particleEngine.emit(type, startX, startY, endX, endY, elapsed, progress);

    // Update and draw
    this.particleEngine.updateAndDraw(ctx, startX, startY, endX, endY, elapsed, progress, type);

    if (progress < 1 || this.particleEngine.hasActive) {
      this.animationFrameId = requestAnimationFrame((t) => this.animate(t));
    } else {
      this.stopAnimation();
    }
  }

  private getCardCenter(selector: string): { x: number, y: number } | null {
    const cardEl = document.querySelector(selector);
    const canvasEl = this.particlesCanvas?.nativeElement;
    if (!cardEl || !canvasEl) return null;

    const cardRect = cardEl.getBoundingClientRect();
    const canvasRect = canvasEl.getBoundingClientRect();

    return {
      x: (cardRect.left + cardRect.width / 2) - canvasRect.left,
      y: (cardRect.top + cardRect.height / 2) - canvasRect.top
    };
  }

  isCardActive(cardId: string): boolean {
    const active = this.gameState().player.active;
    return active ? active.card.id === cardId : false;
  }

  openAttackSelectionFromZoom(card: any): void {
    this.gameStateService.closeZoom();
    const active = this.gameState().player.active;
    if (!active || !active.card.attacks) return;

    const options = active.card.attacks.map((att: any, index: number) => {
      const damageVal = att.baseDamage !== undefined && att.baseDamage !== null ? att.baseDamage : att.damage;
      const costArray = att.energyCost || att.cost || [];
      return {
        index: index,
        name: att.name,
        damage: damageVal ? String(damageVal) : '0',
        cost: Array.isArray(costArray) ? costArray.map((c: any) => String(c)) : [],
        text: att.text || att.effectText || ''
      };
    });

    this.openAttackSelectionModal(options);
  }

  openRetreatSelectionFromZoom(card: any): void {
    this.gameStateService.closeZoom();
    const bench = this.gameState().player.bench.filter(p => p !== null);
    this.openRetreatSelection(bench);
  }

  drawCard(): void {
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DRAW_CARD',
      playerId: this.gameState().player.id
    });
  }

  endTurn(): void {
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'END_TURN',
      playerId: this.gameState().player.id
    });
  }

  // Dispatches a USE_ABILITY action for the given ability index.
  // Single dispatch point used by both the FAB and the Zoom Modal — DRY.
  useAbility(abilityIndex: number): void {
    const state = this.gameState();
    const active = state.player.active;
    if (!active) return;
    this.isAbilitySelectionOpen.set(false);
    this.gameStateService.closeZoom();
    this.actionService.dispatch(state.matchId, {
      type: 'USE_ABILITY',
      playerId: state.player.id,
      pokemonId: active.uuid,
      abilityIndex
    });
  }

  handleAbilityFabClick(): void {
    const cta = this.abilityCta();
    if (!cta) return;
    if (cta === 'direct') {
      this.useAbility(0);
    } else {
      this.isAbilitySelectionOpen.set(true);
    }
  }
  isCardOnActive(cardId: string): boolean | null {
    const active = this.gameState().player.active;
    return active && active.card.id === cardId;
  }

  isCardInPlay(cardId: string): boolean {
    return this.isCardOnActive(cardId) || this.isCardOnBench(cardId);
  }

  findPokemonInPlayByCardId(cardId: string): any {
    const active = this.gameState().player.active;
    if (active && active.card.id === cardId) {
      return active;
    }
    return this.gameState().player.bench.find((p: any) => p && p.card.id === cardId);
  }

  useAbilityFromCard(cardId: string, abilityIndex: number, abilityName: string): void {
    const pip = this.findPokemonInPlayByCardId(cardId);
    if (!pip) return;

    this.gameStateService.closeZoom();
    this.openAbilityTargetSelection(pip.uuid, abilityIndex, abilityName);
  }

  openAbilityTargetSelection(pokemonId: string, abilityIndex: number, abilityName: string): void {
    const active = this.gameState().player.active;
    const bench = this.gameState().player.bench.filter((p: any) => p !== null);
    const allMyPokemon = [active, ...bench].filter((p: any) => p !== null);

    if (abilityName.toLowerCase() === 'fairy transfer') {
      const sources = allMyPokemon.filter((p: any) => {
        return p.attachedEnergies && p.attachedEnergies.some((e: any) =>
          e.types && e.types.includes('FAIRY')
        );
      });

      if (sources.length === 0) {
        this.alertService.showWarning('No Pokémon has Fairy Energy attached.', 'FAIRY TRANSFER');
        return;
      }

      this.pendingAbilityPokemonId.set(pokemonId);
      this.pendingAbilityIndex.set(abilityIndex);
      this.abilityTargetSelectionStep.set('source');
      this.abilityTargetTitle.set('FAIRY TRANSFER - SOURCE');
      this.abilityTargetDescription.set('Select a Pokémon to move Fairy Energy FROM:');

      const options = sources.map((p: any) => ({
        uuid: p.uuid,
        name: p.card.name,
        imageUrlSmall: p.card.imageUrlSmall,
        type: p.card.pokemonType || p.card.types?.[0] || 'N/A',
        hp: p.card.hp,
        damageCounters: p.damageCounters
      }));
      this.abilityTargetOptions.set(options);
      this.isAbilityTargetSelectionOpen.set(true);
    } else if (abilityName.toLowerCase() === 'water shuriken') {
      const opponentActive = this.gameState().opponent.active;
      const opponentBench = this.gameState().opponent.bench.filter((p: any) => p !== null);
      const allOpponentPokemon = [opponentActive, ...opponentBench].filter((p: any) => p !== null);

      if (allOpponentPokemon.length === 0) {
        this.alertService.showWarning('Opponent has no Pokémon in play.', 'WATER SHURIKEN');
        return;
      }

      this.pendingAbilityPokemonId.set(pokemonId);
      this.pendingAbilityIndex.set(abilityIndex);
      this.abilityTargetSelectionStep.set('target');
      this.abilityTargetTitle.set('WATER SHURIKEN - TARGET');
      this.abilityTargetDescription.set('Select an opponent\'s Pokémon to put 3 damage counters on:');

      const options = allOpponentPokemon.map((p: any) => ({
        uuid: p.uuid,
        name: p.card.name,
        imageUrlSmall: p.card.imageUrlSmall,
        type: p.card.pokemonType || p.card.types?.[0] || 'N/A',
        hp: p.card.hp,
        damageCounters: p.damageCounters
      }));
      this.abilityTargetOptions.set(options);
      this.isAbilityTargetSelectionOpen.set(true);
    } else {
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'USE_ABILITY',
        playerId: this.gameState().player.id,
        pokemonId: pokemonId,
        abilityIndex: abilityIndex
      });
    }
  }

  selectAbilityTarget(uuid: string): void {
    if (this.abilityTargetSelectionStep() === 'source') {
      this.abilitySourcePokemonId.set(uuid);
      this.abilityTargetSelectionStep.set('target');
      this.abilityTargetTitle.set('FAIRY TRANSFER - TARGET');
      this.abilityTargetDescription.set('Select a Pokémon to move Fairy Energy TO:');

      const active = this.gameState().player.active;
      const bench = this.gameState().player.bench.filter((p: any) => p !== null);
      const allMyPokemon = [active, ...bench].filter((p: any) => p !== null);

      const options = allMyPokemon.map((p: any) => ({
        uuid: p.uuid,
        name: p.card.name,
        imageUrlSmall: p.card.imageUrlSmall,
        type: p.card.pokemonType || p.card.types?.[0] || 'N/A',
        hp: p.card.hp,
        damageCounters: p.damageCounters
      }));
      this.abilityTargetOptions.set(options);
    } else {
      const matchId = this.gameState().matchId;
      const playerId = this.gameState().player.id;
      const pokemonId = this.pendingAbilityPokemonId();
      const abilityIndex = this.pendingAbilityIndex();
      const sourceId = this.abilitySourcePokemonId();

      this.isAbilityTargetSelectionOpen.set(false);
      this.pendingAbilityPokemonId.set(null);
      this.abilitySourcePokemonId.set(null);

      if (pokemonId !== null) {
        this.actionService.dispatch(matchId, {
          type: 'USE_ABILITY',
          playerId: playerId,
          pokemonId: pokemonId,
          abilityIndex: abilityIndex,
          sourcePokemonId: sourceId,
          targetPokemonId: uuid
        });
      }
    }
  }

  closeAbilityTargetSelection(): void {
    this.isAbilityTargetSelectionOpen.set(false);
    this.pendingAbilityPokemonId.set(null);
    this.abilitySourcePokemonId.set(null);
  }

  closePromotionSelector(): void {
    this.isPromotionModalDismissed.set(true);
  }

  openPromotionSelector(): void {
    this.isPromotionModalDismissed.set(false);
  }

  selectPromotionTarget(target: any): void {
    this.closePromotionSelector();
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'RETREAT',
      playerId: this.gameState().player.id,
      replacementPokemonId: target.uuid
    });
  }

  currentHp(pokemon: any): number {
    if (!pokemon || !pokemon.card) return 0;
    const maxHp = Number(pokemon.card.hp) || 0;
    return Math.max(0, maxHp - (pokemon.damageCounters ?? 0) * 10);
  }

  getWaterEnergiesInDiscard(): number {
    const discard = this.gameState()?.player?.discardPile;
    if (!discard) return 0;
    return discard.filter((c: any) => c.name && c.name.toLowerCase() === 'water energy').length;
  }

}
