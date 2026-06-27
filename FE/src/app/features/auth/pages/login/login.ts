import { ChangeDetectionStrategy, Component, inject, signal, computed, Input } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [TranslatePipe],
  templateUrl: './login.html',
  styleUrl: './login.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LoginComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  @Input() embedded = false;

  private readonly _isLoginMode = signal(true);
  readonly isLoginMode = this._isLoginMode.asReadonly();

  @Input('isLoginMode') set setLoginMode(val: boolean) {
    this._isLoginMode.set(val);
  }

  // Signals for form state
  readonly email = signal('');
  readonly password = signal('');
  readonly username = signal('');

  readonly isTouched = signal(false);
  readonly isLoading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  // Computed signals for validation
  readonly isEmailValid = computed(() => {
    const emailVal = this.email().trim();
    return emailVal.length >= 5 && emailVal.includes('@');
  });

  readonly isPasswordValid = computed(() => {
    return this.password().length >= 4;
  });

  readonly isUsernameValid = computed(() => {
    return this.username().trim().length >= 3;
  });

  readonly isValid = computed(() => {
    if (this.isLoginMode()) {
      return this.isEmailValid() && this.isPasswordValid();
    } else {
      return this.isUsernameValid() && this.isEmailValid() && this.isPasswordValid();
    }
  });

  readonly hasError = computed(() => this.isTouched() && !this.isValid());

  onEmailChange(value: string): void {
    this.email.set(value);
    this.errorMessage.set(null);
  }

  onPasswordChange(value: string): void {
    this.password.set(value);
    this.errorMessage.set(null);
  }

  onUsernameChange(value: string): void {
    this.username.set(value);
    this.errorMessage.set(null);
  }

  toggleMode(): void {
    this._isLoginMode.update(mode => !mode);
    this.isTouched.set(false);
    this.errorMessage.set(null);
  }

  onSubmit(): void {
    this.isTouched.set(true);
    if (!this.isValid()) return;

    this.isLoading.set(true);
    this.errorMessage.set(null);

    const action$ = this.isLoginMode()
      ? this.authService.login(this.email(), this.password())
      : this.authService.register(this.username(), this.email(), this.password());

    action$.subscribe({
      next: () => {
        this.isLoading.set(false);
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.isLoading.set(false);
        this.errorMessage.set(err.message || 'Error de autenticación');
      }
    });
  }
}
