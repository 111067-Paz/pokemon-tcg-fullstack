import { ChangeDetectionStrategy, Component, HostListener, input, output } from '@angular/core';

@Component({
  selector: 'app-modal',
  standalone: true,
  templateUrl: './modal.html',
  styleUrl: './modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ModalComponent {
  // Inputs basados en Signals
  readonly isOpen = input.required<boolean>();
  readonly title = input<string>('');
  
  // Output basado en Signals
  readonly close = output<void>();

  // ID único para vinculación de accesibilidad aria-labelledby
  readonly titleId = `modal-title-${Math.random().toString(36).substring(2, 9)}`;

  // Capturar tecla Escape de forma accesible para cerrar el modal
  @HostListener('document:keydown.escape')
  onEscapePressed(): void {
    if (this.isOpen()) {
      this.close.emit();
    }
  }

  onBackdropClick(event: MouseEvent): void {
    // Cerrar solo si hace clic en el overlay de fondo, no en el contenedor
    if ((event.target as HTMLElement).classList.contains('modal-backdrop')) {
      this.close.emit();
    }
  }
}
