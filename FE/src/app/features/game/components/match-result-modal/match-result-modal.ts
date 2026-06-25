import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { GameStateService } from '../../services/game-state.service';
import { VictoryType } from '../../models/game.model';

const VICTORY_DESCRIPTIONS: Record<VictoryType, string> = {
  PRIZES: 'All Prize Cards have been taken.',
  KNOCKOUT_NO_BENCH: 'The opponent has no Pokémon left to put into play.',
  DECK_OUT: 'The opponent could not draw a card from an empty deck.',
  SUDDEN_DEATH: 'The match ended in Sudden Death.',
  SURRENDER: 'The opponent surrendered the match.'
};

@Component({
  selector: 'app-match-result-modal',
  imports: [],
  templateUrl: './match-result-modal.html',
  styleUrl: './match-result-modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class MatchResultModalComponent {
  private readonly router = inject(Router);
  private readonly gameStateService = inject(GameStateService);
  readonly gameState = this.gameStateService.gameState;

  readonly titleId = `match-result-title-${crypto.randomUUID().substring(0, 8)}`;

  readonly isOpen = computed(() => this.gameState().status === 'FINISHED');

  readonly isSuddenDeath = computed(() => this.gameState().victoryType === 'SUDDEN_DEATH');

  readonly amIWinner = computed(() => {
    const winnerId = this.gameState().winnerId;
    if (this.isSuddenDeath() || !winnerId) {
      return null;
    }
    return winnerId === this.gameState().player.id;
  });

  readonly resultDescription = computed(() => {
    const victoryType = this.gameState().victoryType;
    return victoryType ? VICTORY_DESCRIPTIONS[victoryType] : '';
  });

  goToLobby(): void {
    this.router.navigateByUrl('/lobby');
  }
}
