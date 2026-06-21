import {
  ChangeDetectionStrategy, ChangeDetectorRef, Component,
  DestroyRef, inject, OnInit, signal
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

import { NgClass } from '@angular/common';
import { ModalComponent } from '../../../../shared/components/modal/modal';

@Component({
  selector: 'app-board-page',
  imports: [
    ActionBarComponent,
    SetupArenaComponent,
    BattleArenaComponent,
    CoinFlipComponent,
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

        // Subscribe to public match topic for events (like INVALID_ACTION)
        const publicTopicSub = this.wsService.subscribeToTopic(`/topic/matches/${matchId}`, (event: any) => {
          if (event && event.type === 'INVALID_ACTION' && String(event.playerId) === playerId) {
            this.alertService.showError(event.message, 'INVALID ACTION');
          }
        });
        this.destroyRef.onDestroy(() => {
          publicTopicSub.unsubscribe();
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
        const isFirstTurnOfGame = bs.firstTurnOfGame ?? bs.isFirstTurnOfGame ?? bs.is_first_turn_of_game ?? false;

        updated.turnFlags = {
          canDrawCard: bs.turnPhase === 'DRAW' && !hasDrawn,
          canPlayBasicPokemon: bs.turnPhase === 'MAIN',
          canEvolvePokemon: bs.turnPhase === 'MAIN' && !isFirstTurnOfGame,
          canAttachEnergy: bs.turnPhase === 'MAIN' && !hasAttachedEnergy,
          canPlayTrainer: bs.turnPhase === 'MAIN',
          canRetreat: bs.turnPhase === 'MAIN' && !hasRetreated,
          canUseAbility: bs.turnPhase === 'MAIN',
          canAttack: (bs.turnPhase === 'MAIN' || bs.turnPhase === 'ATTACK') && !hasAttacked,
          canEndTurn: bs.turnPhase === 'MAIN' || bs.turnPhase === 'ATTACK',
          hasDrawnCard: hasDrawn,
          hasAttachedEnergy: hasAttachedEnergy,
          hasRetreated: hasRetreated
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
}
