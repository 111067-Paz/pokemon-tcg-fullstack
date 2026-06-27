import { ChangeDetectionStrategy, Component, ElementRef, ViewChild, computed, inject, input, output } from '@angular/core';
import { GameStateService } from '../../services/game-state.service';
import { ActionService } from '../../../../core/services/action.service';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';
import { TranslationService } from '../../../../core/services/translation.service';

@Component({
  selector: 'app-mulligan-modal',
  imports: [TranslatePipe],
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
  private readonly actionService = inject(ActionService);
  private readonly translationService = inject(TranslationService);
  readonly gameState = this.gameStateService.gameState;

  // Determine if I have an active mulligan (my hand contains no basic Pokémon)
  readonly myHandHasNoBasics = computed(() => {
    const hand = this.gameState().player.hand;
    if (hand.length === 0) return false;
    return !hand.some(card => card.supertype === 'Pokémon' && card.subtypes.includes('Basic'));
  });

  // Determine if the opponent has a mulligan from which I can draw compensation cards
  readonly opponentHasMulligan = computed(() => {
    return this.gameState().mulligansCount.opponent > 0 && this.gameState().mulliganExtraDraws > 0;
  });

  // Resolved compensation description with the {count} placeholder already substituted
  readonly compensationDesc = computed(() => {
    this.translationService.currentLang(); // establish reactivity
    const count = this.gameState().mulliganExtraDraws;
    return this.translationService.translate('MULLIGAN.COMPENSATION_DESC')
      .replace('{count}', String(count));
  });

  drawExtraCard(): void {
    // No-op for real backend since it handles draws automatically
  }

  confirmDone(): void {
    this.close.emit();
  }

  resetHand(): void {
    this.actionService.dispatch(this.gameState().matchId, {
      type: 'MULLIGAN_DECISION',
      needsMulligan: true
    });
  }

  // --- ARIA and A11y (Keyboard & Focus Trap) ---
  onEscapePressed(): void {
    if (this.isOpen()) {
      // In Mulligan, the modal shouldn't be closed arbitrarily if it is still incomplete,
      // but we allow closing if there are no pending mulligans left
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
