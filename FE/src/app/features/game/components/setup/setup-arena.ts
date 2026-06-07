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

  // Señales reactivas del estado
  readonly gameState = this.gameStateService.gameState;
  readonly setupStep = this.gameStateService.setupStep;

  // Estado del modal de Mulligan (se abre si estamos en el paso de Mulligan)
  readonly isMulliganModalOpen = computed(() => this.setupStep() === 'MULLIGAN');

  // Pokémon seleccionado para mostrar menú en mobile o por clic
  readonly selectedCardId = signal<string | null>(null);

  // Pokémon Básicos en mano para colocar en activo/banca
  readonly basicPokemonsInHand = computed(() => {
    return this.gameState().player.hand.filter(
      card => card.supertype === 'Pokémon' && card.subtypes.includes('Basic')
    );
  });

  // Otros elementos en mano (energías, supporters, items)
  readonly otherCardsInHand = computed(() => {
    return this.gameState().player.hand.filter(
      card => !(card.supertype === 'Pokémon' && card.subtypes.includes('Basic'))
    );
  });

  // Métodos de interacción
  chooseCoinResult(choice: 'HEADS' | 'TAILS'): void {
    // Simulamos un delay y mandamos el resultado al servicio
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
    // Si la mano ya es válida, pasamos al active setup
    this.gameStateService.confirmMulliganDone();
  }
}
