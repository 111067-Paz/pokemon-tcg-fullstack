import { ChangeDetectionStrategy, Component, inject, signal, computed } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [],
  templateUrl: './login.html',
  styleUrl: './login.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LoginComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  // Signals for form state
  readonly username = signal('');
  readonly isTouched = signal(false);
  readonly isLoading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  // Computed signals for validation
  readonly isValid = computed(() => this.username().trim().length >= 3);
  readonly hasError = computed(() => this.isTouched() && !this.isValid());

  onUsernameChange(value: string): void {
    this.username.set(value);
    this.errorMessage.set(null);
  }

  onSubmit(): void {
    this.isTouched.set(true);
    if (!this.isValid()) return;

    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.authService.login(this.username()).subscribe({
      next: () => {
        this.isLoading.set(false);
        this.router.navigate(['/decks']);
      },
      error: (err) => {
        this.isLoading.set(false);
        this.errorMessage.set(err.message || 'Error de autenticación');
      }
    });
  }
}
