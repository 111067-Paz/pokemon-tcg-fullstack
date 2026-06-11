import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { GameStateService } from '../../services/game-state.service';
import { TurnPhase } from '../../models/game.model';

@Component({
  selector: 'app-action-bar',
  imports: [],
  templateUrl: './action-bar.html',
  styleUrl: './action-bar.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ActionBarComponent {
  private readonly router = inject(Router);
  readonly gameStateService = inject(GameStateService);

  // Derived reactive signals
  readonly gameState = this.gameStateService.gameState;
  readonly isMyTurn = this.gameStateService.isMyTurn;
  readonly currentPhase = this.gameStateService.currentPhase;
  readonly setupStep = this.gameStateService.setupStep;

  // Time formatting: mm:ss
  readonly formattedTime = computed(() => {
    const time = this.gameState().timeRemaining;
    const mins = Math.floor(time / 60);
    const secs = time % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  });

  // Bridge methods delegating to GameStateService
  drawCard(): void {
    this.gameStateService.executeDrawCard();
  }

  attachEnergy(): void {
    this.gameStateService.executeAttachEnergy();
  }

  retreat(): void {
    this.gameStateService.executeRetreat();
  }

  attack(): void {
    this.gameStateService.executeAttack();
  }

  nextPhase(): void {
    this.gameStateService.nextPhase();
  }

  endTurn(): void {
    this.gameStateService.switchTurn();
  }

  // Developer quick testing simulation methods
  simulateToggleTurn(): void {
    this.gameStateService.switchTurn();
  }

  leaveGame(): void {
    this.router.navigate(['/lobby']);
  }
}
