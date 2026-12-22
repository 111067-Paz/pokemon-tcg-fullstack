import { ChangeDetectionStrategy, Component, inject, signal, computed } from '@angular/core';
import { Router, NavigationEnd, RouterLink, RouterLinkActive } from '@angular/router';
import { LOBBY_TRANSPORT } from '../../../features/lobby/models/lobby.transport';
import { AuthService } from '../../../core/services/auth.service';
import { ActionService } from '../../../core/services/action.service';
import { WebsocketService } from '../../../core/services/websocket.service';
import { GameStateService } from '../../../features/game/services/game-state.service';
import { TranslationService, Language } from '../../../core/services/translation.service';
import { TranslatePipe } from '../../pipes/translate.pipe';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs/operators';
import { ModalComponent } from '../modal/modal';

interface NavItem {
  label: string;
  route: string;
  ariaLabel: string;
}

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, ModalComponent, TranslatePipe],
  templateUrl: './navbar.html',
  styleUrl: './navbar.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class NavbarComponent {
  private readonly authService = inject(AuthService);
  private readonly lobbyService = inject(LOBBY_TRANSPORT);
  private readonly router = inject(Router);
  private readonly actionService = inject(ActionService);
  private readonly wsService = inject(WebsocketService);
  private readonly gameStateService = inject(GameStateService);
  private readonly translationService = inject(TranslationService);

  // Track the current URL reactively
  readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter(event => event instanceof NavigationEnd),
      map((event: any) => event.urlAfterRedirects || event.url)
    ),
    { initialValue: this.router.url }
  );

  // Check if we are inside a game route
  readonly isInGame = computed(() => {
    const url = this.currentUrl();
    return url.includes('/game/');
  });

  // Modal confirmation states
  readonly isConfirmModal1Open = signal(false);
  readonly isConfirmModal2Open = signal(false);
  readonly isLogoutConfirm1Open = signal(false);
  readonly isLogoutConfirm2Open = signal(false);
  readonly isSettingsModalOpen = signal(false);

  // Active language signals and methods
  readonly currentLang = this.translationService.currentLang;

  setLanguage(lang: Language): void {
    this.translationService.setLanguage(lang);
  }
  togglePokemonSprites(): void {
    this.gameStateService.showPokemonSprites.set(!this.gameStateService.showPokemonSprites());
  }

  showPokemonSprites(): boolean {
    return this.gameStateService.showPokemonSprites();
  }

  toggleCardlessActive(): void {
    this.gameStateService.cardlessActive.set(!this.gameStateService.cardlessActive());
  }

  cardlessActive(): boolean {
    return this.gameStateService.cardlessActive();
  }

  // Normal navigation items
  readonly navItems: NavItem[] = [
    {
      label: 'NAV.HOME',
      route: '/dashboard',
      ariaLabel: 'Go to Dashboard'
    },
    {
      label: 'NAV.POKEDEX',
      route: '/pokedex',
      ariaLabel: 'Go to Card Catalog'
    },
    {
      label: 'NAV.DECKS',
      route: '/decks',
      ariaLabel: 'Go to Deck Builder'
    },
    {
      label: 'NAV.LOBBY',
      route: '/lobby',
      ariaLabel: 'Go to Match Lobby'
    },
    {
      label: 'NAV.STATS',
      route: '/stats',
      ariaLabel: 'Go to Statistics and Leaderboard'
    }
  ];

  async onBackToLobbyClick(): Promise<void> {
    const matchId = this.extractCurrentMatchId();
    if (matchId) {
      try {
        await this.lobbyService.leaveRoom(matchId);
      } catch (err) {
        console.error('Error returning to lobby:', err);
      }
    }
    this.router.navigate(['/lobby']);
  }

  onExitClick(): void {
    if (this.isInGame()) {
      this.isConfirmModal1Open.set(true);
    } else {
      this.router.navigate(['/lobby']);
    }
  }

  isConfirmOpen(modalNumber: number): boolean {
    if (modalNumber === 1) return this.isConfirmModal1Open();
    if (modalNumber === 2) return this.isConfirmModal2Open();
    return false;
  }

  confirmExit1(): void {
    this.isConfirmModal1Open.set(false);
    this.isConfirmModal2Open.set(true);
  }

  async confirmExit2(): Promise<void> {
    this.isConfirmModal2Open.set(false);

    const matchId = this.extractCurrentMatchId();
    if (matchId) {
      // If the match has already started, notify the backend so the opponent
      // is declared the winner instead of being left waiting indefinitely.
      const gameStatus = this.gameStateService.gameState().status;
      const matchHasStarted = gameStatus !== 'WAITING' && gameStatus !== 'FINISHED';
      if (matchHasStarted && this.wsService.isConnected()) {
        this.actionService.dispatch(matchId, {
          type: 'SURRENDER',
          playerId: this.gameStateService.myPlayerId()
        });
      }

      try {
        await this.lobbyService.leaveRoom(matchId);
      } catch (err) {
        console.error('Error leaving room:', err);
      }
    }

    this.router.navigate(['/lobby']);
  }

  private extractCurrentMatchId(): string | null {
    const cleanUrl = this.currentUrl().split(/[?#]/)[0];
    const parts = cleanUrl.split('/');
    const gameIdx = parts.indexOf('game');
    return gameIdx !== -1 && gameIdx + 1 < parts.length && parts[gameIdx + 1]
      ? parts[gameIdx + 1]
      : null;
  }

  onLogoutClick(): void {
    this.isLogoutConfirm1Open.set(true);
  }

  confirmLogout1(): void {
    this.isLogoutConfirm1Open.set(false);
    this.isLogoutConfirm2Open.set(true);
  }

  confirmLogout2(): void {
    this.isLogoutConfirm2Open.set(false);
    this.authService.logout();
    this.router.navigate(['/home']);
  }
}
