import { ChangeDetectionStrategy, Component, ElementRef, ViewChild, computed, effect, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { fromEvent } from 'rxjs';
import { filter } from 'rxjs/operators';
import { GameStateService } from '../../services/game-state.service';
import { TranslationService } from '../../../../core/services/translation.service';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-match-result-modal',
  imports: [TranslatePipe],
  templateUrl: './match-result-modal.html',
  styleUrl: './match-result-modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class MatchResultModalComponent {
  private readonly router = inject(Router);
  private readonly gameStateService = inject(GameStateService);
  private readonly translationService = inject(TranslationService);
  readonly gameState = this.gameStateService.gameState;

  readonly titleId = `match-result-title-${crypto.randomUUID().substring(0, 8)}`;
  readonly descriptionId = `match-result-description-${crypto.randomUUID().substring(0, 8)}`;

  @ViewChild('modalContainer') modalContainer?: ElementRef<HTMLElement>;
  @ViewChild('primaryActionBtn') primaryActionBtn?: ElementRef<HTMLElement>;

  readonly isOpen = computed(() => this.gameState().status === 'FINISHED');

  readonly isSuddenDeath = computed(() => this.gameState().victoryType === 'SUDDEN_DEATH');

  readonly amIWinner = computed(() => {
    const winnerId = this.gameState().winnerId;
    if (this.isSuddenDeath() || !winnerId) {
      return null;
    }
    return winnerId === this.gameState().player.id;
  });

  readonly winnerName = computed(() => {
    const state = this.gameState();
    if (!state.winnerId) return null;
    return state.winnerId === state.player.id ? state.player.name : state.opponent.name;
  });

  readonly loserName = computed(() => {
    const state = this.gameState();
    if (!state.winnerId) return null;
    return state.winnerId === state.player.id ? state.opponent.name : state.player.name;
  });

  // "X defeated Y" line, shown above the specific reason — names both players
  // regardless of who is viewing, so the result reads the same and is equally
  // clear to the winner and the loser.
  readonly matchupSummary = computed(() => {
    // Read currentLang signal to ensure reactivity
    this.translationService.currentLang();
    if (this.isSuddenDeath()) {
      return this.translationService.translate('RESULT_MODAL.TIED_MATCHUP')
        .replace('{player1}', this.gameState().player.name)
        .replace('{player2}', this.gameState().opponent.name);
    }
    const winner = this.winnerName();
    const loser = this.loserName();
    if (winner && loser) {
      return this.translationService.translate('RESULT_MODAL.DEFEATED_MATCHUP')
        .replace('{winner}', winner)
        .replace('{loser}', loser);
    }
    return '';
  });

  readonly resultDescription = computed(() => {
    // Read currentLang signal to ensure reactivity
    this.translationService.currentLang();
    const victoryType = this.gameState().victoryType;
    if (!victoryType) return '';
    if (victoryType === 'SUDDEN_DEATH') {
      return this.translationService.translate('RESULT_MODAL.DESC_SUDDEN_DEATH');
    }
    const winner = this.winnerName();
    const loser = this.loserName();
    if (!winner || !loser) return '';

    // Explicit map: backend enum value → i18n key
    const keyMap: Record<string, string> = {
      PRIZES: 'RESULT_MODAL.DESC_PRIZES',
      KNOCKOUT_NO_BENCH: 'RESULT_MODAL.DESC_NO_BENCH',
      DECK_OUT: 'RESULT_MODAL.DESC_DECK_OUT',
      SURRENDER: 'RESULT_MODAL.DESC_SURRENDER'
    };
    const key = keyMap[victoryType] ?? 'RESULT_MODAL.DESC_PRIZES';
    return this.translationService.translate(key)
      .replace('{winner}', winner)
      .replace('{loser}', loser);
  });

  constructor() {
    // Move focus into the dialog as soon as it opens, so screen-reader users
    // land on the result instead of staying on whatever was focused on the
    // board behind it (the dialog's accessible name/description are read via
    // aria-labelledby/aria-describedby). Focus goes straight to the primary
    // action (WAI-ARIA APG dialog pattern) so a keyboard/screen-reader user can
    // leave immediately with Enter; the dialog container is only a fallback in
    // case the button ref isn't available yet for some reason.
    effect(() => {
      if (!this.isOpen()) return;
      if (this.primaryActionBtn) {
        this.primaryActionBtn.nativeElement.focus();
      } else if (this.modalContainer) {
        this.modalContainer.nativeElement.focus();
      }
    });

    // Global keydown listeners for the modal: Escape closes it, Tab traps focus
    // inside it while open. takeUntilDestroyed() unsubscribes automatically when
    // this component is destroyed, so there's no listener leaking on document.
    fromEvent<KeyboardEvent>(document, 'keydown')
      .pipe(
        filter((event) => event.key === 'Escape'),
        takeUntilDestroyed()
      )
      .subscribe(() => this.onEscapePressed());

    fromEvent<KeyboardEvent>(document, 'keydown')
      .pipe(
        filter((event) => event.key === 'Tab'),
        takeUntilDestroyed()
      )
      .subscribe((event) => this.onTabPressed(event));
  }

  goToLobby(): void {
    this.router.navigateByUrl('/lobby');
  }

  onEscapePressed(): void {
    if (this.isOpen()) {
      this.goToLobby();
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
