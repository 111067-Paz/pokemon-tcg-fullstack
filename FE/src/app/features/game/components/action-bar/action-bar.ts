import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { GameStateService } from '../../services/game-state.service';
import { TurnPhase } from '../../models/game.model';

@Component({
  selector: 'app-action-bar',
  imports: [RouterLink],
  templateUrl: './action-bar.html',
  styleUrl: './action-bar.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ActionBarComponent {
  readonly gameStateService = inject(GameStateService);

  // Señales reactivas derivadas
  readonly gameState = this.gameStateService.gameState;
  readonly isMyTurn = this.gameStateService.isMyTurn;
  readonly currentPhase = this.gameStateService.currentPhase;
  readonly setupStep = this.gameStateService.setupStep;

  // Formateo del tiempo: mm:ss
  readonly formattedTime = computed(() => {
    const time = this.gameState().timeRemaining;
    const mins = Math.floor(time / 60);
    const secs = time % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  });

  // Métodos puente hacia el servicio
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

  // Métodos de prueba rápida en la barra de control (para desarrollo)
  simulateToggleTurn(): void {
    this.gameStateService.switchTurn();
  }
}
