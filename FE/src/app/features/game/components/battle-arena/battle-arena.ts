import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { GameStateService } from '../../services/game-state.service';
import { PokemonState } from '../../models/game.model';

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

  // Reactive computed signals to simplify templates
  readonly player = computed(() => this.gameState().player);
  readonly opponent = computed(() => this.gameState().opponent);

  // Bench slots of both players
  readonly playerBench = computed(() => this.player().bench);
  readonly opponentBench = computed(() => this.opponent().bench);

  currentHp(pokemon: PokemonState): number {
    const maxHp = Number(pokemon.card.hp) || 0;
    return Math.max(0, maxHp - pokemon.damageCounters * 10);
  }

  hpPercent(pokemon: PokemonState): number {
    const maxHp = Number(pokemon.card.hp) || 0;
    if (maxHp <= 0) {
      return 0;
    }
    return Math.min(100, (this.currentHp(pokemon) / maxHp) * 100);
  }
}
