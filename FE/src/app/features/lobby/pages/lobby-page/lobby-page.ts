import { ChangeDetectionStrategy, Component, computed, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { LobbyMockService } from '../../data-access/lobby-mock.service';
import { Room, ConnectionState } from '../../models/lobby.models';

@Component({
  selector: 'app-lobby-page',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './lobby-page.html',
  styleUrl: './lobby-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LobbyPage {
  private readonly lobbyService = inject(LobbyMockService);
  private readonly router = inject(Router);

  // Reactive state from mock service
  rooms = signal<Room[]>([]);
  connectionState = signal<ConnectionState>({ status: 'disconnected' });
  isLoading = signal(false);
  errorMessage = signal<string | null>(null);

  // Form models
  newRoomName = signal('');
  selectedDeckId = signal('deck-001'); // TODO: Replace with real deck selector from Member 2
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

    // Reactive effect: Navigate to the Game Arena when the room status matches gameplay
    effect(() => {
      const room = this.currentRoom();
      if (room && (room.status === 'starting' || room.status === 'in-progress')) {
        console.log(`[Lobby Effect] Room status is starting/in-progress. Redirecting to game for match: ${room.id}`);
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
}
