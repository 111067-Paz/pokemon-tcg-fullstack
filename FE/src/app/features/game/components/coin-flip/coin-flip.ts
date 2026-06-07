import { ChangeDetectionStrategy, Component, effect, input, signal } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';

@Component({
  selector: 'app-coin-flip',
  imports: [NgOptimizedImage],
  templateUrl: './coin-flip.html',
  styleUrl: './coin-flip.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CoinFlipComponent {
  // Input que recibe el resultado del sorteo del WebSocket o Mock
  readonly result = input<'HEADS' | 'TAILS' | null>(null);

  // Estados reactivos locales para controlar la clase CSS y visualización
  readonly isFlipping = signal(false);
  readonly currentFace = signal<'HEADS' | 'TAILS' | 'NONE'>('NONE');
  readonly animationClass = signal('');

  constructor() {
    // Efecto reactivo para disparar la animación de volteo cuando cambia el resultado
    effect(() => {
      const res = this.result();
      if (!res) {
        // Reset
        this.isFlipping.set(false);
        this.currentFace.set('NONE');
        this.animationClass.set('');
        return;
      }

      this.isFlipping.set(true);
      this.currentFace.set(res);

      // Gatillar animación agregando clase correspondiente
      if (res === 'HEADS') {
        this.animationClass.set('animate-flip-heads');
      } else {
        this.animationClass.set('animate-flip-tails');
      }

      // Finalizar la cinemática tras 2.5 segundos (duración de la animación en CSS)
      setTimeout(() => {
        this.isFlipping.set(false);
      }, 2500);
    });
  }
}
