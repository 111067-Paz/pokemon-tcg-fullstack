import { ChangeDetectionStrategy, Component, inject, computed } from '@angular/core';
import { Router, NavigationEnd, RouterOutlet } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs/operators';
import { AuthService } from './core/services/auth.service';
import { NavbarComponent } from './shared/components/navbar/navbar';
import { HeaderComponent } from './shared/components/header/header';
import { AlertModalComponent } from './shared/components/alert-modal/alert-modal';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, NavbarComponent, HeaderComponent, AlertModalComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class App {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  // Track current URL
  private readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter(event => event instanceof NavigationEnd),
      map((event: any) => event.urlAfterRedirects || event.url)
    ),
    { initialValue: this.router.url }
  );

  // Check if we are inside an active game route
  readonly isInGame = computed(() => {
    const url = this.currentUrl();
    return url.includes('/game/');
  });

  // Show navbar if authenticated and not on /home or /login
  readonly showNavbar = computed(() => {
    const isAuth = this.authService.currentPlayer() !== null;
    const url = this.currentUrl();

    if (!isAuth) return false;

    const isHome = url.includes('/home');
    const isLogin = url.includes('/login');

    return !isHome && !isLogin;
  });
}
