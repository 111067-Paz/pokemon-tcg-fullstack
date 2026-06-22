import { Injectable, signal } from '@angular/core';

export interface Toast {
  id: string;
  title: string;
  message: string;
  type: 'info' | 'success' | 'warning' | 'error';
  duration: number;
}

@Injectable({
  providedIn: 'root'
})
export class AlertService {
  // Signal managing a list of active floating toast notifications
  readonly toasts = signal<Toast[]>([]);

  /**
   * Spawns a floating toast notification.
   */
  showToast(message: string, title: string, type: 'info' | 'success' | 'warning' | 'error' = 'info', duration: number = 4000): void {
    const id = crypto.randomUUID();
    const newToast: Toast = { id, title, message, type, duration };

    // Append the new toast
    this.toasts.update(currentToasts => [...currentToasts, newToast]);

    // Automatically remove after the specified duration
    setTimeout(() => {
      this.removeToast(id);
    }, duration);
  }

  /**
   * Helper to show an error toast.
   */
  showError(message: string, title: string = 'ERROR'): void {
    this.showToast(message, title, 'error');
  }

  /**
   * Helper to show a warning toast.
   */
  showWarning(message: string, title: string = 'WARNING'): void {
    this.showToast(message, title, 'warning');
  }

  /**
   * Helper to show a success toast.
   */
  showSuccess(message: string, title: string = 'SUCCESS'): void {
    this.showToast(message, title, 'success');
  }

  /**
   * Helper to show an informational toast.
   */
  showInfo(message: string, title: string = 'INFORMATION'): void {
    this.showToast(message, title, 'info');
  }

  /**
   * Removes a toast from the active list.
   */
  removeToast(id: string): void {
    this.toasts.update(currentToasts => currentToasts.filter(t => t.id !== id));
  }
}
