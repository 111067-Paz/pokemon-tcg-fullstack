import { ChangeDetectionStrategy, Component, effect, input, output, signal } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-coin-flip',
  imports: [NgOptimizedImage, TranslatePipe],
  templateUrl: './coin-flip.html',
  styleUrl: './coin-flip.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CoinFlipComponent {
  // Input that receives the flip result from the WebSocket or Mock
  readonly result = input<'HEADS' | 'TAILS' | null>(null);

  // Input that determines if the local player starts first
  readonly startsFirst = input<boolean>(false);

  // Output event emitted when the user clicks the continue button
  readonly continue = output<void>();

  // Local reactive states to control CSS classes and display
  readonly isFlipping = signal(false);
  readonly currentFace = signal<'HEADS' | 'TAILS' | 'NONE'>('NONE');
  readonly animationClass = signal('');

  constructor() {
    // Reactive effect to trigger the flip animation when the result changes
    effect(() => {
      const res = this.result();
      if (!res) {
        // Reset state
        this.isFlipping.set(false);
        this.currentFace.set('NONE');
        this.animationClass.set('');
        return;
      }

      this.isFlipping.set(true);
      this.currentFace.set(res);

      // Trigger animation by adding the corresponding CSS class
      if (res === 'HEADS') {
        this.animationClass.set('animate-flip-heads');
      } else {
        this.animationClass.set('animate-flip-tails');
      }

      // Complete the flip animation after 2.5 seconds (duration defined in CSS)
      setTimeout(() => {
        this.isFlipping.set(false);
      }, 2500);
    });
  }
}
