import { ChangeDetectionStrategy, Component, ElementRef, ViewChild, computed, effect, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { fromEvent } from 'rxjs';
import { filter } from 'rxjs/operators';
import { GameStateService } from '../../services/game-state.service';
import { VictoryType } from '../../models/game.model';

// Reason sentences are perspective-independent: they always name the winner and
// the loser explicitly, instead of assuming "you"/"the opponent" — the same
// VictoryType is shown to both players, so a one-sided phrasing ("the opponent
// couldn't draw") reads as wrong/confusing to the player it actually happened to.
const VICTORY_DESCRIPTIONS: Record<VictoryType, (winner: string, loser: string) => string> = {
  PRIZES: (winner) => `${winner} took all the Prize cards.`,
  KNOCKOUT_NO_BENCH: (winner, loser) => `${loser} had no Pokémon left to put into play, so ${winner} wins.`,
  DECK_OUT: (winner, loser) => `${loser} couldn't draw a card because their deck ran out, so ${winner} wins.`,
  SUDDEN_DEATH: () => 'Both players met a win condition on the same turn — the match ends in Sudden Death.',
  SURRENDER: (winner, loser) => `${loser} surrendered the match, so ${winner} wins.`
};

@Component({
  selector: 'app-match-result-modal',
  imports: [],
  templateUrl: './match-result-modal.html',
  styleUrl: './match-result-modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class MatchResultModalComponent {
  private readonly router = inject(Router);
  private readonly gameStateService = inject(GameStateService);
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
    if (this.isSuddenDeath()) {
      return `${this.gameState().player.name} and ${this.gameState().opponent.name} tied.`;
    }
    const winner = this.winnerName();
    const loser = this.loserName();
    return winner && loser ? `${winner} defeated ${loser}` : '';
  });

  readonly resultDescription = computed(() => {
    const victoryType = this.gameState().victoryType;
    if (!victoryType) return '';
    if (victoryType === 'SUDDEN_DEATH') {
      return VICTORY_DESCRIPTIONS.SUDDEN_DEATH('', '');
    }
    const winner = this.winnerName();
    const loser = this.loserName();
    if (!winner || !loser) return '';
    return VICTORY_DESCRIPTIONS[victoryType](winner, loser);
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
