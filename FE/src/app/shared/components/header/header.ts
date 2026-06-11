import { ChangeDetectionStrategy, Component, inject, computed } from '@angular/core';
import { Router, NavigationEnd } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { LobbyMockService } from '../../../features/lobby/data-access/lobby-mock.service';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs/operators';

@Component({
  selector: 'app-header',
  standalone: true,
  templateUrl: './header.html',
  styleUrl: './header.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class HeaderComponent {
  private readonly authService = inject(AuthService);
  private readonly lobbyService = inject(LobbyMockService);
  private readonly router = inject(Router);

  // Track current user
  readonly currentPlayer = this.authService.currentPlayer;

  // Track server connection state
  readonly connectionState = toSignal(
    this.lobbyService.connectionState$,
    { initialValue: { status: 'disconnected' as const } }
  );

  // Track current URL reactively
  readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter(event => event instanceof NavigationEnd),
      map((event: any) => event.urlAfterRedirects || event.url)
    ),
    { initialValue: this.router.url }
  );

  // Computed page title in English based on active URL
  readonly pageTitle = computed(() => {
    const url = this.currentUrl();
    if (url.includes('/dashboard')) return 'Dashboard';
    if (url.includes('/pokedex')) return 'Pokédex';
    if (url.includes('/decks/')) return 'Deck Builder';
    if (url.includes('/decks')) return 'Decks';
    if (url.includes('/lobby')) return 'Lobby';
    return 'Trainer Station';
  });

  // Computed aesthetic rank badge based on userId or fixed value
  readonly trainerRank = computed(() => {
    const user = this.currentPlayer();
    if (!user) return 'Beginner Trainer';
    // Deterministic rank based on username length or ID to look rich
    const score = (user.userId + user.username.length) % 3;
    if (score === 0) return 'Elite Trainer';
    if (score === 1) return 'Master Trainer';
    return 'Gym Challenger';
  });
}
