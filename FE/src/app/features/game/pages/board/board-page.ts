import {
  ChangeDetectionStrategy, ChangeDetectorRef, Component,
  DestroyRef, inject, OnInit, signal, ElementRef, ViewChild, HostListener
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

import { NgClass } from '@angular/common';
import { ModalComponent } from '../../../../shared/components/modal/modal';

@Component({
  selector: 'app-board-page',
  imports: [
    ActionBarComponent,
    SetupArenaComponent,
    BattleArenaComponent,
    CoinFlipComponent,
    MatchResultModalComponent,
    ModalComponent,
    NgClass
  ],
  templateUrl: './board-page.html',
  styleUrl: './board-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BoardPage implements OnInit {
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

  // Reactive signals derived from global game state
  readonly gameState = this.gameStateService.gameState;
  readonly matchStatus = this.gameStateService.matchStatus;
  readonly isMyTurn = this.gameStateService.isMyTurn;

  // State of the independent floating overlay panels
  readonly isLogOpen = signal(false);
  readonly isChatOpen = signal(false);

  // Trainer target selection states
  readonly isTrainerTargetOpen = signal(false);
  readonly trainerTargetTitle = signal('');
  readonly trainerTargetOptions = signal<any[]>([]);
  readonly pendingTrainerCard = signal<any | null>(null);

  // Retreat selection states
  readonly isRetreatSelectionOpen = signal(false);
  readonly availableBenchPokemon = signal<any[]>([]);

  // Attack selection states
  readonly isAttackSelectionOpen = signal(false);
  readonly attackOptions = signal<{ index: number; name: string; damage: string; cost: string }[]>([]);

  // Forced-switch target selection states (e.g. Volbeat's "Luring Glow")
  readonly isSwitchTargetSelectionOpen = signal(false);
  readonly switchTargetOptions = signal<any[]>([]);
  private pendingSwitchAttackIndex = 0;

  // Attacks whose effect requires choosing one of the opponent's Benched Pokémon
  private readonly ATTACKS_REQUIRING_SWITCH_TARGET = new Set(['Luring Glow']);

  // Active attack elemental animation overlay state
  readonly activeAttackEffect = signal<{ target: 'player' | 'opponent', type: string } | null>(null);
  readonly shakeScreen = signal<boolean>(false);

  // ViewChild and Canvas properties for particle rendering
  @ViewChild('particlesCanvas') particlesCanvas!: ElementRef<HTMLCanvasElement>;
  private canvasContext: CanvasRenderingContext2D | null = null;
  private particles: any[] = [];
  private vinePaths: { points: {x: number, y: number}[], progress: number }[] = [];
  private animationFrameId: number | null = null;
  private isAnimating = false;
  private animationStartTime = 0;
  private animationDuration = 1500;
  private shakeTriggered = false;

  @HostListener('window:resize')
  onResize(): void {
    this.resizeCanvas();
  }

  private resizeCanvas(): void {
    const canvas = this.particlesCanvas?.nativeElement;
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    canvas.width = rect.width;
    canvas.height = rect.height;
  }

  // Sincronización de animación de moneda
  readonly showStartAnimation = signal<boolean>(true);

  onStartAnimationContinue(): void {
    this.showStartAnimation.set(false);
  }

  ngOnInit(): void {
    const matchId = this.route.snapshot.paramMap.get('matchId');
    console.log(`[BoardPage] Route matchId: ${matchId}`);

    if (matchId) {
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

        // Subscribe to public match topic for events (like INVALID_ACTION and ATTACK_RESOLVED)
        const publicTopicSub = this.wsService.subscribeToTopic(`/topic/matches/${matchId}`, (event: any) => {
          if (event) {
            if (event.type === 'INVALID_ACTION' && String(event.playerId) === playerId) {
              this.alertService.showError(event.message, 'INVALID ACTION');
            } else if (event.type === 'ATTACK_RESOLVED') {
              this.triggerAttackAnimation(event);
            } else if (event.type === 'ABILITY_USED' && String(event.playerId) === playerId) {
              this.alertService.showSuccess(event.message, 'ABILITY USED');
            } else if (event.type === 'ABILITY_FAILED' && String(event.playerId) === playerId) {
              this.alertService.showWarning(event.message, 'ABILITY FAILED');
            }
          }
        });
        this.destroyRef.onDestroy(() => {
          publicTopicSub.unsubscribe();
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

        // If already connected (reconnect scenario), request the current state
        if (this.wsService.isConnected()) {
          this.wsService.send(`/app/matches/${matchId}/reconnect`, {});
        }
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
    // { matchId, status, turnNumber, activePlayerId, turnPhase, myView (PlayerViewDTO), opponentView (OpponentViewDTO) }
    const bs = backendState as any;

    this.gameStateService.gameState.update(currentFrontendState => {
      const updated = { ...currentFrontendState };

      // Sync match-level fields
      if (bs.matchId !== undefined) updated.matchId = String(bs.matchId);
      if (bs.status !== undefined) updated.status = bs.status;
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

  toggleLog(): void {
    this.isLogOpen.update(v => !v);
  }

  toggleChat(): void {
    this.isChatOpen.update(v => !v);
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

    if (this.wsService.isConnected()) {
      this.actionService.dispatch(matchId, {
        type: 'PLAY_BASIC_POKEMON',
        playerId: playerId,
        pokemonCardId: card.id,
        benchIndex: firstEmptyIndex
      });
    } else {
      this.gameStateService.placeOnBench(card.id, firstEmptyIndex);
    }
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

    if (this.wsService.isConnected()) {
      this.actionService.dispatch(matchId, {
        type: 'ATTACH_ENERGY',
        playerId: playerId,
        pokemonId: active.uuid,
        energyCardId: card.id
      });
    } else {
      this.gameStateService.executeAttachEnergy();
    }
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

    if (this.wsService.isConnected()) {
      this.actionService.dispatch(matchId, {
        type: 'RETREAT',
        playerId: playerId,
        replacementPokemonId: benchPokemon.uuid
      });
    } else {
      const idx = this.gameState().player.bench.findIndex(p => p && p.card.id === card.id);
      if (idx !== -1) {
        this.gameState.update(state => {
          const activePokemon = state.player.active;
          const bPokemon = state.player.bench[idx]!;
          const newBench = [...state.player.bench];
          if (activePokemon) {
            newBench[idx] = activePokemon;
          } else {
            newBench[idx] = null;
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
    }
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

    if (this.wsService.isConnected()) {
      const subtypesLower = card.subtypes.map((s: string) => s.toLowerCase());
      if (subtypesLower.includes('item')) {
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
      } else if (subtypesLower.includes('pokémon tool') || subtypesLower.includes('pokemon tool')) {
        this.actionService.dispatch(matchId, {
          type: 'ATTACH_TOOL',
          playerId: playerId,
          toolCardId: card.id,
          targetPokemonId: targetId
        });
      }
    } else {
      // Modo offline: simplemente removemos la carta de la mano
      this.gameState.update(state => {
        const newHand = state.player.hand.filter(c => c.id !== card.id);
        return {
          ...state,
          player: {
            ...state.player,
            hand: newHand
          }
        };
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

  openAttackSelectionModal(options: { index: number; name: string; damage: string; cost: string }[]): void {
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

    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DECLARE_ATTACK',
      playerId: this.gameState().player.id,
      attackIndex: attackIndex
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
    this.particles = [];
    this.vinePaths = [];
    this.animationStartTime = 0;
    this.shakeTriggered = false;

    // Start the render loop
    this.animationFrameId = requestAnimationFrame((t) => this.animate(t));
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
    this.particles = [];
    this.vinePaths = [];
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

    const isMyAttack = this.activeAttackEffect()?.target === 'opponent';

    const attackerSelector = isMyAttack 
      ? 'section[aria-label="My Active Pokémon"] article'
      : 'section[aria-label="Opponent\'s Active Pokémon"] article';
    const defenderSelector = isMyAttack 
      ? 'section[aria-label="Opponent\'s Active Pokémon"] article'
      : 'section[aria-label="My Active Pokémon"] article';

    const startCenter = this.getCardCenter(attackerSelector);
    const endCenter = this.getCardCenter(defenderSelector);

    const startX = startCenter ? startCenter.x : canvas.width / 2;
    const startY = startCenter ? startCenter.y : (isMyAttack ? canvas.height * 0.75 : canvas.height * 0.25);
    const endX = endCenter ? endCenter.x : canvas.width / 2;
    const endY = endCenter ? endCenter.y : (isMyAttack ? canvas.height * 0.25 : canvas.height * 0.75);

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
    this.emitParticles(type, startX, startY, endX, endY, elapsed, progress);

    // Update and draw
    this.updateAndDrawParticles(ctx, endX, endY, elapsed, progress);

    if (progress < 1 || this.particles.length > 0) {
      this.animationFrameId = requestAnimationFrame((t) => this.animate(t));
    } else {
      this.stopAnimation();
    }
  }

  private emitParticles(type: string, startX: number, startY: number, endX: number, endY: number, elapsed: number, progress: number): void {
    if (progress >= 0.6) return; // Stop emitting new traveling particles after 60% progress

    if (type === 'fire') {
      for (let i = 0; i < 1; i++) {
        const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.35;
        const speed = 5 + Math.random() * 6;
        this.particles.push({
          x: startX,
          y: startY,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          radius: 5 + Math.random() * 6,
          color: '#ffffff', // Start white hot at the flame nozzle
          alpha: 1,
          life: 0,
          maxLife: 35 + Math.floor(Math.random() * 15),
          type: 'fire',
          startX, startY, endX, endY
        });
      }
    } else if (type === 'water') {
      if (Math.random() < 0.45) {
        this.particles.push({
          x: startX,
          y: startY,
          vx: 0,
          vy: 0,
          radius: 8 + Math.random() * 10,
          color: '#0ea5e9',
          alpha: 0.8,
          life: 0,
          maxLife: 40,
          type: 'water',
          travelProgress: 0,
          startX, startY, endX, endY,
          waveOffset: Math.random() * Math.PI * 2
        });
      }
    } else if (type === 'grass') {
      // Initialize vine paths if empty
      if (this.vinePaths.length === 0) {
        this.vinePaths = [
          this.generateVinePath(startX, startY, endX, endY, -55),
          this.generateVinePath(startX, startY, endX, endY, 55)
        ];
      }
      if (Math.random() < 0.35) {
        const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.4;
        const speed = 4 + Math.random() * 4;
        this.particles.push({
          x: startX,
          y: startY,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          radius: 5 + Math.random() * 6,
          color: ['#4ade80', '#15803d', '#86efac'][Math.floor(Math.random() * 3)],
          alpha: 0.9,
          life: 0,
          maxLife: 45 + Math.floor(Math.random() * 15),
          type: 'grass-leaf',
          angle: Math.random() * Math.PI * 2,
          spinSpeed: (Math.random() - 0.5) * 0.08,
          startX, startY, endX, endY
        });
      }
    } else if (type === 'lightning' || type === 'electric') {
      if (Math.random() < 0.5) {
        this.particles.push({
          x: endX + (Math.random() - 0.5) * 40,
          y: endY + (Math.random() - 0.5) * 40,
          vx: (Math.random() - 0.5) * 6,
          vy: (Math.random() - 0.5) * 6 - 2,
          radius: 1.5 + Math.random() * 2,
          color: '#facc15',
          alpha: 1,
          life: 0,
          maxLife: 15 + Math.floor(Math.random() * 15),
          type: 'lightning-spark'
        });
      }
    } else if (type === 'psychic') {
      if (Math.random() < 0.5) {
        const orbitAngle = Math.random() * Math.PI * 2;
        const dist = 25 + Math.random() * 15;
        this.particles.push({
          x: startX + Math.cos(orbitAngle) * dist,
          y: startY + Math.sin(orbitAngle) * dist,
          vx: -Math.sin(orbitAngle) * 2.5,
          vy: Math.cos(orbitAngle) * 2.5,
          radius: 4 + Math.random() * 4,
          color: ['#a855f7', '#ec4899', '#c084fc'][Math.floor(Math.random() * 3)],
          alpha: 0.8,
          life: 0,
          maxLife: 50,
          type: 'psychic-orb',
          startX, startY, endX, endY,
          waveOffset: orbitAngle
        });
      }
    } else if (type === 'fighting') {
      if (Math.random() < 0.15) {
        const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.3;
        const speed = 9 + Math.random() * 3;
        this.particles.push({
          x: startX,
          y: startY,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed - 5,
          radius: 7 + Math.random() * 7,
          color: '#78350f',
          alpha: 1,
          life: 0,
          maxLife: 55,
          type: 'fighting-rock',
          angle: Math.random() * Math.PI * 2,
          spinSpeed: (Math.random() - 0.5) * 0.1,
          startX, startY, endX, endY
        });
      }
    } else if (type === 'darkness') {
      if (Math.random() < 0.35) {
        const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.2;
        const speed = 6 + Math.random() * 4;
        this.particles.push({
          x: startX,
          y: startY,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          radius: 10 + Math.random() * 10,
          color: '#1e1b4b',
          alpha: 0.7,
          life: 0,
          maxLife: 45,
          type: 'darkness-shadow',
          startX, startY, endX, endY
        });
      }
    } else if (type === 'metal') {
      if (Math.random() < 0.18) {
        const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.1;
        const speed = 12 + Math.random() * 4;
        this.particles.push({
          x: startX,
          y: startY,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          radius: 1.5,
          color: '#94a3b8',
          alpha: 1,
          life: 0,
          maxLife: 35,
          type: 'metal-spike',
          startX, startY, endX, endY
        });
      }
    } else if (type === 'fairy') {
      if (Math.random() < 0.3) {
        const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.35;
        const speed = 3 + Math.random() * 2.5;
        this.particles.push({
          x: startX,
          y: startY,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          radius: 4 + Math.random() * 4,
          color: ['#f472b6', '#fbcfe8', '#facc15'][Math.floor(Math.random() * 3)],
          alpha: 0.9,
          life: 0,
          maxLife: 45 + Math.floor(Math.random() * 15),
          type: 'fairy-sparkle',
          angle: Math.random() * Math.PI * 2,
          spinSpeed: (Math.random() - 0.5) * 0.05,
          startX, startY, endX, endY
        });
      }
    } else if (type === 'dragon') {
      if (Math.random() < 0.35) {
        this.particles.push({
          x: startX,
          y: startY,
          vx: 0, vy: 0,
          radius: 5 + Math.random() * 4,
          color: '#ef4444',
          alpha: 0.8,
          life: 0, maxLife: 40,
          type: 'dragon-red',
          travelProgress: 0,
          startX, startY, endX, endY,
          waveOffset: 0
        });
        this.particles.push({
          x: startX,
          y: startY,
          vx: 0, vy: 0,
          radius: 5 + Math.random() * 4,
          color: '#3b82f6',
          alpha: 0.8,
          life: 0, maxLife: 40,
          type: 'dragon-blue',
          travelProgress: 0,
          startX, startY, endX, endY,
          waveOffset: 0
        });
      }
    } else { // Colorless wind
      if (Math.random() < 0.15) {
        const angle = Math.atan2(endY - startY, endX - startX) + (Math.random() - 0.5) * 0.1;
        const speed = 11 + Math.random() * 3;
        this.particles.push({
          x: startX,
          y: startY,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          radius: 7 + Math.random() * 7,
          color: 'rgba(241, 245, 249, 0.8)',
          alpha: 0.8,
          life: 0, maxLife: 35,
          type: 'colorless-wind',
          angle: angle + Math.PI / 2,
          startX, startY, endX, endY
        });
      }
    }
  }

  private updateAndDrawParticles(ctx: CanvasRenderingContext2D, endX: number, endY: number, elapsed: number, progress: number): void {
    const type = this.activeAttackEffect()?.type || 'colorless';

    // 1. Draw lightning bolts (electric)
    if ((type === 'lightning' || type === 'electric') && progress < 0.6) {
      if (Math.random() < 0.35) {
        const isMyAttack = this.activeAttackEffect()?.target === 'opponent';
        const attackerSelector = isMyAttack 
          ? 'section[aria-label="My Active Pokémon"] article'
          : 'section[aria-label="Opponent\'s Active Pokémon"] article';
        const startCenter = this.getCardCenter(attackerSelector);
        const canvas = this.particlesCanvas?.nativeElement;
        if (canvas) {
          const startX = startCenter ? startCenter.x : canvas.width / 2;
          const startY = startCenter ? startCenter.y : (isMyAttack ? canvas.height * 0.75 : canvas.height * 0.25);
          this.drawJaggedLightning(ctx, startX, startY, endX, endY);
        }
      }
    }

    // 2. Draw creeping vine paths (grass)
    if (type === 'grass' && this.vinePaths.length > 0) {
      ctx.save();
      ctx.lineWidth = 3.5;
      ctx.lineCap = 'round';
      ctx.shadowBlur = 8;
      ctx.shadowColor = 'rgba(34, 197, 94, 0.4)';

      this.vinePaths.forEach((path) => {
        path.progress = Math.min(path.progress + 0.035, 1);
        const visibleCount = Math.floor(path.points.length * path.progress);
        if (visibleCount > 1) {
          ctx.beginPath();
          ctx.moveTo(path.points[0].x, path.points[0].y);
          for (let i = 1; i < visibleCount; i++) {
            ctx.lineTo(path.points[i].x, path.points[i].y);
          }
          const grad = ctx.createLinearGradient(path.points[0].x, path.points[0].y, endX, endY);
          grad.addColorStop(0, '#22c55e');
          grad.addColorStop(1, '#166534');
          ctx.strokeStyle = grad;
          ctx.stroke();
        }
      });
      ctx.restore();
    }

    // 3. Draw metal slash glare swipe
    if (type === 'metal') {
      const elapsedFromImpact = elapsed - 500;
      if (elapsedFromImpact >= 0 && elapsedFromImpact < 320) {
        this.drawMetalSlashGlare(ctx, endX, endY, elapsedFromImpact / 320);
      }
    }

    // 4. Update and draw particles
    ctx.save();

    this.particles.forEach((p) => {
      p.life++;

      if (p.travelProgress !== undefined) {
        p.travelProgress += 0.024; // approx 40 frames
        if (p.travelProgress >= 1) {
          p.life = p.maxLife; // trigger removal
          this.triggerImpact(p);
          return;
        }

        const dx = p.endX! - p.startX!;
        const dy = p.endY! - p.startY!;
        const len = Math.sqrt(dx*dx + dy*dy);
        const nx = -dy / len;
        const ny = dx / len;

        const bx = p.startX! + dx * p.travelProgress;
        const by = p.startY! + dy * p.travelProgress;

        if (p.type === 'water') {
          const offset = Math.sin(p.travelProgress * Math.PI * 3 + p.waveOffset!) * 35 * (1 - p.travelProgress);
          p.x = bx + nx * offset;
          p.y = by + ny * offset;
        } else if (p.type === 'dragon-red' || p.type === 'dragon-blue') {
          const spiralRadius = 20 * (1 - p.travelProgress);
          const spiralAngle = p.travelProgress * Math.PI * 6;
          const offset = (p.type === 'dragon-red' ? 1 : -1) * Math.sin(spiralAngle) * spiralRadius;
          p.x = bx + nx * offset;
          p.y = by + ny * offset;
        } else {
          p.x = bx;
          p.y = by;
        }
      } else {
        // Free-moving particle physics
        p.x += p.vx;
        p.y += p.vy;

        if (p.type === 'fire') {
          const dx = p.endX! - p.x;
          const dy = p.endY! - p.y;
          const dist = Math.sqrt(dx*dx + dy*dy);

          // Impact check always comes first — before any mutation
          if (dist < 18) {
            p.life = p.maxLife;
            this.spawnFireExplosion(p.x, p.y);
            return;
          }

          // Flame flickers: turbulent lateral wiggle simulates licking fire streams
          p.x += Math.sin(p.life * 0.4 + (p.startX ?? 0) * 0.01) * 3.5;

          p.vx += (dx / dist) * 0.45;
          p.vy += (dy / dist) * 0.45;
          const speed = Math.sqrt(p.vx*p.vx + p.vy*p.vy);
          if (speed > 13) {
            p.vx = (p.vx / speed) * 13;
            p.vy = (p.vy / speed) * 13;
          }

          // Color transition white -> yellow -> orange -> red -> grey (then mutate to smoke)
          const ageRatio = p.life / p.maxLife;
          if (ageRatio < 0.12) {
            p.color = '#ffffff'; // White hot plasma core
          } else if (ageRatio < 0.30) {
            p.color = '#fef08a'; // Bright yellow flame
          } else if (ageRatio < 0.52) {
            p.color = '#fb923c'; // Deep orange
          } else if (ageRatio < 0.72) {
            p.color = '#ef4444'; // Red ember trail
          } else {
            p.color = '#6b7280'; // Cool grey ash — transitions to smoke
            p.type = 'fire-smoke'; // Mutate into rising smoke particle
          }
        } else if (p.type === 'grass-leaf') {
          p.x += Math.sin(p.life * 0.1) * 1.5;
          p.angle! += p.spinSpeed!;
          if (p.startX !== undefined) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx*dx + dy*dy);
            if (dist < 15) {
              p.life = p.maxLife;
              this.spawnLeafBurst(p.x, p.y);
              return;
            }
            p.vx += (dx / dist) * 0.3;
            p.vy += (dy / dist) * 0.3;
          }
        } else if (p.type === 'psychic-orb') {
          if (p.life < 18) {
            p.waveOffset! += 0.18;
            const dist = 32 - p.life * 0.6;
            p.x = p.startX! + Math.cos(p.waveOffset!) * dist;
            p.y = p.startY! + Math.sin(p.waveOffset!) * dist;
          } else if (p.life === 18) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx*dx + dy*dy);
            p.vx = (dx / dist) * 11;
            p.vy = (dy / dist) * 11;
          } else {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx*dx + dy*dy);
            if (dist < 15) {
              p.life = p.maxLife;
              this.spawnPsychicVortex(p.x, p.y);
              return;
            }
          }
        } else if (p.type === 'fighting-rock') {
          p.vy += 0.25; // gravity
          if (p.startX !== undefined) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx*dx + dy*dy);
            if (p.vy > 0 && p.y >= p.endY!) {
              p.life = p.maxLife;
              this.spawnRockShatter(p.x, p.y);
              return;
            }
            p.vx += (dx / dist) * 0.25;
          }
        } else if (p.type === 'darkness-shadow') {
          if (p.startX !== undefined) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx*dx + dy*dy);
            if (dist < 20) {
              p.life = p.maxLife;
              this.spawnDarknessShroud(p.x, p.y);
              return;
            }
            p.vx += (dx / dist) * 0.35;
            p.vy += (dy / dist) * 0.35;
          } else {
            p.vx *= 0.94;
            p.vy *= 0.94;
          }
        } else if (p.type === 'metal-spike') {
          const dx = p.endX! - p.x;
          const dy = p.endY! - p.y;
          const dist = Math.sqrt(dx*dx + dy*dy);
          if (dist < 15) {
            p.life = p.maxLife;
            this.spawnMetalSpark(p.x, p.y);
            return;
          }
        } else if (p.type === 'fairy-sparkle') {
          p.x += Math.sin(p.life * 0.15) * 1;
          p.angle! += p.spinSpeed!;
          if (p.startX !== undefined) {
            const dx = p.endX! - p.x;
            const dy = p.endY! - p.y;
            const dist = Math.sqrt(dx*dx + dy*dy);
            if (dist < 15) {
              p.life = p.maxLife;
              this.spawnFairyBurst(p.x, p.y);
              return;
            }
            p.vx += (dx / dist) * 0.22;
            p.vy += (dy / dist) * 0.22;
          }
        } else if (p.type === 'colorless-wind') {
          const dx = p.endX! - p.x;
          const dy = p.endY! - p.y;
          const dist = Math.sqrt(dx*dx + dy*dy);
          if (dist < 15) {
            p.life = p.maxLife;
            this.spawnSlashSpark(p.x, p.y);
            return;
          }
        } else if (p.type === 'fire-smoke') {
          p.vy -= 0.12; // rises faster
          p.vx *= 0.93;
          p.radius = Math.min(p.radius + 0.25, p.maxLife * 0.6); // smoke expands as it rises
        } else if (p.type === 'fire-spark') {
          p.vx *= 0.92;
          p.vy += 0.18; // real gravity — embers fall down after burst
          p.vy *= 0.98;
        } else if (p.type === 'fire-flash') {
          p.vx *= 0.88; // decelerate quickly — the flash burst dissipates fast
          p.vy *= 0.88;
        } else if (p.type === 'lightning-spark') {
          p.vx *= 0.90; // electric sparks slow down fast
          p.vy *= 0.90;
        } else if (p.type === 'metal-spark') {
          p.vy += 0.12; // gravity — welding sparks arc and fall
          p.vx *= 0.96;
          p.vy *= 0.97;
        } else if (p.type === 'water-splash') {
          p.vy += 0.25;
        } else if (p.type === 'fighting-dust') {
          p.vx *= 0.94;
          p.vy *= 0.94;
        }
      }

      const lifeRatio = p.life / p.maxLife;
      const alpha = p.alpha * (1 - lifeRatio);
      if (alpha <= 0) return;

      ctx.globalAlpha = alpha;

      // Enable additive screen blend for glowy particles
      if (p.type === 'fire' || p.type === 'fire-spark' || p.type === 'fire-flash'
          || p.type === 'lightning-spark' || p.type === 'metal-spark'
          || p.type === 'psychic-orb' || p.type === 'fairy-sparkle') {
        ctx.globalCompositeOperation = 'screen';
        ctx.shadowBlur = p.radius * 2.2;
        ctx.shadowColor = p.color;
      } else {
        ctx.globalCompositeOperation = 'source-over';
        ctx.shadowBlur = 0;
      }

      ctx.fillStyle = p.color;
      ctx.strokeStyle = p.color;

      if (p.type === 'fire') {
        // Draw tapered flame shape pointing in direction of motion
        ctx.save();
        ctx.translate(p.x, p.y);
        const velAngle = Math.atan2(p.vy, p.vx);
        ctx.rotate(velAngle + Math.PI / 2);
        const scale = 1 + lifeRatio * 0.8;
        const r = p.radius * scale;
        ctx.beginPath();
        ctx.moveTo(0, -r * 1.8);
        ctx.quadraticCurveTo(r * 0.8, -r * 0.3, r * 0.6, r * 0.6);
        ctx.quadraticCurveTo(0, r * 1.2, -r * 0.6, r * 0.6);
        ctx.quadraticCurveTo(-r * 0.8, -r * 0.3, 0, -r * 1.8);
        ctx.closePath();
        ctx.fill();
        ctx.restore();
      } else if (p.type === 'fire-spark') {
        // Glowing diamond ember — elongated in direction of velocity
        ctx.save();
        ctx.translate(p.x, p.y);
        const sparkAngle = Math.atan2(p.vy, p.vx);
        ctx.rotate(sparkAngle + Math.PI / 2);
        ctx.beginPath();
        ctx.moveTo(0, -p.radius * 2.2);   // pointed top
        ctx.lineTo(p.radius * 0.9, 0);     // right wing
        ctx.lineTo(0, p.radius * 1.0);     // blunt bottom
        ctx.lineTo(-p.radius * 0.9, 0);    // left wing
        ctx.closePath();
        ctx.fill();
        ctx.restore();
      } else if (p.type === 'grass-leaf') {
        ctx.save();
        ctx.translate(p.x, p.y);
        ctx.rotate(p.angle || 0);
        ctx.beginPath();
        ctx.ellipse(0, 0, p.radius * 1.6, p.radius * 0.7, 0, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      } else if (p.type === 'metal-spike') {
        // Arrow-head shape scaled to radius
        const tipLen = p.radius * 5.5;
        const wingH = p.radius * 1.8;
        ctx.save();
        ctx.translate(p.x, p.y);
        const velAngle = Math.atan2(p.vy, p.vx);
        ctx.rotate(velAngle);
        ctx.beginPath();
        ctx.moveTo(tipLen, 0);
        ctx.lineTo(-tipLen * 0.5, -wingH);
        ctx.lineTo(-tipLen * 0.5, wingH);
        ctx.closePath();
        ctx.fill();
        ctx.restore();
      } else if (p.type === 'colorless-wind') {
        // Spinning crescent arc
        ctx.save();
        ctx.translate(p.x, p.y);
        const windAngle = (p.angle || 0) + p.life * 0.06; // spin over lifetime
        ctx.rotate(windAngle);
        ctx.beginPath();
        ctx.arc(0, 0, p.radius, -Math.PI * 0.6, Math.PI * 0.6);
        ctx.lineWidth = 2;
        ctx.stroke();
        ctx.restore();
      } else if (p.type === 'fairy-sparkle') {
        // Four-pointed star drawn correctly
        ctx.save();
        ctx.translate(p.x, p.y);
        ctx.rotate(p.angle || 0);
        const outer = p.radius * 1.5;
        const inner = p.radius * 0.3;
        ctx.beginPath();
        for (let i = 0; i < 8; i++) {
          const r = i % 2 === 0 ? outer : inner;
          const a = (i * Math.PI) / 4;
          if (i === 0) ctx.moveTo(Math.cos(a) * r, Math.sin(a) * r);
          else ctx.lineTo(Math.cos(a) * r, Math.sin(a) * r);
        }
        ctx.closePath();
        ctx.fill();
        ctx.restore();
      } else if (p.type === 'fighting-rock') {
        // Rough hexagon rock chunk
        ctx.save();
        ctx.translate(p.x, p.y);
        ctx.rotate(p.angle || 0);
        ctx.beginPath();
        const sides = 6;
        for (let i = 0; i < sides; i++) {
          const a = (i / sides) * Math.PI * 2;
          // Randomize each vertex slightly for a jagged rock look
          const jitter = 0.75 + ((i * 37 + 13) % 7) * 0.07;
          const rx = Math.cos(a) * p.radius * jitter;
          const ry = Math.sin(a) * p.radius * jitter;
          if (i === 0) ctx.moveTo(rx, ry); else ctx.lineTo(rx, ry);
        }
        ctx.closePath();
        ctx.fill();
        ctx.restore();
      } else if (p.type === 'psychic-vortex') {
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.radius * (0.6 + lifeRatio * 1.4), 0, Math.PI * 2);
        ctx.lineWidth = 2.5 * (1 - lifeRatio);
        ctx.stroke();
      } else if (p.type === 'fire-smoke') {
        // Soft radial smoke cloud — gradient drawn at full alpha; globalAlpha handles fade-out
        const smGrad = ctx.createRadialGradient(p.x, p.y, 0, p.x, p.y, p.radius);
        smGrad.addColorStop(0, 'rgba(70,70,70,0.7)');
        smGrad.addColorStop(0.55, 'rgba(45,45,45,0.4)');
        smGrad.addColorStop(1, 'rgba(20,20,20,0)');
        ctx.fillStyle = smGrad;
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
        ctx.fill();
      } else if (p.type === 'fire-flash') {
        // Glowing hot orb — screen blend makes it bloom bright
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
        ctx.fill();
      } else {
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
        ctx.fill();
      }
    });

    this.particles = this.particles.filter(p => p.life < p.maxLife);
    ctx.restore();
  }

  private triggerImpact(p: any): void {
    if (p.type === 'water') {
      this.spawnWaterSplash(p.x, p.y);
    } else if (p.type === 'dragon-red' || p.type === 'dragon-blue') {
      this.spawnDragonExplosion(p.x, p.y);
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

  private generateVinePath(startX: number, startY: number, endX: number, endY: number, offset: number): { points: {x: number, y: number}[], progress: number } {
    const points: {x: number, y: number}[] = [];
    const midX = (startX + endX) / 2;
    const midY = (startY + endY) / 2;

    const dx = endX - startX;
    const dy = endY - startY;
    const len = Math.sqrt(dx*dx + dy*dy);
    const nx = -dy / len;
    const ny = dx / len;

    const cpX = midX + nx * offset;
    const cpY = midY + ny * offset;

    for (let i = 0; i <= 60; i++) {
      const t = i / 60;
      const x = (1 - t) * (1 - t) * startX + 2 * (1 - t) * t * cpX + t * t * endX;
      const y = (1 - t) * (1 - t) * startY + 2 * (1 - t) * t * cpY + t * t * endY;
      points.push({ x, y });
    }

    return { points, progress: 0 };
  }

  private drawJaggedLightning(ctx: CanvasRenderingContext2D, startX: number, startY: number, endX: number, endY: number): void {
    ctx.save();
    ctx.beginPath();
    ctx.moveTo(startX, startY);

    const dx = endX - startX;
    const dy = endY - startY;
    const len = Math.sqrt(dx*dx + dy*dy);
    const nx = -dy / len;
    const ny = dx / len;

    const steps = 8;
    for (let i = 1; i < steps; i++) {
      const t = i / steps;
      const baseX = startX + dx * t;
      const baseY = startY + dy * t;
      const disp = (Math.random() - 0.5) * 45;
      ctx.lineTo(baseX + nx * disp, baseY + ny * disp);
    }
    ctx.lineTo(endX, endY);

    ctx.lineWidth = 2 + Math.random() * 3;
    ctx.strokeStyle = '#ffffff';
    ctx.shadowBlur = 12;
    ctx.shadowColor = '#facc15';
    ctx.lineJoin = 'miter';
    ctx.stroke();

    ctx.lineWidth = 1;
    ctx.strokeStyle = '#fef08a';
    ctx.stroke();

    ctx.restore();
  }

  private drawMetalSlashGlare(ctx: CanvasRenderingContext2D, x: number, y: number, progress: number): void {
    ctx.save();
    ctx.translate(x, y);
    ctx.rotate(Math.PI / 6);

    const width = 110;
    const height = 150;

    ctx.beginPath();
    ctx.rect(-width/2, -height/2, width, height);
    ctx.clip();

    const grad = ctx.createLinearGradient(-width, 0, width, 0);
    const pos = -width + width * 2 * progress;
    grad.addColorStop(Math.max(0, (pos - 35 + width) / (width * 2)), 'rgba(255, 255, 255, 0)');
    grad.addColorStop(Math.max(0, Math.min(1, (pos + width) / (width * 2))), 'rgba(255, 255, 255, 0.85)');
    grad.addColorStop(Math.min(1, (pos + 35 + width) / (width * 2)), 'rgba(255, 255, 255, 0)');

    ctx.fillStyle = grad;
    ctx.fillRect(-width, -height/2, width * 2, height);

    ctx.restore();
  }

  private spawnWaterSplash(x: number, y: number): void {
    const count = 10 + Math.floor(Math.random() * 8);
    for (let i = 0; i < count; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 2.5 + Math.random() * 5.5;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed - 1.8,
        radius: 2 + Math.random() * 3.5,
        color: '#38bdf8',
        alpha: 0.8,
        life: 0,
        maxLife: 20 + Math.floor(Math.random() * 15),
        type: 'water-splash'
      });
    }
  }

  private spawnDragonExplosion(x: number, y: number): void {
    const count = 12 + Math.floor(Math.random() * 6);
    for (let i = 0; i < count; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 3 + Math.random() * 5;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed - 1,
        radius: 3 + Math.random() * 4,
        color: Math.random() < 0.5 ? '#ef4444' : '#3b82f6',
        alpha: 1,
        life: 0,
        maxLife: 20 + Math.floor(Math.random() * 15),
        type: 'fire-smoke'
      });
    }
  }

  private spawnFireExplosion(x: number, y: number): void {
    // 1. Central hot flash burst (glowing white orbs that fade fast)
    for (let i = 0; i < 5; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 4 + Math.random() * 6;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed - 2,
        radius: 6 + Math.random() * 8,
        color: '#fff7ed',
        alpha: 1,
        life: 0,
        maxLife: 12 + Math.floor(Math.random() * 6),
        type: 'fire-flash'
      });
    }

    // 2. Glowing ember sparks — fly outward then fall under gravity
    const sparkCount = 10 + Math.floor(Math.random() * 8);
    const emberColors = ['#fbbf24', '#f97316', '#ef4444', '#fef08a'];
    for (let i = 0; i < sparkCount; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 5 + Math.random() * 9;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed - 3.5, // initial upward bias
        radius: 1.5 + Math.random() * 2.5,
        color: emberColors[Math.floor(Math.random() * emberColors.length)],
        alpha: 1,
        life: 0,
        maxLife: 28 + Math.floor(Math.random() * 20),
        type: 'fire-spark'
      });
    }

    // 3. Rising grey smoke clouds that expand and drift upward
    const smokeCount = 6 + Math.floor(Math.random() * 5);
    for (let i = 0; i < smokeCount; i++) {
      const angle = (Math.random() - 0.5) * Math.PI; // mostly upward half
      const speed = 1 + Math.random() * 2.5;
      this.particles.push({
        x: x + (Math.random() - 0.5) * 20,
        y: y + (Math.random() - 0.5) * 10,
        vx: Math.cos(angle) * speed * 0.5,
        vy: -speed * 0.8 - Math.random() * 1.2, // upward drift
        radius: 14 + Math.random() * 18,
        color: '#6b7280',
        alpha: 0.65,
        life: 0,
        maxLife: 35 + Math.floor(Math.random() * 20),
        type: 'fire-smoke'
      });
    }
  }

  private spawnLeafBurst(x: number, y: number): void {
    const count = 5 + Math.floor(Math.random() * 4);
    for (let i = 0; i < count; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 1.2 + Math.random() * 2.5;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed,
        radius: 3 + Math.random() * 2.5,
        color: '#22c55e',
        alpha: 0.9,
        life: 0,
        maxLife: 15 + Math.floor(Math.random() * 10),
        type: 'grass-leaf',
        angle: Math.random() * Math.PI * 2,
        spinSpeed: (Math.random() - 0.5) * 0.15
      });
    }
  }

  private spawnPsychicVortex(x: number, y: number): void {
    const count = 3 + Math.floor(Math.random() * 3);
    for (let i = 0; i < count; i++) {
      this.particles.push({
        x, y,
        vx: (Math.random() - 0.5) * 1.5,
        vy: (Math.random() - 0.5) * 1.5,
        radius: 12 + Math.random() * 12,
        color: '#a855f7',
        alpha: 0.45,
        life: 0,
        maxLife: 30,
        type: 'psychic-vortex'
      });
    }
  }

  private spawnRockShatter(x: number, y: number): void {
    for (let i = 0; i < 7; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 2.5 + Math.random() * 4.5;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed - 1.5,
        radius: 2 + Math.random() * 3,
        color: '#b45309',
        alpha: 0.9,
        life: 0,
        maxLife: 18 + Math.floor(Math.random() * 10),
        type: 'fighting-rock',
        angle: Math.random() * Math.PI * 2,
        spinSpeed: (Math.random() - 0.5) * 0.15
      });
    }
    for (let i = 0; i < 4; i++) {
      this.particles.push({
        x, y,
        vx: (Math.random() - 0.5) * 2.5,
        vy: (Math.random() - 0.5) * 1 - 0.8,
        radius: 18 + Math.random() * 15,
        color: 'rgba(120, 53, 15, 0.25)',
        alpha: 0.35,
        life: 0,
        maxLife: 35,
        type: 'fighting-dust'
      });
    }
  }

  private spawnDarknessShroud(x: number, y: number): void {
    for (let i = 0; i < 8; i++) {
      const offsetAngle = Math.random() * Math.PI * 2;
      const dist = Math.random() * 25;
      this.particles.push({
        x: x + Math.cos(offsetAngle) * dist,
        y: y + Math.sin(offsetAngle) * dist,
        vx: (Math.random() - 0.5) * 1.2,
        vy: (Math.random() - 0.5) * 1.2,
        radius: 20 + Math.random() * 20,
        color: ['#090514', '#3b0764', '#1e1b4b'][Math.floor(Math.random() * 3)],
        alpha: 0.5,
        life: 0,
        maxLife: 35 + Math.floor(Math.random() * 15),
        type: 'darkness-shadow'
      });
    }
  }

  private spawnMetalSpark(x: number, y: number): void {
    for (let i = 0; i < 6; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 3.5 + Math.random() * 5.5;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed,
        radius: 1 + Math.random() * 1.8,
        color: '#ffffff',
        alpha: 1,
        life: 0,
        maxLife: 12 + Math.floor(Math.random() * 8),
        type: 'metal-spark'
      });
    }
  }

  private spawnFairyBurst(x: number, y: number): void {
    for (let i = 0; i < 8; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 1 + Math.random() * 2.8;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed,
        radius: 2 + Math.random() * 2.5,
        color: '#f472b6',
        alpha: 1,
        life: 0,
        maxLife: 18 + Math.floor(Math.random() * 8),
        type: 'fairy-sparkle',
        angle: Math.random() * Math.PI * 2,
        spinSpeed: (Math.random() - 0.5) * 0.1
      });
    }
  }

  private spawnSlashSpark(x: number, y: number): void {
    for (let i = 0; i < 5; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 2 + Math.random() * 3.5;
      this.particles.push({
        x, y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed,
        radius: 1 + Math.random() * 1.5,
        color: '#e2e8f0',
        alpha: 0.9,
        life: 0,
        maxLife: 12 + Math.floor(Math.random() * 8),
        type: 'slash-spark'
      });
    }
  }
}
