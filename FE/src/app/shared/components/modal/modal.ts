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

@Component({
  selector: 'app-modal',
  standalone: true,
  templateUrl: './modal.html',
  styleUrl: './modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:keydown.escape)': 'onEscapePressed()',
    '(document:keydown.tab)': 'onTabPressed($event)'
  }
})
export class ModalComponent implements AfterViewInit, OnDestroy {
  // Inputs based on Signals
  readonly isOpen = input.required<boolean>();
  readonly title = input<string>('');

  // Output based on Signals
  readonly close = output<void>();

  // Unique ID for aria-labelledby accessibility binding
  readonly titleId = `modal-title-${crypto.randomUUID().substring(0, 8)}`;

  // Reference to the modal container for focus trap
  @ViewChild('modalContainer') modalContainer!: ElementRef<HTMLElement>;

  private readonly destroyRef = inject(DestroyRef);

  // Element that had focus before opening the modal (to restore upon closing)
  private previouslyFocusedElement: HTMLElement | null = null;

  constructor() {
    // Reactive effect: manage focus when opening/closing the modal
    effect(() => {
      const open = this.isOpen();

      if (open) {
        // Save the currently active element before moving focus to the modal
        this.previouslyFocusedElement = document.activeElement as HTMLElement;

        // Move focus to the modal after the next render (allows @if to render the content)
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
    // Focus initialization is already handled by the effect
  }

  ngOnDestroy(): void {
    // Restore focus if the component is destroyed while open
    if (this.previouslyFocusedElement) {
      this.previouslyFocusedElement.focus();
      this.previouslyFocusedElement = null;
    }
  }

  // Captures Escape key in an accessible way to close the modal
  onEscapePressed(): void {
    if (this.isOpen()) {
      this.close.emit();
    }
  }

  // Focus Trap: capture Tab/Shift+Tab to cycle focus within the modal (WCAG 2.1.2)
  onTabPressed(event: Event): void {
    const keyEvent = event as KeyboardEvent;
    if (!this.isOpen() || !this.modalContainer) return;

    const container = this.modalContainer.nativeElement;
    const focusableElements = this.getFocusableElements(container);

    if (focusableElements.length === 0) return;

    const firstElement = focusableElements[0];
    const lastElement = focusableElements[focusableElements.length - 1];

    if (keyEvent.shiftKey) {
      // Shift+Tab: if active element is the first element, wrap focus to the last element
      if (document.activeElement === firstElement) {
        keyEvent.preventDefault();
        lastElement.focus();
      }
    } else {
      // Tab: if active element is the last element, wrap focus to the first element
      if (document.activeElement === lastElement) {
        keyEvent.preventDefault();
        firstElement.focus();
      }
    }
  }

  onBackdropClick(event: MouseEvent): void {
    // Close only when clicking the backdrop overlay, not the modal content container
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
   * If there are none, moves focus to the modal container itself.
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
