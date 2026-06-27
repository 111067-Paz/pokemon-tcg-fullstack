import { ChangeDetectionStrategy, Component, inject, computed, signal } from '@angular/core';
import { Router, NavigationEnd } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { LOBBY_TRANSPORT } from '../../../features/lobby/models/lobby.transport';
import { AvatarService } from '../../../core/services/avatar.service';
import { ModalComponent } from '../modal/modal';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs/operators';
import { TranslationService } from '../../../core/services/translation.service';
import { TranslatePipe } from '../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-header',
  standalone: true,
  imports: [ModalComponent, TranslatePipe],
  templateUrl: './header.html',
  styleUrl: './header.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class HeaderComponent {
  private readonly authService = inject(AuthService);
  private readonly lobbyService = inject(LOBBY_TRANSPORT);
  private readonly router = inject(Router);
  private readonly avatarService = inject(AvatarService);
  private readonly translationService = inject(TranslationService);

  // Track current user
  readonly currentPlayer = this.authService.currentPlayer;

  // Track selected avatar path reactively
  readonly selectedAvatar = this.avatarService.selectedAvatar;
  readonly avatars = this.avatarService.avatars;

  // Modal open state
  readonly isAvatarModalOpen = signal(false);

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

  // Computed page title based on active URL
  readonly pageTitle = computed(() => {
    // Read currentLang signal to ensure reactivity
    this.translationService.currentLang();
    const url = this.currentUrl();
    if (url.includes('/dashboard')) return this.translationService.translate('NAV.HOME');
    if (url.includes('/pokedex')) return this.translationService.translate('NAV.POKEDEX');
    if (url.includes('/decks/')) return this.translationService.translate('NAV.DECK_BUILDER');
    if (url.includes('/decks')) return this.translationService.translate('NAV.DECKS');
    if (url.includes('/lobby')) return this.translationService.translate('NAV.LOBBY');
    return this.translationService.translate('NAV.TRAINER_STATION');
  });

  // Computed aesthetic rank badge based on userId or fixed value
  readonly trainerRank = computed(() => {
    // Read currentLang signal to ensure reactivity
    this.translationService.currentLang();
    const user = this.currentPlayer();
    if (!user) return this.translationService.translate('NAV.BEGINNER_TRAINER');
    // Deterministic rank based on username length or ID to look rich
    const score = (user.userId + user.username.length) % 3;
    if (score === 0) return this.translationService.translate('NAV.ELITE_TRAINER');
    if (score === 1) return this.translationService.translate('NAV.MASTER_TRAINER');
    return this.translationService.translate('NAV.GYM_CHALLENGER');
  });

  openAvatarModal(): void {
    this.isAvatarModalOpen.set(true);
  }

  closeAvatarModal(): void {
    this.isAvatarModalOpen.set(false);
  }

  selectAvatar(path: string): void {
    this.avatarService.setAvatar(path);
    this.closeAvatarModal();
  }
}
