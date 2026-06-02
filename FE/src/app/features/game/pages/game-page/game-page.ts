import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { WebsocketService } from '../../../../core/services/websocket.service';

@Component({
  selector: 'app-game-page',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './game-page.html',
  styleUrl: './game-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class GamePage {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly wsService = inject(WebsocketService);

  // Exponemos el gameState reactivo al template
  readonly state = this.wsService.gameState;

  // Extraemos el matchId de la URL en caso de necesitarlo para la reconexión
  readonly matchIdFromUrl = this.route.snapshot.paramMap.get('matchId');

  constructor() {
    console.log(`[GamePage] Initialized with matchId: ${this.matchIdFromUrl}`);
    
    // Si entramos a la página y no hay matchId en el servicio, lo configuramos
    if (this.matchIdFromUrl && this.state().matchId !== this.matchIdFromUrl) {
      this.wsService.gameState.update(s => ({
        ...s,
        matchId: this.matchIdFromUrl,
        status: 'IN_PROGRESS'
      }));
    }
  }

  leaveGame(): void {
    this.wsService.disconnect();
    this.router.navigate(['/lobby']);
  }
}
