import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { GameStateService } from '../../services/game-state.service';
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

  // Reactive state signals
  readonly gameState = this.gameStateService.gameState;
  readonly setupStep = this.gameStateService.setupStep;

  // State of the Mulligan modal (opens if we are in the Mulligan step)
  readonly isMulliganModalOpen = computed(() => this.setupStep() === 'MULLIGAN');

  // Selected Pokémon to show detail/action menu
  readonly selectedCardId = signal<string | null>(null);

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

  // Interaction methods (made no-ops as backend manages the entire setup flow)
  chooseCoinResult(choice: 'HEADS' | 'TAILS'): void {}

  drawStartingHand(forceMulligan: boolean): void {}

  toggleCardSelection(cardId: string): void {
    if (this.selectedCardId() === cardId) {
      this.selectedCardId.set(null);
    } else {
      this.selectedCardId.set(cardId);
    }
  }

  onSelectActive(card: CardDTO): void {}

  onSelectBench(card: CardDTO, index: number): void {}

  onRemoveBench(index: number): void {}

  removeActivePokemon(): void {}

  onConfirmPlacement(): void {}

  onStartGame(): void {}

  onCloseMulliganModal(): void {}

  proceedToDrawHand(): void {}
}
