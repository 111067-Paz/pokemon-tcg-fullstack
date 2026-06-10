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

  // Interaction methods
  chooseCoinResult(choice: 'HEADS' | 'TAILS'): void {
    // Send choice result to service to trigger animation
    this.gameStateService.triggerCoinFlip(choice);
  }

  drawStartingHand(forceMulligan: boolean): void {
    this.gameStateService.drawStartingHand(forceMulligan);
  }

  toggleCardSelection(cardId: string): void {
    if (this.selectedCardId() === cardId) {
      this.selectedCardId.set(null);
    } else {
      this.selectedCardId.set(cardId);
    }
  }

  onSelectActive(card: CardDTO): void {
    this.gameStateService.setPokemonActive(card.id);
    this.selectedCardId.set(null);
  }

  onSelectBench(card: CardDTO, index: number): void {
    this.gameStateService.placeOnBench(card.id, index);
    this.selectedCardId.set(null);
  }

  onRemoveBench(index: number): void {
    this.gameStateService.removeFormBench(index);
  }

  removeActivePokemon(): void {
    this.gameStateService.gameState.update(s => {
      if (s.player.active) {
        s.player.hand.push(s.player.active.card);
        s.player.active = null;
      }
      return s;
    });
  }

  onConfirmPlacement(): void {
    this.gameStateService.confirmPlacement();
  }

  onStartGame(): void {
    this.gameStateService.startMatch();
  }

  onCloseMulliganModal(): void {
    // If hand is valid, transition to active setup
    this.gameStateService.confirmMulliganDone();
  }

  proceedToDrawHand(): void {
    this.gameStateService.proceedToDrawHand();
  }
}
