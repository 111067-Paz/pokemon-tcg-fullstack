import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  OnDestroy,
  ViewChild,
  effect,
  inject,
  input,
  output
} from '@angular/core';
import { TranslatePipe } from '../../pipes/translate.pipe';

@Component({
  selector: 'app-modal',
  standalone: true,
  imports: [TranslatePipe],
  templateUrl: './modal.html',
  styleUrl: './modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:keydown.escape)': 'onEscapePressed()',
    '(document:keydown.tab)': 'onTabPressed($event)'
  }
})
export class ModalComponent implements AfterViewInit, OnDestroy {
  // 1. Dependency Injections
  private readonly destroyRef = inject(DestroyRef);

  // 2. Signal-based inputs & outputs
  readonly isOpen = input.required<boolean>();
  readonly title = input<string>('');
  readonly close = output<void>();
  readonly closeOnBackdropClick = input<boolean>(true);
  readonly closeOnEscape = input<boolean>(true);
  readonly customClass = input<string>('');
  readonly showCloseButton = input<boolean>(true);

  // 3. Properties & State
  readonly titleId = `modal-title-${crypto.randomUUID().substring(0, 8)}`;
  private previouslyFocusedElement: HTMLElement | null = null;

  // 4. ViewChild / ViewChildren references
  @ViewChild('modalContainer') modalContainer!: ElementRef<HTMLElement>;

  // 5. Constructor
  constructor() {
    // Reactive effect: manage focus when opening/closing the modal
    effect(() => {
      const open = this.isOpen();

      if (open) {
        // Save the currently active element before moving focus to the modal
        this.previouslyFocusedElement = document.activeElement as HTMLElement;

        // Move focus to the modal after next render (allows @if to render the content)
        requestAnimationFrame(() => {
          this.focusFirstElement();
        });
      } else if (this.previouslyFocusedElement) {
        // Restore focus to the element that had it before opening
        this.previouslyFocusedElement.focus();
        this.previouslyFocusedElement = null;
      }
    });
  }

  ngAfterViewInit(): void {
    // The effect already handles the initial focus
  }

  ngOnDestroy(): void {
    // Restore focus if the component is destroyed while open
    if (this.previouslyFocusedElement) {
      this.previouslyFocusedElement.focus();
      this.previouslyFocusedElement = null;
    }
  }

  // Captures the Escape key accessibly to close the modal
  onEscapePressed(): void {
    if (this.closeOnEscape() && this.isOpen()) {
      this.close.emit();
    }
  }

  // Focus Trap: capture Tab/Shift+Tab to cycle focus inside the modal (WCAG 2.1.2)
  onTabPressed(event: Event): void {
    const keyEvent = event as KeyboardEvent;
    if (!this.isOpen() || !this.modalContainer) return;

    const container = this.modalContainer.nativeElement;
    const focusableElements = this.getFocusableElements(container);

    if (focusableElements.length === 0) return;

    const firstElement = focusableElements[0];
    const lastElement = focusableElements[focusableElements.length - 1];

    if (keyEvent.shiftKey) {
      // Shift+Tab: if we are on the first element, go to the last
      if (document.activeElement === firstElement) {
        keyEvent.preventDefault();
        lastElement.focus();
      }
    } else {
      // Tab: if we are on the last element, go to the first
      if (document.activeElement === lastElement) {
        keyEvent.preventDefault();
        firstElement.focus();
      }
    }
  }

  onBackdropClick(event: MouseEvent): void {
    if (!this.closeOnBackdropClick()) return;
    // Close only if click is on the background overlay, not on the container
    if ((event.target as HTMLElement).classList.contains('modal-backdrop')) {
      this.close.emit();
    }
  }

  /**
   * Retrieves all focusable elements inside the modal container.
   * Follows the natural DOM order (tab order).
   */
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

  /**
   * Moves focus to the first focusable element inside the modal.
   * If there are none, focuses the modal container.
   */
  private focusFirstElement(): void {
    if (!this.modalContainer) return;

    const container = this.modalContainer.nativeElement;
    const focusableElements = this.getFocusableElements(container);

    if (focusableElements.length > 0) {
      focusableElements[0].focus();
    } else {
      container.focus();
    }
  }
}
