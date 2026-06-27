import { Injectable, inject, signal } from '@angular/core';
import { toObservable } from '@angular/core/rxjs-interop';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { BehaviorSubject, Observable, Subscription, interval, firstValueFrom } from 'rxjs';
import { startWith, switchMap, tap } from 'rxjs/operators';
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
  private readonly currentMatchesSubject = new BehaviorSubject<Room[]>([]);
  private readonly connectionSubject = new BehaviorSubject<ConnectionState>({
    status: 'disconnected'
  });

  readonly rooms$: Observable<Room[]> = this.roomsSubject.asObservable();
  readonly currentMatches$: Observable<Room[]> = this.currentMatchesSubject.asObservable();
  readonly connectionState$: Observable<ConnectionState> = this.connectionSubject.asObservable();


  private pollingSubscription?: Subscription;
  private lobbyTopicSubscription?: any;

  constructor() {
    this.startPollingRooms();
  }

  private startPollingRooms(): void {
    // Poll rooms list every 5 seconds as a fallback for missed events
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

        // 2. Fetch active match details if in a room
        let activeMatch: any = null;
        if (currentRoomId) {
          try {
            activeMatch = await firstValueFrom(this.http.get<any>(`${this.apiPrefix}/${currentRoomId}`, this.getHeaders()));
          } catch (e) {
            console.error('[Lobby] Failed to fetch active room details', e);
            this.leaveRoom(currentRoomId);
          }
        }

        // 3. Fetch current matches for user
        let currentMatches: any[] = [];
        try {
          currentMatches = await firstValueFrom(this.http.get<any[]>(`${this.apiPrefix}/current`, this.getHeaders()));
        } catch (e) {
          console.error('[Lobby] Failed to fetch current matches', e);
        }

        return { availableMatches, activeMatch, currentMatches };
      }),
      tap(result => console.log('[Lobby] Polled rooms result:', result))
    ).subscribe({
      next: (result) => {
        this.currentMatchesSubject.next(result.currentMatches ? result.currentMatches.map(m => this.mapMatchToRoom(m)) : []);

        if (result.activeMatch && result.activeMatch.status === 'FINISHED') {
          console.log(`[Lobby] Active match ${result.activeMatch.id} is FINISHED. Clearing currentRoomId.`);
          if (this.lobbyTopicSubscription) {
            this.lobbyTopicSubscription.unsubscribe();
            this.lobbyTopicSubscription = undefined;
          }
          this.wsService.disconnect();
          this.connectionSubject.next({ status: 'disconnected' });
          this.roomsSubject.next(result.availableMatches.map(m => this.mapLobbyMatchToRoom(m)));
          return;
        }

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


  /**
   * Subscribes to the public match topic to receive real-time lobby events
   * (PLAYER_JOINED, PLAYER_READY). This ensures the lobby updates instantly
   * without waiting for the polling interval.
   */
  private subscribeToLobbyTopic(matchId: string): void {
    // Unsubscribe from any previous lobby topic subscription
    if (this.lobbyTopicSubscription) {
      this.lobbyTopicSubscription.unsubscribe();
      this.lobbyTopicSubscription = undefined;
    }

    if (!this.wsService.isConnected()) {
      // Retry once connected — the WS service will call subscribeToMatch which triggers onConnect
      console.log('[Lobby] WS not yet connected; lobby topic will be subscribed after connection');
      return;
    }

    this.lobbyTopicSubscription = this.wsService.subscribeToTopic(
      `/topic/matches/${matchId}`,
      (event: any) => {
        console.log('[Lobby] Public topic event:', event);
        this.handleLobbyEvent(matchId, event);
      }
    );
  }

  /**
   * Handles incoming real-time lobby events from the backend.
   */
  private handleLobbyEvent(matchId: string, event: any): void {
    if (!event || !event.type) return;

    const currentRooms = this.roomsSubject.value;
    const roomIndex = currentRooms.findIndex(r => r.id === matchId);

    if (event.type === 'PLAYER_JOINED') {
      // Player 2 joined — add them to the room and update status
      if (roomIndex !== -1) {
        const updatedRooms = [...currentRooms];
        const updatedRoom = { ...updatedRooms[roomIndex] };

        // Add player 2 if not already there
        const player2Exists = updatedRoom.players.some(p => String(p.id) === String(event.player2Id));
        if (!player2Exists && event.player2Username) {
          updatedRoom.players = [
            ...updatedRoom.players,
            {
              id: String(event.player2Id),
              username: event.player2Username,
              deckId: '',
              isReady: false,
              joinedAt: new Date()
            }
          ];
        }
        updatedRoom.status = event.status ?? 'SETUP';
        updatedRooms[roomIndex] = updatedRoom;
        this.roomsSubject.next(updatedRooms);
      } else {
        // Room not in list yet — trigger refresh
        this.triggerImmediateRefresh();
      }
    }

    if (event.type === 'PLAYER_READY') {
      // Update ready status for each player in the room
      if (roomIndex !== -1) {
        const updatedRooms = [...currentRooms];
        const updatedRoom = { ...updatedRooms[roomIndex] };

        // Fetch current user to determine which player is which
        const currentPlayer = this.authService.currentPlayer();
        const currentRoomId = this.connectionSubject.value.currentRoomId;
        const currentPlayerId = this.connectionSubject.value.currentPlayerId;

        updatedRoom.players = updatedRoom.players.map((p, idx) => ({
          ...p,
          isReady: idx === 0 ? event.player1Ready : event.player2Ready
        }));
        updatedRooms[roomIndex] = updatedRoom;
        this.roomsSubject.next(updatedRooms);
      }
    }

    if (event.type === 'GAME_STARTED' || (event.status === 'ACTIVE')) {
      // Update room status to ACTIVE — the lobby redirect effect will trigger navigation
      if (roomIndex !== -1) {
        const updatedRooms = [...currentRooms];
        updatedRooms[roomIndex] = { ...updatedRooms[roomIndex], status: 'ACTIVE' };
        this.roomsSubject.next(updatedRooms);
      }
    }
  }

  async createRoom(name: string, deckId: string): Promise<Room> {
    const currentPlayer = this.authService.currentPlayer();
    if (!currentPlayer) throw new Error('User is not authenticated');

    if (!deckId || isNaN(Number(deckId))) {
      throw new Error('Debe seleccionar un mazo válido para crear la partida.');
    }

    const payload = { deckId: Number(deckId), name: name };
    const serverMatch = await firstValueFrom(
      this.http.post<any>(this.apiPrefix, payload, this.getHeaders())
    );

    const room = this.mapMatchToRoom(serverMatch);

    // Connect WebSocket and subscribe to the match for game actions
    this.wsService.connect();
    this.wsService.subscribeToMatch(room.id, String(currentPlayer.userId));

    // Update connection state immediately — not 'disconnected'
    this.connectionSubject.next({
      status: 'connected',
      currentRoomId: room.id,
      currentPlayerId: String(currentPlayer.userId)
    });

    // Subscribe to the public lobby topic for real-time PLAYER_JOINED events
    // Small delay to ensure WS is connected before subscribing
    setTimeout(() => this.subscribeToLobbyTopic(room.id), 500);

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

    // Connect WebSocket and subscribe to the match
    this.wsService.connect();
    this.wsService.subscribeToMatch(room.id, String(currentPlayer.userId));

    // Update connection state immediately
    this.connectionSubject.next({
      status: 'connected',
      currentRoomId: room.id,
      currentPlayerId: String(currentPlayer.userId)
    });

    // Subscribe to lobby topic for real-time ready events
    setTimeout(() => this.subscribeToLobbyTopic(room.id), 500);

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

    if (this.lobbyTopicSubscription) {
      this.lobbyTopicSubscription.unsubscribe();
      this.lobbyTopicSubscription = undefined;
    }

    this.wsService.disconnect();
    this.connectionSubject.next({
      status: 'disconnected'
    });

    await this.triggerImmediateRefresh();
  }

  async deleteMatch(roomId: string): Promise<void> {
    const currentPlayer = this.authService.currentPlayer();
    if (!currentPlayer) return;

    try {
      await firstValueFrom(
        this.http.delete<void>(`${this.apiPrefix}/${roomId}?userId=${currentPlayer.userId}`, this.getHeaders())
      );
      console.log(`[Lobby] Deleted match ${roomId}`);
      
      // Refresh matches list immediately
      await this.triggerImmediateRefresh();
    } catch (e) {
      console.error('[Lobby] Failed to delete match', e);
      throw e;
    }
  }

  async surrenderMatch(roomId: string): Promise<void> {
    const currentPlayer = this.authService.currentPlayer();
    if (!currentPlayer) return;

    try {
      await firstValueFrom(
        this.http.post<void>(`${this.apiPrefix}/${roomId}/surrender?userId=${currentPlayer.userId}`, {}, this.getHeaders())
      );
      console.log(`[Lobby] Surrendered match ${roomId}`);
      
      // Refresh matches list immediately
      await this.triggerImmediateRefresh();
    } catch (e) {
      console.error('[Lobby] Failed to surrender match', e);
      throw e;
    }
  }

  async setReady(roomId: string, isReady: boolean): Promise<void> {
    // POST to the backend which uses the JWT token to identify the player
    const url = `/api/game/${roomId}/setup/ready`;
    await firstValueFrom(this.http.post<void>(url, {}, this.getHeaders()));
    console.log(`[Lobby] Set ready for room ${roomId}`);
  }

  async reconnect(roomId: string, playerId: string): Promise<Room> {
    const serverMatch = await firstValueFrom(
      this.http.get<any>(`${this.apiPrefix}/${roomId}`, this.getHeaders())
    );
    const room = this.mapMatchToRoom(serverMatch);

    this.wsService.connect();
    this.wsService.subscribeToMatch(roomId, playerId);
    this.wsService.send(`/app/matches/${roomId}/reconnect`, {});

    this.connectionSubject.next({
      status: 'connected',
      currentRoomId: roomId,
      currentPlayerId: playerId
    });

    setTimeout(() => this.subscribeToLobbyTopic(roomId), 500);

    return room;
  }

  disconnect(): void {
    if (this.lobbyTopicSubscription) {
      this.lobbyTopicSubscription.unsubscribe();
      this.lobbyTopicSubscription = undefined;
    }
    this.wsService.disconnect();
    this.connectionSubject.next({
      status: 'disconnected'
    });
    if (this.pollingSubscription) {
      this.pollingSubscription.unsubscribe();
    }
  }

  private mapMatchToRoom(match: any): Room {
    const players: Player[] = [];
    if (match.player1Id) {
      players.push({
        id: String(match.player1Id),
        username: match.player1Username || `Player ${match.player1Id}`,
        deckId: String(match.deck1Id || ''),
        isReady: match.player1Ready ?? false,
        joinedAt: new Date(match.createdAt)
      });
    }
    if (match.player2Id) {
      players.push({
        id: String(match.player2Id),
        username: match.player2Username || `Player ${match.player2Id}`,
        deckId: String(match.deck2Id || ''),
        isReady: match.player2Ready ?? false,
        joinedAt: new Date(match.updatedAt)
      });
    }

    return {
      id: String(match.id),
      name: match.name || (match.player1Username ? `Match of ${match.player1Username}` : `Match #${match.id}`),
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
      name: lobbyMatch.name || `Match of ${lobbyMatch.player1Username}`,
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

    let availableMatches: any[] = [];
    try {
      availableMatches = await firstValueFrom(this.http.get<any[]>(this.apiPrefix, this.getHeaders()));
    } catch (e) {
      console.error('[Lobby] Immediate refresh failed to fetch available rooms', e);
    }

    let activeMatch: any = null;
    if (currentRoomId) {
      try {
        activeMatch = await firstValueFrom(this.http.get<any>(`${this.apiPrefix}/${currentRoomId}`, this.getHeaders()));
      } catch (e) {
        console.error('[Lobby] Immediate refresh failed to fetch active room details', e);
      }
    }

    let currentMatches: any[] = [];
    try {
      currentMatches = await firstValueFrom(this.http.get<any[]>(`${this.apiPrefix}/current`, this.getHeaders()));
    } catch (e) {
      console.error('[Lobby] Immediate refresh failed to fetch current matches', e);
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
    this.currentMatchesSubject.next(currentMatches.map(m => this.mapMatchToRoom(m)));
    console.log('[Lobby] Immediate rooms refresh completed. Rooms count:', rooms.length);
  }

}
