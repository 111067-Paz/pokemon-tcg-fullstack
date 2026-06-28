import { ChangeDetectionStrategy, Component, inject, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AlertService, Toast } from '../../../core/services/alert.service';
import { TranslatePipe } from '../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-alert-modal',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  templateUrl: './alert-modal.html',
  styleUrl: './alert-modal.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AlertModalComponent {
  readonly alertService = inject(AlertService);

  // Compute the list of active toasts from the reactive signal
  readonly toasts = computed(() => this.alertService.toasts());

  /**
   * Action handler when the user dismisses a toast manually.
   */
  dismissToast(id: string): void {
    this.alertService.removeToast(id);
  }
}
