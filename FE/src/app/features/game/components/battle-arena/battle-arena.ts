import { ChangeDetectionStrategy, Component, computed, inject, signal, output, input, effect, DestroyRef } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer } from 'rxjs';
import { GameStateService } from '../../services/game-state.service';
import { PokemonState, CardDTO } from '../../models/game.model';
import { ActionService } from '../../../../core/services/action.service';
import { AlertService } from '../../../../core/services/alert.service';
import { WebsocketService } from '../../../../core/services/websocket.service';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-battle-arena',
  imports: [TranslatePipe, NgOptimizedImage],
  templateUrl: './battle-arena.html',
  styleUrl: './battle-arena.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BattleArenaComponent {
  readonly gameStateService = inject(GameStateService);
  private readonly actionService = inject(ActionService);
  private readonly alertService = inject(AlertService);
  private readonly wsService = inject(WebsocketService);
  private readonly destroyRef = inject(DestroyRef);

  readonly onAttack = output<void>();
  readonly onRetreat = output<void>();
  readonly onUseAbility = output<void>();

  readonly isLogOpen = input<boolean>(false);
  readonly isChatOpen = input<boolean>(false);
  readonly openPromotion = output<void>();

  readonly gameState = this.gameStateService.gameState;
  readonly isMyTurn = this.gameStateService.isMyTurn;
  readonly currentPhase = this.gameStateService.currentPhase;

  readonly isAbilityFabVisible = computed(() => {
    const active = this.player().active;
    if (!active?.card?.abilities?.length) return false;

    // Verificar si hay al menos una habilidad activa/opcional
    const hasOptional = active.card.abilities.some((ab: any) =>
      ab.optional === true || (ab.optional === undefined && (ab.effectText ?? ab.text ?? ab.description ?? '').toLowerCase().includes('you may'))
    );

    return this.isMyTurn() &&
           this.gameState().status === 'ACTIVE' &&
           this.currentPhase() === 'MAIN' &&
           this.gameState().turnFlags.canUseAbility &&
           hasOptional;
  });

  // Reactive computed signals to simplify templates
  readonly player = computed(() => this.gameState().player);
  readonly opponent = computed(() => this.gameState().opponent);

  readonly shouldPromptPromotion = computed(() => {
    const state = this.gameState();
    if (!state) return false;
    return state.status === 'ACTIVE' &&
           state.player &&
           state.phase !== 'DRAW' &&
           state.player.active === null &&
           state.player.bench.some(p => p !== null);
  });

  triggerPromotionOpen(): void {
    this.openPromotion.emit();
  }

  // Bench slots of both players
  readonly playerBench = computed(() => this.player().bench);
  readonly opponentBench = computed(() => this.opponent().bench);

  // Drag and Drop Reactive States
  readonly draggedCard = signal<CardDTO | null>(null);
  readonly hoveredSlotIndex = signal<number | null>(null);
  readonly isHoveredActive = signal<boolean>(false);
  readonly isHoveredBoard = signal<boolean>(false);

  // Evolution & Knockout Animation Tracking
  readonly evolvingUuids = signal<Set<string>>(new Set());
  readonly knockedOutSlots = signal<Map<string, string>>(new Map()); // slotKey -> imageUrl
  private lastSlotPokemonMap = new Map<string, any>();

  constructor() {
    effect(() => {
      const state = this.gameState();
      if (state) this.checkStateChanges(state);
    });
  }

  // Robust identity key for a card
  private cardKey(card: any): string {
    return String(card?.id || card?.imageUrl || card?.name || '');
  }

  private getSlotPokemonMap(state: any): Map<string, any> {
    const map = new Map<string, any>();
    if (!state) return map;
    const add = (k: string, p: any) => p && map.set(k, p);
    add('player-active', state.player?.active);
    state.player?.bench?.forEach((p: any, i: number) => add(`player-bench-${i}`, p));
    add('opponent-active', state.opponent?.active);
    state.opponent?.bench?.forEach((p: any, i: number) => add(`opponent-bench-${i}`, p));
    return map;
  }

  private checkStateChanges(state: any): void {
    const currentMap = this.getSlotPokemonMap(state);

    if (this.lastSlotPokemonMap.size > 0) {
      // 1. Detect Evolutions (same slot, same uuid, different card)
      currentMap.forEach((curr, key) => {
        const prev = this.lastSlotPokemonMap.get(key);
        if (prev?.uuid === curr.uuid && this.cardKey(prev.card) !== this.cardKey(curr.card)) {
          this.triggerEvolutionAnimation(curr.uuid);
        }
      });

      // 2. Detect Knockouts (pokemon was in slot but now is gone completely from board)
      this.lastSlotPokemonMap.forEach((prev, key) => {
        const curr = currentMap.get(key);
        if (prev && (!curr || curr.uuid !== prev.uuid)) {
          const stillExists = Array.from(currentMap.values()).some(p => p.uuid === prev.uuid);
          if (!stillExists && prev.card) {
            this.triggerKnockoutAnimation(key, prev.card.imageUrl);
          }
        }
      });
    }

    this.lastSlotPokemonMap = currentMap;
  }

  triggerKnockoutAnimation(slotKey: string, imageUrl: string): void {
    this.knockedOutSlots.update(map => {
      const next = new Map(map);
      next.set(slotKey, imageUrl);
      return next;
    });

    timer(900)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.knockedOutSlots.update(map => {
          const next = new Map(map);
          next.delete(slotKey);
          return next;
        });
      });
  }

  triggerEvolutionAnimation(uuid: string): void {
    this.evolvingUuids.update(set => {
      const next = new Set(set);
      next.add(uuid);
      return next;
    });

    // Clear the flag when the 1.2s animation ends. Using timer + takeUntilDestroyed
    // cancels the pending timeout if the component is destroyed mid-animation
    // (e.g. the player leaves the match), avoiding updates on a dead component.
    timer(1200)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.evolvingUuids.update(set => {
          const next = new Set(set);
          next.delete(uuid);
          return next;
        });
      });
  }


  currentHp(pokemon: PokemonState): number {
    if (!pokemon.card) {
      return 60; // Fallback for face-down cards
    }
    const maxHp = Number(pokemon.card.hp) || 0;
    return Math.max(0, maxHp - pokemon.damageCounters * 10);
  }

  hpPercent(pokemon: PokemonState): number {
    if (!pokemon.card) {
      return 100; // Fallback for face-down cards
    }
    const maxHp = Number(pokemon.card.hp) || 0;
    if (maxHp <= 0) {
      return 0;
    }
    return Math.min(100, (this.currentHp(pokemon) / maxHp) * 100);
  }

  // --- DRAG AND DROP HANDLERS ---

  onDragStart(event: DragEvent, card: CardDTO): void {
    if (!this.isMyTurn()) {
      event.preventDefault();
      return;
    }
    this.draggedCard.set(card);
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'move';
      event.dataTransfer.setData('text/plain', card.id);
    }
  }

  onDragEnd(): void {
    this.draggedCard.set(null);
    this.hoveredSlotIndex.set(null);
    this.isHoveredActive.set(false);
    this.isHoveredBoard.set(false);
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
  }

  // Active Drop Handlers
  onDragEnterActive(): void {
    const card = this.draggedCard();
    if (!card) return;
    if (card.supertype === 'Energy' || card.supertype === 'Trainer' || (card.supertype === 'Pokémon' && !card.subtypes.includes('Basic'))) {
      this.isHoveredActive.set(true);
    }
  }

  onDragLeaveActive(): void {
    this.isHoveredActive.set(false);
  }

  onDropActive(event: DragEvent): void {
    event.preventDefault();
    this.isHoveredActive.set(false);
    const card = this.draggedCard();
    if (!card || !this.isMyTurn()) return;

    const active = this.player().active;
    if (!active) {
      this.alertService.showWarning('There is no active Pokémon.', 'NO ACTIVE POKEMON');
      return;
    }

    if (card.supertype === 'Energy') {
      if (!this.gameState().turnFlags.canAttachEnergy) {
        this.alertService.showWarning('You have already attached Energy this turn.', 'ENERGY ATTACHMENT');
        return;
      }
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'ATTACH_ENERGY',
        playerId: this.player().id,
        pokemonId: active.uuid,
        energyCardId: card.id
      });
    } else if (card.supertype === 'Trainer') {
      const subtypesLower = card.subtypes.map(s => s.toLowerCase());
      if (subtypesLower.includes('pokémon tool') || subtypesLower.includes('pokemon tool')) {
        this.actionService.dispatch(this.gameState().matchId, {
          type: 'ATTACH_TOOL',
          playerId: this.player().id,
          toolCardId: card.id,
          targetPokemonId: active.uuid
        });
      } else {
        this.playTrainerCardWithTarget(card, active.uuid);
      }
    } else if (card.supertype === 'Pokémon' && !card.subtypes.includes('Basic')) {
      if (!this.gameState().turnFlags.canEvolvePokemon) {
        this.alertService.showWarning('You cannot evolve Pokémon on this turn.', 'EVOLUTION BLOCKED');
        return;
      }
      if (card.evolvesFrom && card.evolvesFrom.toLowerCase() !== active.card.name.toLowerCase()) {
        this.alertService.showWarning(`This Pokémon evolves from ${card.evolvesFrom}, not from ${active.card.name}.`, 'INVALID EVOLUTION');
        return;
      }
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'EVOLVE_POKEMON',
        playerId: this.player().id,
        pokemonInPlayId: active.uuid,
        evolutionCardId: card.id
      });
    }
  }

  // Bench Drop Handlers
  onDragEnterBench(index: number): void {
    const card = this.draggedCard();
    if (!card) return;
    const benchCard = this.playerBench()[index];

    if (!benchCard) {
      if (card.supertype === 'Pokémon' && card.subtypes.includes('Basic')) {
        this.hoveredSlotIndex.set(index);
      }
    } else {
      if (card.supertype === 'Energy' || card.supertype === 'Trainer' || (card.supertype === 'Pokémon' && !card.subtypes.includes('Basic'))) {
        this.hoveredSlotIndex.set(index);
      }
    }
  }

  onDragLeaveBench(): void {
    this.hoveredSlotIndex.set(null);
  }

  onDropBench(event: DragEvent, index: number): void {
    event.preventDefault();
    this.hoveredSlotIndex.set(null);
    const card = this.draggedCard();
    if (!card || !this.isMyTurn()) return;

    const benchCard = this.playerBench()[index];

    if (!benchCard) {
      if (card.supertype === 'Pokémon' && card.subtypes.includes('Basic')) {
        this.actionService.dispatch(this.gameState().matchId, {
          type: 'PLAY_BASIC_POKEMON',
          playerId: this.player().id,
          pokemonCardId: card.id
        });
      }
    } else {
      if (card.supertype === 'Energy') {
        if (!this.gameState().turnFlags.canAttachEnergy) {
          this.alertService.showWarning('You have already attached Energy this turn.', 'ENERGY ATTACHMENT');
          return;
        }
        this.actionService.dispatch(this.gameState().matchId, {
          type: 'ATTACH_ENERGY',
          playerId: this.player().id,
          pokemonId: benchCard.uuid,
          energyCardId: card.id
        });
      } else if (card.supertype === 'Trainer') {
        const subtypesLower = card.subtypes.map(s => s.toLowerCase());
        if (subtypesLower.includes('pokémon tool') || subtypesLower.includes('pokemon tool')) {
          this.actionService.dispatch(this.gameState().matchId, {
            type: 'ATTACH_TOOL',
            playerId: this.player().id,
            toolCardId: card.id,
            targetPokemonId: benchCard.uuid
          });
        } else {
          this.playTrainerCardWithTarget(card, benchCard.uuid);
        }
      } else if (card.supertype === 'Pokémon' && !card.subtypes.includes('Basic')) {
        if (!this.gameState().turnFlags.canEvolvePokemon) {
          this.alertService.showWarning('You cannot evolve Pokémon on this turn.', 'EVOLUTION BLOCKED');
          return;
        }
        if (card.evolvesFrom && card.evolvesFrom.toLowerCase() !== benchCard.card.name.toLowerCase()) {
          this.alertService.showWarning(`This Pokémon evolves from ${card.evolvesFrom}, not from ${benchCard.card.name}.`, 'INVALID EVOLUTION');
          return;
        }
        this.actionService.dispatch(this.gameState().matchId, {
          type: 'EVOLVE_POKEMON',
          playerId: this.player().id,
          pokemonInPlayId: benchCard.uuid,
          evolutionCardId: card.id
        });
      }
    }
  }

  // Board Drop Handlers
  onDragEnterBoard(): void {
    const card = this.draggedCard();
    if (!card) return;
    if (card.supertype === 'Trainer') {
      const subtypesLower = card.subtypes.map(s => s.toLowerCase());
      if (!subtypesLower.includes('pokémon tool') && !subtypesLower.includes('pokemon tool')) {
        this.isHoveredBoard.set(true);
      }
    }
  }

  onDragLeaveBoard(): void {
    this.isHoveredBoard.set(false);
  }

  onDropBoard(event: DragEvent): void {
    event.preventDefault();
    this.isHoveredBoard.set(false);
    const card = this.draggedCard();
    if (!card || !this.isMyTurn()) return;

    if (card.supertype === 'Trainer') {
      const subtypesLower = card.subtypes.map(s => s.toLowerCase());
      if (subtypesLower.includes('pokémon tool') || subtypesLower.includes('pokemon tool')) {
        this.alertService.showWarning('Pokémon Tool cards must be attached to a specific Pokémon.', 'TOOL TARGET REQUIRED');
        return;
      }

      if (!this.gameState().turnFlags.canPlayTrainer) {
        this.alertService.showWarning('You cannot play Trainer cards on this turn.', 'TRAINER BLOCKED');
        return;
      }

      const nameLower = card.name.toLowerCase();
      const isSelfTargetingCard = nameLower === 'potion' || nameLower === 'max elixir' ||
        nameLower === 'cassius' || nameLower === 'casio' ||
        nameLower === 'evosoda' || nameLower === 'malla evolutiva';

      if (isSelfTargetingCard) {
        this.alertService.showInfo(`Drag ${card.name} directly onto the target Pokémon.`, 'TARGET REQUIRED');
        return;
      }

      let targetId: string | undefined = undefined;
      if (nameLower === 'team flare grunt' || nameLower === 'recluta del team flare') {
        const opponentActive = this.gameState().opponent.active;
        targetId = opponentActive?.uuid;
      }
      this.executeTrainerCardPlay(card, targetId);
    }
  }

  private playTrainerCardWithTarget(card: CardDTO, targetUuid: string): void {
    if (!this.gameState().turnFlags.canPlayTrainer) {
      this.alertService.showWarning('You cannot play Trainer cards on this turn.', 'TRAINER BLOCKED');
      return;
    }
    this.executeTrainerCardPlay(card, targetUuid);
  }

  private executeTrainerCardPlay(card: CardDTO, targetId: string | undefined): void {
    const subtypesLower = card.subtypes.map(s => s.toLowerCase());
    if (subtypesLower.includes('item')) {
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'PLAY_ITEM',
        playerId: this.player().id,
        itemCardId: card.id,
        targetPokemonId: targetId
      });
    } else if (subtypesLower.includes('supporter')) {
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'PLAY_SUPPORTER',
        playerId: this.player().id,
        supporterCardId: card.id,
        targetPokemonId: targetId
      });
    } else if (subtypesLower.includes('stadium')) {
      this.actionService.dispatch(this.gameState().matchId, {
        type: 'PLAY_STADIUM',
        playerId: this.player().id,
        stadiumCardId: card.id
      });
    }
  }

  drawCard(): void {
    // Server-authoritative: dispatch only. ActionService no-ops if disconnected.
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'DRAW_CARD',
      playerId: this.player().id
    });
  }

  endTurn(): void {
    // Server-authoritative: dispatch only. ActionService no-ops if disconnected.
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'END_TURN',
      playerId: this.player().id
    });
  }

  getPokemonArtworkUrl(card: any): string | null {
    if (!card || !card.supertype) {
      return null;
    }
    const superLower = card.supertype.toLowerCase();
    if (!superLower.includes('pokemon') && !superLower.includes('pokémon')) {
      return null;
    }
    const cleanName = card.name.toLowerCase()
      .replace(/-ex$/i, '')
      .replace(/\sex$/i, '')
      .replace(/-mega$/i, '')
      .replace(/\smega$/i, '')
      .replace(/[^a-z0-9]/g, '')
      .trim();
    return `https://play.pokemonshowdown.com/sprites/dex/${cleanName}.png`;
  }

  onImageError(event: Event): void {
    const target = event.target as HTMLImageElement;
    if (target) {
      target.style.display = 'none';
    }
  }
}
