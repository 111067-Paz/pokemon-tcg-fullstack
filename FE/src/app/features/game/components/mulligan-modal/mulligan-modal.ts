import { ChangeDetectionStrategy, Component, ElementRef, ViewChild, computed, inject, input, output } from '@angular/core';
import { GameStateService } from '../../services/game-state.service';

@Component({
  selector: 'app-mulligan-modal',
  imports: [],
  templateUrl: './mulligan-modal.html',
  styleUrl: './mulligan-modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:keydown.escape)': 'onEscapePressed()',
    '(document:keydown.tab)': 'onTabPressed($event)'
  }
})
export class MulliganModalComponent {
  readonly isOpen = input.required<boolean>();
  readonly close = output<void>();

  readonly titleId = `mulligan-title-${crypto.randomUUID().substring(0, 8)}`;
  
  @ViewChild('modalContainer') modalContainer!: ElementRef<HTMLElement>;

  readonly gameStateService = inject(GameStateService);
  readonly gameState = this.gameStateService.gameState;

  // Determinar si yo tengo un mulligan activo (mi mano no tiene básicos)
  readonly myHandHasNoBasics = computed(() => {
    const hand = this.gameState().player.hand;
    if (hand.length === 0) return false;
    return !hand.some(card => card.supertype === 'Pokémon' && card.subtypes.includes('Basic'));
  });

  // Determinar si el oponente tiene mulligan del cual puedo robar
  readonly opponentHasMulligan = computed(() => {
    return this.gameState().mulligansCount.opponent > 0 && this.gameState().mulliganExtraDraws > 0;
  });

  drawExtraCard(): void {
    this.gameStateService.drawMulliganExtraCard();
  }

  confirmDone(): void {
    this.gameStateService.confirmMulliganDone();
    this.close.emit();
  }

  resetHand(): void {
    this.gameStateService.resetMulliganHand();
  }

  // --- ARIA y A11y (Teclado y Focus Trap) ---
  onEscapePressed(): void {
    if (this.isOpen()) {
      // En Mulligan no se debería cerrar arbitrariamente si sigue incompleto,
      // pero damos la opción si ya no hay mulligans pendientes
      if (!this.myHandHasNoBasics() && !this.opponentHasMulligan()) {
        this.close.emit();
      }
    }
  }

  onTabPressed(event: Event): void {
    const keyEvent = event as KeyboardEvent;
    if (!this.isOpen() || !this.modalContainer) return;

    const container = this.modalContainer.nativeElement;
    const focusableElements = this.getFocusableElements(container);

    if (focusableElements.length === 0) return;

    const firstElement = focusableElements[0];
    const lastElement = focusableElements[focusableElements.length - 1];

    if (keyEvent.shiftKey) {
      if (document.activeElement === firstElement) {
        keyEvent.preventDefault();
        lastElement.focus();
      }
    } else {
      if (document.activeElement === lastElement) {
        keyEvent.preventDefault();
        firstElement.focus();
      }
    }
  }

  private getFocusableElements(container: HTMLElement): HTMLElement[] {
    const selector = [
      'a[href]',
      'button:not([disabled])',
      'input:not([disabled])',
      'select:not([disabled])',
      'textarea:not([disabled])',
      '[tabindex]:not([tabindex="-1"])'
    ].join(', ');

    return Array.from(container.querySelectorAll<HTMLElement>(selector));
  }
}
