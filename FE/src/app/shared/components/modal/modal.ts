import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  HostListener,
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
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ModalComponent implements AfterViewInit, OnDestroy {
  // Inputs basados en Signals
  readonly isOpen = input.required<boolean>();
  readonly title = input<string>('');

  // Output basado en Signals
  readonly close = output<void>();

  // ID único para vinculación de accesibilidad aria-labelledby
  readonly titleId = `modal-title-${crypto.randomUUID().substring(0, 8)}`;

  // Referencia al contenedor del modal para focus trap
  @ViewChild('modalContainer') modalContainer!: ElementRef<HTMLElement>;

  private readonly destroyRef = inject(DestroyRef);

  // Elemento que tenía el foco antes de abrir el modal (para restaurar al cerrar)
  private previouslyFocusedElement: HTMLElement | null = null;

  constructor() {
    // Efecto reactivo: gestionar foco al abrir/cerrar el modal
    effect(() => {
      const open = this.isOpen();

      if (open) {
        // Guardar el elemento activo actual antes de mover el foco al modal
        this.previouslyFocusedElement = document.activeElement as HTMLElement;

        // Mover el foco al modal después del siguiente render (permite que @if renderice el contenido)
        requestAnimationFrame(() => {
          this.focusFirstElement();
        });
      } else if (this.previouslyFocusedElement) {
        // Restaurar el foco al elemento que lo tenía antes de abrir
        this.previouslyFocusedElement.focus();
        this.previouslyFocusedElement = null;
      }
    });
  }

  ngAfterViewInit(): void {
    // El efecto ya maneja el foco inicial
  }

  ngOnDestroy(): void {
    // Restaurar foco si el componente se destruye mientras está abierto
    if (this.previouslyFocusedElement) {
      this.previouslyFocusedElement.focus();
      this.previouslyFocusedElement = null;
    }
  }

  // Capturar tecla Escape de forma accesible para cerrar el modal
  @HostListener('document:keydown.escape')
  onEscapePressed(): void {
    if (this.isOpen()) {
      this.close.emit();
    }
  }

  // Focus Trap: capturar Tab/Shift+Tab para ciclar dentro del modal (WCAG 2.1.2)
  @HostListener('document:keydown.tab', ['$event'])
  onTabPressed(event: Event): void {
    const keyEvent = event as KeyboardEvent;
    if (!this.isOpen() || !this.modalContainer) return;

    const container = this.modalContainer.nativeElement;
    const focusableElements = this.getFocusableElements(container);

    if (focusableElements.length === 0) return;

    const firstElement = focusableElements[0];
    const lastElement = focusableElements[focusableElements.length - 1];

    if (keyEvent.shiftKey) {
      // Shift+Tab: si estamos en el primer elemento, ir al último
      if (document.activeElement === firstElement) {
        keyEvent.preventDefault();
        lastElement.focus();
      }
    } else {
      // Tab: si estamos en el último elemento, ir al primero
      if (document.activeElement === lastElement) {
        keyEvent.preventDefault();
        firstElement.focus();
      }
    }
  }

  onBackdropClick(event: MouseEvent): void {
    // Cerrar solo si hace clic en el overlay de fondo, no en el contenedor
    if ((event.target as HTMLElement).classList.contains('modal-backdrop')) {
      this.close.emit();
    }
  }

  /**
   * Obtiene todos los elementos focusables dentro del contenedor del modal.
   * Sigue el orden natural del DOM (tab order).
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
   * Mueve el foco al primer elemento focusable dentro del modal.
   * Si no hay ninguno, enfoca el contenedor del modal.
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
