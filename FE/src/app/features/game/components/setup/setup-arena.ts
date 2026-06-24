import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { GameStateService } from '../../services/game-state.service';
import { ActionService } from '../../../../core/services/action.service';
import { AlertService } from '../../../../core/services/alert.service';
import { CoinFlipComponent } from '../coin-flip/coin-flip';
import { MulliganModalComponent } from '../mulligan-modal/mulligan-modal';
import { CardDTO } from '../../models/game.model';

@Component({
  selector: 'app-setup-arena',
  imports: [
    CoinFlipComponent,
    MulliganModalComponent
  ],
  templateUrl: './setup-arena.html',
  styleUrl: './setup-arena.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class SetupArenaComponent {
  readonly gameStateService = inject(GameStateService);
  private readonly actionService = inject(ActionService);
  private readonly alertService = inject(AlertService);

  // Reactive state signals
  readonly gameState = this.gameStateService.gameState;
  readonly setupStep = this.gameStateService.setupStep;

  // State of the Mulligan modal (opens if we are in the Mulligan step)
  readonly isMulliganModalOpen = computed(() => this.setupStep() === 'MULLIGAN');

  // True once the backend has registered this player's Active Pokémon, i.e. the player
  // already confirmed their placement and is waiting for the opponent to finish theirs.
  readonly hasPlaced = computed(() => this.gameState().player.active !== null);

  // Selected Pokémon to show detail/action menu (hover/click in the hand pool)
  readonly selectedCardId = signal<string | null>(null);

  // Local interactive placement selection, keyed by card instance id.
  // The backend keeps player.active/bench empty until SETUP_PLACEMENT is dispatched,
  // so the placement board is driven by these local signals.
  readonly selectedActiveCardId = signal<string | null>(null);
  readonly selectedBenchCardIds = signal<string[]>([]);

  // Basic Pokémon in hand available to place Active/Bench
  readonly basicPokemonsInHand = computed(() => {
    return this.gameState().player.hand.filter(
      card => card.supertype === 'Pokémon' && card.subtypes.includes('Basic')
    );
  });

  // Other items in hand (Energy, Supporter, Item)
  readonly otherCardsInHand = computed(() => {
    return this.gameState().player.hand.filter(
      card => !(card.supertype === 'Pokémon' && card.subtypes.includes('Basic'))
    );
  });

  // The card currently chosen as Active (resolved from the hand)
  readonly selectedActiveCard = computed<CardDTO | null>(() => {
    const id = this.selectedActiveCardId();
    if (!id) return null;
    return this.gameState().player.hand.find(c => c.id === id) ?? null;
  });

  // The 5 bench slots (selected cards padded with nulls)
  readonly selectedBenchCards = computed<(CardDTO | null)[]>(() => {
    const hand = this.gameState().player.hand;
    const slots: (CardDTO | null)[] = this.selectedBenchCardIds().map(id => hand.find(c => c.id === id) ?? null);
    while (slots.length < 5) {
      slots.push(null);
    }
    return slots;
  });

  // Basics still available to place (not already chosen as Active or on the Bench)
  readonly placeableBasics = computed<CardDTO[]>(() => {
    const used = new Set<string>(this.selectedBenchCardIds());
    const activeId = this.selectedActiveCardId();
    if (activeId) used.add(activeId);
    return this.basicPokemonsInHand().filter(c => !used.has(c.id));
  });

  readonly benchIsFull = computed(() => this.selectedBenchCardIds().length >= 5);

  toggleCardSelection(cardId: string): void {
    if (this.selectedCardId() === cardId) {
      this.selectedCardId.set(null);
    } else {
      this.selectedCardId.set(cardId);
    }
  }

  onSelectActive(card: CardDTO): void {
    // If it was on the bench, free that slot first
    this.selectedBenchCardIds.update(ids => ids.filter(id => id !== card.id));
    this.selectedActiveCardId.set(card.id);
  }

  onSelectBench(card: CardDTO): void {
    if (this.benchIsFull()) {
      this.alertService.showWarning('The Bench is full (maximum 5 Pokémon).', 'BENCH FULL');
      return;
    }
    if (this.selectedActiveCardId() === card.id) {
      this.selectedActiveCardId.set(null);
    }
    this.selectedBenchCardIds.update(ids => ids.includes(card.id) ? ids : [...ids, card.id]);
  }

  onRemoveBench(index: number): void {
    this.selectedBenchCardIds.update(ids => ids.filter((_, i) => i !== index));
  }

  removeActivePokemon(): void {
    this.selectedActiveCardId.set(null);
  }

  onConfirmPlacement(): void {
    const activeId = this.selectedActiveCardId();
    if (!activeId) {
      this.alertService.showWarning('You must choose an Active Pokémon.', 'ACTIVE REQUIRED');
      return;
    }
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'SETUP_PLACEMENT',
      playerId: this.gameState().player.id,
      activeCardId: activeId,
      benchCardIds: this.selectedBenchCardIds()
    });
  }

  // No-ops kept for the (currently auto-resolved) coin flip / mulligan steps —
  // those stages are driven entirely by the backend status.
  chooseCoinResult(choice: 'HEADS' | 'TAILS'): void {}
  drawStartingHand(forceMulligan: boolean): void {}
  onCloseMulliganModal(): void {}
  proceedToDrawHand(): void {}
  onStartGame(): void {}
}
