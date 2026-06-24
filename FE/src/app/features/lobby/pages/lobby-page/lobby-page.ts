import { ChangeDetectionStrategy, Component, computed, effect, inject, signal } from '@angular/core';import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import {LOBBY_TRANSPORT} from '../../models/lobby.transport';
import { Room, ConnectionState } from '../../models/lobby.models';
import { DeckService, DeckSummaryDTO } from '../../../../core/services/deck.service';
import { AuthService } from '../../../../core/services/auth.service';

@Component({
  selector: 'app-lobby-page',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './lobby-page.html',
  styleUrl: './lobby-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LobbyPage {
  private readonly lobbyService = inject(LOBBY_TRANSPORT);
  private readonly router = inject(Router);
  private readonly deckService = inject(DeckService);
  private readonly authService = inject(AuthService);

  // Active player info
  readonly player = computed(() => this.authService.currentPlayer());

  // Reactive state from mock service
  rooms = signal<Room[]>([]);
  connectionState = signal<ConnectionState>({ status: 'disconnected' });
  isLoading = signal(false);
  errorMessage = signal<string | null>(null);

  // User decks list
  myDecks = signal<DeckSummaryDTO[]>([]);

  // Form models
  newRoomName = signal('');
  selectedDeckId = signal('');
  joinRoomId = signal('');

  // Current room derived
  currentRoom = computed(() => {
    const state = this.connectionState();
    if (!state.currentRoomId) return null;
    return this.rooms().find(r => r.id === state.currentRoomId) ?? null;
  });

  constructor() {
    // Subscribe once and push into signals
    this.lobbyService.rooms$.subscribe(rooms => this.rooms.set(rooms));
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
    const startedStatuses = ['ACTIVE'];
    effect(() => {
      const room = this.currentRoom();
      const allReady = room && room.players.length === 2 && room.players.every(p => p.isReady);
      if (room && (startedStatuses.includes(room.status) || allReady)) {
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

  onLogoutClick(): void {
    this.authService.logout();
    this.router.navigate(['/home']);
  }
}
