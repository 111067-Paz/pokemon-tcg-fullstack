import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { GameStateService } from '../../services/game-state.service';

@Component({
  selector: 'app-battle-arena',
  imports: [],
  templateUrl: './battle-arena.html',
  styleUrl: './battle-arena.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BattleArenaComponent {
  readonly gameStateService = inject(GameStateService);

  readonly gameState = this.gameStateService.gameState;
  readonly isMyTurn = this.gameStateService.isMyTurn;

  // Señales reactivas computadas para simplificar los templates
  readonly player = computed(() => this.gameState().player);
  readonly opponent = computed(() => this.gameState().opponent);

  // Banca de ambos (garantizamos 5 slots completados)
  readonly playerBench = computed(() => this.player().bench);
  readonly opponentBench = computed(() => this.opponent().bench);
}
