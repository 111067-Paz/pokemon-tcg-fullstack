import { ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, QueryList, signal, ViewChild, ViewChildren } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import {LOBBY_TRANSPORT} from '../../models/lobby.transport';
import { Room, ConnectionState } from '../../models/lobby.models';
import { DeckService, DeckSummaryDTO } from '../../../../core/services/deck.service';
import { AuthService } from '../../../../core/services/auth.service';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';
import { TranslationService } from '../../../../core/services/translation.service';

@Component({
  selector: 'app-lobby-page',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe],
  templateUrl: './lobby-page.html',
  styleUrl: './lobby-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)'
  }
})
export class LobbyPage {
  private readonly lobbyService = inject(LOBBY_TRANSPORT);
  private readonly router = inject(Router);
  private readonly deckService = inject(DeckService);
  private readonly authService = inject(AuthService);
  private readonly translationService = inject(TranslationService);

  // Active player info
  readonly player = computed(() => this.authService.currentPlayer());

  // Reactive state from mock service
  rooms = signal<Room[]>([]);
  currentMatches = signal<Room[]>([]);
  connectionState = signal<ConnectionState>({ status: 'disconnected' });
  isLoading = signal(false);
  errorMessage = signal<string | null>(null);

  // User decks list
  myDecks = signal<DeckSummaryDTO[]>([]);

  // Form models
  newRoomName = signal('');
  selectedDeckId = signal('');
  joinRoomId = signal('');

  // Idempotency guard for the navigate-on-match-start effect (TECH-2: prevents
  // router.navigate from firing repeatedly across polling/WebSocket-driven reruns).
  private hasNavigatedToGame = false;

  // Custom accessible deck dropdown (WAI-ARIA Listbox Pattern)
  readonly isDeckDropdownOpen = signal<boolean>(false);
  readonly focusedDeckIndex = signal<number>(-1);
  @ViewChildren('deckOption') deckOptions!: QueryList<ElementRef<HTMLButtonElement>>;
  @ViewChild('deckTrigger') deckTrigger!: ElementRef<HTMLButtonElement>;

  readonly selectedDeck = computed(() =>
    this.myDecks().find(d => String(d.id) === this.selectedDeckId()) ?? null
  );

  // Translated connection status label (reactive to language changes)
  readonly connectionStatusLabel = computed(() => {
    this.translationService.currentLang(); // establish reactivity
    const status = this.connectionState().status;
    const keyMap: Record<string, string> = {
      connected: 'LOBBY.STATUS_CONNECTED',
      disconnected: 'LOBBY.STATUS_DISCONNECTED',
      connecting: 'LOBBY.STATUS_CONNECTING',
      reconnecting: 'LOBBY.STATUS_RECONNECTING',
      error: 'LOBBY.STATUS_ERROR'
    };
    return this.translationService.translate(keyMap[status] ?? 'LOBBY.STATUS_DISCONNECTED');
  });

  // Current room derived
  currentRoom = computed(() => {
    const state = this.connectionState();
    if (!state.currentRoomId) return null;
    return this.rooms().find(r => r.id === state.currentRoomId) ?? null;
  });

  constructor() {
    // Subscribe once and push into signals
    this.lobbyService.rooms$.subscribe(rooms => this.rooms.set(rooms));
    this.lobbyService.currentMatches$.subscribe(matches => this.currentMatches.set(matches));
    this.lobbyService.connectionState$.subscribe(state => this.connectionState.set(state));

    // Load player's decks
    const player = this.authService.currentPlayer();
    if (player) {
      this.deckService.findAllByOwner(player.userId).subscribe({
        next: (decks) => {
          this.myDecks.set(decks);
          if (decks.length > 0) {
            this.selectedDeckId.set(String(decks[0].id));
          }
        },
        error: (err) => {
          console.error('Failed to load user decks', err);
          this.errorMessage.set('Error al cargar tus mazos. Por favor, recargá.');
        }
      });
    }

    // Reactive effect: navigate to the Game Arena once the match has started.
    // The game now begins at the interactive setup stages (coin flip / mulligan / placement),
    // not directly at ACTIVE, so we redirect as soon as the room leaves the lobby phases.
    // Guarded so it fires exactly once: rooms$ updates both from polling (every 5s) and from
    // WebSocket topic pushes, so the condition can stay true across several effect reruns
    // before navigation actually unmounts this component — without the guard, router.navigate
    // gets called again on every one of those reruns (TECH-2).
    const startedStatuses = ['ACTIVE'];
    effect(() => {
      const room = this.currentRoom();
      const allReady = room && room.players.length === 2 && room.players.every(p => p.isReady);
      if (room && (startedStatuses.includes(room.status) || allReady) && !this.hasNavigatedToGame) {
        this.hasNavigatedToGame = true;
        console.log(`[Lobby Effect] Room status is ${room.status} and allReady=${allReady}. Redirecting to game for match: ${room.id}`);
        this.router.navigate(['/game', room.id]);
      }
    });
  }

  async createRoom(): Promise<void> {
    if (!this.newRoomName().trim()) return;
    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      await this.lobbyService.createRoom(this.newRoomName(), this.selectedDeckId());
      this.newRoomName.set('');
    } catch (err: any) {
      this.errorMessage.set(err.message ?? 'Failed to create room');
    } finally {
      this.isLoading.set(false);
    }
  }

  async joinRoom(roomId: string): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    try {
      await this.lobbyService.joinRoom(roomId, this.selectedDeckId());
    } catch (err: any) {
      this.errorMessage.set(err.message ?? 'Failed to join room');
    } finally {
      this.isLoading.set(false);
    }
  }

  async leaveRoom(): Promise<void> {
    const room = this.currentRoom();
    if (!room) return;

    this.isLoading.set(true);
    try {
      await this.lobbyService.leaveRoom(room.id);
    } finally {
      this.isLoading.set(false);
    }
  }

  async toggleReady(): Promise<void> {
    const room = this.currentRoom();
    if (!room) return;

    const currentPlayer = room.players.find(p => p.id === this.connectionState().currentPlayerId);
    if (!currentPlayer) return;

    this.isLoading.set(true);
    try {
      await this.lobbyService.setReady(room.id, !currentPlayer.isReady);
    } finally {
      this.isLoading.set(false);
    }
  }

  async reconnect(): Promise<void> {
    const state = this.connectionState();
    if (!state.currentRoomId || !state.currentPlayerId) return;

    this.isLoading.set(true);
    this.errorMessage.set(null);
    try {
      await this.lobbyService.reconnect(state.currentRoomId, state.currentPlayerId);
    } catch (err: any) {
      this.errorMessage.set(err.message ?? 'Reconnection failed');
    } finally {
      this.isLoading.set(false);
    }
  }

  async deleteMatch(roomId: string): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);
    try {
      await this.lobbyService.deleteMatch(roomId);
    } catch (err: any) {
      this.errorMessage.set(err.message ?? 'Failed to delete match');
    } finally {
      this.isLoading.set(false);
    }
  }

  async surrenderMatch(roomId: string): Promise<void> {
    this.isLoading.set(true);
    this.errorMessage.set(null);
    try {
      await this.lobbyService.surrenderMatch(roomId);
    } catch (err: any) {
      this.errorMessage.set(err.message ?? 'Failed to surrender match');
    } finally {
      this.isLoading.set(false);
    }
  }

  goToGame(matchId: string): void {
    this.router.navigate(['/game', matchId]);
  }

  onLogoutClick(): void {
    this.authService.logout();
    this.router.navigate(['/home']);
  }

  // --- Custom deck dropdown (WAI-ARIA Listbox Pattern) ---

  toggleDeckDropdown(): void {
    if (this.myDecks().length === 0) return;
    const wasOpen = this.isDeckDropdownOpen();
    if (wasOpen) {
      this.closeDeckDropdown();
      return;
    }
    this.isDeckDropdownOpen.set(true);
    const currentIndex = Math.max(0, this.myDecks().findIndex(d => String(d.id) === this.selectedDeckId()));
    this.focusedDeckIndex.set(currentIndex);
    requestAnimationFrame(() => this.focusDeckOption(currentIndex));
  }

  // Closes the dropdown and returns focus to the trigger button, as required by the
  // WAI-ARIA Collapsible Listbox pattern (focus must never be lost when the popup unmounts).
  closeDeckDropdown(): void {
    const wasOpen = this.isDeckDropdownOpen();
    this.isDeckDropdownOpen.set(false);
    this.focusedDeckIndex.set(-1);
    if (wasOpen) {
      this.deckTrigger?.nativeElement.focus();
    }
  }

  selectDeck(deckId: string): void {
    this.selectedDeckId.set(deckId);
    this.closeDeckDropdown();
  }

  isDeckSelected(deck: DeckSummaryDTO): boolean {
    return this.selectedDeckId() === String(deck.id);
  }

  // Selection-follows-focus model (WAI-ARIA APG default for single-select listboxes):
  // every arrow/Home/End move updates the real selection immediately, matching how a
  // native <select> behaves. The dropdown stays open so the user keeps browsing; Enter/
  // Space (native button activation) or a click just closes it on the already-applied value.
  onDeckKeydown(event: KeyboardEvent): void {
    const totalOptions = this.myDecks().length;
    if (totalOptions === 0) return;

    switch (event.key) {
      case 'ArrowDown': {
        event.preventDefault();
        const nextIndex = (this.focusedDeckIndex() + 1) % totalOptions;
        this.previewSelectDeck(nextIndex);
        break;
      }
      case 'ArrowUp': {
        event.preventDefault();
        const prevIndex = (this.focusedDeckIndex() - 1 + totalOptions) % totalOptions;
        this.previewSelectDeck(prevIndex);
        break;
      }
      case 'Home':
        event.preventDefault();
        this.previewSelectDeck(0);
        break;
      case 'End':
        event.preventDefault();
        this.previewSelectDeck(totalOptions - 1);
        break;
      case 'Escape':
        event.preventDefault();
        this.closeDeckDropdown();
        break;
    }
  }

  private previewSelectDeck(index: number): void {
    const deck = this.myDecks()[index];
    if (!deck) return;
    this.focusedDeckIndex.set(index);
    this.selectedDeckId.set(String(deck.id));
    this.focusDeckOption(index);
  }

  // Closes the floating deck menu if the user clicks anywhere else in the document.
  // Does NOT steal focus back to the trigger here: the user's click already moved
  // focus/intent elsewhere, so forcing it back would fight the browser's own behavior.
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (!target.closest('.custom-select-container')) {
      this.isDeckDropdownOpen.set(false);
      this.focusedDeckIndex.set(-1);
    }
  }

  private focusDeckOption(index: number): void {
    const options = this.deckOptions?.toArray();
    if (options && options[index]) {
      options[index].nativeElement.focus();
    }
  }
}
