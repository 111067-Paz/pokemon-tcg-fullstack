import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { GameStateService } from '../../services/game-state.service';
import { ActionBarComponent } from '../../components/action-bar/action-bar';
import { SetupArenaComponent } from '../../components/setup/setup-arena';
import { BattleArenaComponent } from '../../components/battle-arena/battle-arena';

@Component({
  selector: 'app-board-page',
  imports: [
    ActionBarComponent,
    SetupArenaComponent,
    BattleArenaComponent
  ],
  templateUrl: './board-page.html',
  styleUrl: './board-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BoardPage {
  readonly gameStateService = inject(GameStateService);
  
  // Reactive signals derived from global game state
  readonly gameState = this.gameStateService.gameState;
  readonly matchStatus = this.gameStateService.matchStatus;

  // State of the independent floating overlay panels
  readonly isLogOpen = signal(false);
  readonly isChatOpen = signal(false);

  toggleLog(): void {
    this.isLogOpen.update(v => !v);
  }

  toggleChat(): void {
    this.isChatOpen.update(v => !v);
  }
}
