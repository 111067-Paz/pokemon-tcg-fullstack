import { ChangeDetectionStrategy, Component, inject, signal, Input } from '@angular/core';
import { Router } from '@angular/router';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { AuthService } from '../../../../core/services/auth.service';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, TranslatePipe],
  templateUrl: './login.html',
  styleUrl: './login.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LoginComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  @Input() embedded = false;

  private readonly _isLoginMode = signal(true);
  readonly isLoginMode = this._isLoginMode.asReadonly();

  // Reactive Form Definition
  readonly authForm: FormGroup = this.fb.group({
    username: [{ value: '', disabled: true }, [
      Validators.required,
      Validators.minLength(3),
      Validators.maxLength(20)
    ]],
    email: ['', [
      Validators.required,
      Validators.pattern(/^[a-zA-Z0-9_+&*-]+(?:\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,7}$/)
    ]],
    password: ['', [
      Validators.required,
      Validators.minLength(5)
    ]]
  });

  @Input('isLoginMode') set setLoginMode(val: boolean) {
    this._isLoginMode.set(val);
    this.updateUsernameControlState(val);
  }

  readonly isLoading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  private updateUsernameControlState(isLogin: boolean): void {
    const usernameControl = this.authForm.get('username');
    if (!usernameControl) return;

    if (isLogin) {
      usernameControl.disable();
    } else {
      usernameControl.enable();
    }
  }

  toggleMode(): void {
    this._isLoginMode.update(mode => !mode);
    this.errorMessage.set(null);
    this.authForm.reset();
    this.updateUsernameControlState(this.isLoginMode());
  }

  onSubmit(): void {
    this.authForm.markAllAsTouched();
    if (this.authForm.invalid) return;

    this.isLoading.set(true);
    this.errorMessage.set(null);

    // getRawValue gets values even from disabled controls (e.g. username in login)
    const { username, email, password } = this.authForm.getRawValue();

    const action$ = this.isLoginMode()
      ? this.authService.login(email, password)
      : this.authService.register(username, email, password);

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
