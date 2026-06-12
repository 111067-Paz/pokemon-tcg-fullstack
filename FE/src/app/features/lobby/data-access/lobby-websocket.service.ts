import { Injectable, inject, signal } from '@angular/core';
import { toObservable } from '@angular/core/rxjs-interop';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { BehaviorSubject, Observable, Subscription, interval, firstValueFrom } from 'rxjs';
import { startWith, switchMap, filter, tap } from 'rxjs/operators';
import { WebsocketService } from '../../../core/services/websocket.service';
import { AuthService } from '../../../core/services/auth.service';
import { Room, Player, ConnectionState } from '../models/lobby.models';
import { LobbyTransport } from '../models/lobby.transport';

/**
 * Real WebSocket + REST implementation of LobbyTransport.
 * Integrates with Spring Boot MatchController and GameWebSocketController.
 */
@Injectable({ providedIn: 'root' })
export class LobbyWebSocketService implements LobbyTransport {
  private readonly http = inject(HttpClient);
  private readonly wsService = inject(WebsocketService);
  private readonly authService = inject(AuthService);

  private readonly apiPrefix = '/api/matches';

  private getHeaders(): { headers: HttpHeaders } {
    let headers = new HttpHeaders({ 'Content-Type': 'application/json' });
    const currentPlayer = this.authService.currentPlayer();
    if (currentPlayer?.token) {
      headers = headers.set('Authorization', `Bearer ${currentPlayer.token}`);
    }
    return { headers };
  }

  private readonly roomsSubject = new BehaviorSubject<Room[]>([]);
  private readonly connectionSubject = new BehaviorSubject<ConnectionState>({
    status: 'disconnected'
  });

  readonly rooms$: Observable<Room[]> = this.roomsSubject.asObservable();
  readonly connectionState$: Observable<ConnectionState> = this.connectionSubject.asObservable();

  private pollingSubscription?: Subscription;
  private wsStateSubscription?: Subscription;

  constructor() {
    this.startPollingRooms();
    this.listenToWebsocketStatus();
  }

  private startPollingRooms(): void {
    // Poll rooms list every 5 seconds.
    // If the user is in a room, we also fetch the details of that specific room to keep players synced.
    this.pollingSubscription = interval(5000).pipe(
      startWith(0),
      switchMap(async () => {
        const currentRoomId = this.connectionSubject.value.currentRoomId;
        
        // 1. Fetch available matches
        let availableMatches: any[] = [];
        try {
          availableMatches = await firstValueFrom(this.http.get<any[]>(this.apiPrefix, this.getHeaders()));
        } catch (e) {
          console.error('[Lobby] Failed to fetch available rooms', e);
        }

        // 2. Fetch active match details if present
        let activeMatch: any = null;
        if (currentRoomId) {
          try {
            activeMatch = await firstValueFrom(this.http.get<any>(`${this.apiPrefix}/${currentRoomId}`, this.getHeaders()));
          } catch (e) {
            console.error('[Lobby] Failed to fetch active room details', e);
            // If the room no longer exists, leave it cleanly
            this.leaveRoom(currentRoomId);
          }
        }

        return { availableMatches, activeMatch };
      }),
      tap(result => console.log('[Lobby] Polled rooms result:', result))
    ).subscribe({
      next: (result) => {
        const rooms: Room[] = [];
        if (result.activeMatch) {
          rooms.push(this.mapMatchToRoom(result.activeMatch));
        }
        
        result.availableMatches.forEach(m => {
          if (!result.activeMatch || String(m.id) !== String(result.activeMatch.id)) {
            rooms.push(this.mapLobbyMatchToRoom(m));
          }
        });

        this.roomsSubject.next(rooms);
      },
      error: (err) => {
        console.error('[Lobby] General polling error', err);
      }
    });
  }

  private listenToWebsocketStatus(): void {
    // Listen to WebsocketService connection changes
    // If the websocket receives a GameState, we can update our connection state
    this.wsStateSubscription = toObservable(this.wsService.gameState).subscribe(state => {
      if (state && state.matchId) {
        const currentRoomId = String(state.matchId);
        const currentPlayer = this.authService.currentPlayer();
        
        // If the game has started, we want to ensure we align lobby status
        const currentRooms = this.roomsSubject.value;
        const matchIndex = currentRooms.findIndex(r => r.id === currentRoomId);
        if (matchIndex !== -1) {
          const updatedRooms = [...currentRooms];
          updatedRooms[matchIndex] = {
            ...updatedRooms[matchIndex],
            status: state.status
          };
          this.roomsSubject.next(updatedRooms);
        }

        this.connectionSubject.next({
          status: 'connected',
          currentRoomId: currentRoomId,
          currentPlayerId: currentPlayer ? String(currentPlayer.userId) : undefined
        });
      }
    });
  }

  async createRoom(name: string, deckId: string): Promise<Room> {
    const currentPlayer = this.authService.currentPlayer();
    if (!currentPlayer) throw new Error('User is not authenticated');

    if (!deckId || isNaN(Number(deckId))) {
      throw new Error('Debe seleccionar un mazo válido para crear la partida.');
    }

    const payload = { deckId: Number(deckId) };
    const serverMatch = await firstValueFrom(
      this.http.post<any>(this.apiPrefix, payload, this.getHeaders())
    );

    const room = this.mapMatchToRoom(serverMatch);
    
    // Connect to WebSocket and subscribe to this match
    this.wsService.connect();
    this.wsService.subscribeToMatch(room.id, String(currentPlayer.userId));

    // Update connection state
    this.connectionSubject.next({
      status: 'connected',
      currentRoomId: room.id,
      currentPlayerId: String(currentPlayer.userId)
    });

    // Add this room to our list
    this.roomsSubject.next([room, ...this.roomsSubject.value]);
    
    // Trigger immediate refresh to synchronize with server state
    await this.triggerImmediateRefresh();

    return room;
  }

  async joinRoom(roomId: string, deckId: string): Promise<Room> {
    const currentPlayer = this.authService.currentPlayer();
    if (!currentPlayer) throw new Error('User is not authenticated');

    if (!deckId || isNaN(Number(deckId))) {
      throw new Error('Debe seleccionar un mazo válido para unirse a la partida.');
    }

    const payload = { deckId: Number(deckId) };
    const serverMatch = await firstValueFrom(
      this.http.post<any>(`${this.apiPrefix}/${roomId}/join`, payload, this.getHeaders())
    );

    const room = this.mapMatchToRoom(serverMatch);

    // Connect to WebSocket and subscribe to this match
    this.wsService.connect();
    this.wsService.subscribeToMatch(room.id, String(currentPlayer.userId));

    this.connectionSubject.next({
      status: 'connected',
      currentRoomId: room.id,
      currentPlayerId: String(currentPlayer.userId)
    });

    // Add or update this room in our list
    this.roomsSubject.next([room, ...this.roomsSubject.value.filter(r => r.id !== room.id)]);

    // Trigger immediate refresh to synchronize with server state
    await this.triggerImmediateRefresh();

    return room;
  }

  async leaveRoom(roomId: string): Promise<void> {
    const currentRoom = this.roomsSubject.value.find(r => r.id === roomId);
    const currentPlayer = this.authService.currentPlayer();
    
    if (currentRoom && currentPlayer) {
      const isHost = currentRoom.hostId === String(currentPlayer.userId);
      const isAlone = currentRoom.players.length <= 1;
      
      if (isHost && isAlone) {
        try {
          await firstValueFrom(
            this.http.delete<void>(`${this.apiPrefix}/${roomId}`, this.getHeaders())
          );
          console.log(`[Lobby] Deleted match ${roomId} because host left alone.`);
        } catch (e) {
          console.error('[Lobby] Failed to delete match on leave', e);
        }
      }
    }

    this.wsService.disconnect();
    this.connectionSubject.next({
      status: 'disconnected'
    });

    // Trigger immediate refresh to update room list on UI
    await this.triggerImmediateRefresh();
  }

  async setReady(roomId: string, isReady: boolean): Promise<void> {
    const currentPlayer = this.authService.currentPlayer();
    if (!currentPlayer) return;

    // Call REST endpoint to toggle ready status on backend
    const url = `/api/game/${roomId}/setup/ready?playerId=${currentPlayer.userId}`;
    await firstValueFrom(this.http.post<void>(url, {}, this.getHeaders()));

    console.log(`[Lobby] Set ready = ${isReady} for player ${currentPlayer.userId} in match ${roomId}`);
  }

  async reconnect(roomId: string, playerId: string): Promise<Room> {
    // 1. Fetch current match details from REST API
    const serverMatch = await firstValueFrom(
      this.http.get<any>(`${this.apiPrefix}/${roomId}`, this.getHeaders())
    );
    const room = this.mapMatchToRoom(serverMatch);

    // 2. Connect to WebSocket
    this.wsService.connect();
    this.wsService.subscribeToMatch(roomId, playerId);

    // 3. Dispatch the reconnect frame over STOMP
    this.wsService.send(`/app/matches/${roomId}/reconnect`, {});

    this.connectionSubject.next({
      status: 'connected',
      currentRoomId: roomId,
      currentPlayerId: playerId
    });

    return room;
  }

  disconnect(): void {
    this.wsService.disconnect();
    this.connectionSubject.next({
      status: 'disconnected'
    });

    if (this.pollingSubscription) {
      this.pollingSubscription.unsubscribe();
    }
    if (this.wsStateSubscription) {
      this.wsStateSubscription.unsubscribe();
    }
  }

  private mapMatchToRoom(match: any): Room {
    const players: Player[] = [];
    if (match.player1Id) {
      players.push({
        id: String(match.player1Id),
        username: match.player1Username || `Player ${match.player1Id}`,
        deckId: String(match.deck1Id || ''),
        isReady: true, // Handled by backend match status
        joinedAt: new Date(match.createdAt)
      });
    }
    if (match.player2Id) {
      players.push({
        id: String(match.player2Id),
        username: match.player2Username || `Player ${match.player2Id}`,
        deckId: String(match.deck2Id || ''),
        isReady: true,
        joinedAt: new Date(match.updatedAt)
      });
    }

    return {
      id: String(match.id),
      name: match.player1Username ? `Match of ${match.player1Username}` : `Match #${match.id}`,
      hostId: String(match.player1Id),
      players,
      maxPlayers: 2,
      status: match.status,
      createdAt: new Date(match.createdAt)
    };
  }

  private mapLobbyMatchToRoom(lobbyMatch: any): Room {
    const hostId = lobbyMatch.player1Id ? String(lobbyMatch.player1Id) : '';
    return {
      id: String(lobbyMatch.id),
      name: `Match of ${lobbyMatch.player1Username}`,
      hostId: hostId,
      players: [
        {
          id: hostId,
          username: lobbyMatch.player1Username,
          deckId: '',
          isReady: false,
          joinedAt: new Date(lobbyMatch.createdAt)
        }
      ],
      maxPlayers: 2,
      status: 'WAITING',
      createdAt: new Date(lobbyMatch.createdAt)
    };
  }

  private async triggerImmediateRefresh(): Promise<void> {
    const currentRoomId = this.connectionSubject.value.currentRoomId;
    
    // 1. Fetch available matches
    let availableMatches: any[] = [];
    try {
      availableMatches = await firstValueFrom(this.http.get<any[]>(this.apiPrefix, this.getHeaders()));
    } catch (e) {
      console.error('[Lobby] Immediate refresh failed to fetch available rooms', e);
    }

    // 2. Fetch active match details if present
    let activeMatch: any = null;
    if (currentRoomId) {
      try {
        activeMatch = await firstValueFrom(this.http.get<any>(`${this.apiPrefix}/${currentRoomId}`, this.getHeaders()));
      } catch (e) {
        console.error('[Lobby] Immediate refresh failed to fetch active room details', e);
      }
    }

    const rooms: Room[] = [];
    if (activeMatch) {
      rooms.push(this.mapMatchToRoom(activeMatch));
    }
    
    availableMatches.forEach(m => {
      if (!activeMatch || String(m.id) !== String(activeMatch.id)) {
        rooms.push(this.mapLobbyMatchToRoom(m));
      }
    });

    this.roomsSubject.next(rooms);
    console.log('[Lobby] Immediate rooms refresh completed. Rooms count:', rooms.length);
  }
}
