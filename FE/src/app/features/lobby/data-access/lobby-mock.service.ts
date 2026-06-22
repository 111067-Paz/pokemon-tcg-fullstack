import { Injectable, signal, computed, WritableSignal, inject } from '@angular/core';
import { BehaviorSubject, Observable } from 'rxjs';
import { WebsocketService } from '../../../core/services/websocket.service';
import {
  Room,
  Player,
  ConnectionState,
  ConnectionStatus
} from '../models/lobby.models';
import { LobbyTransport } from '../models/lobby.transport';

/**
 * In-memory mock implementation of LobbyTransport.
 * Simulates backend behavior for local development.
 * All state lives in memory and resets on page reload.
 *
 * TODO (Member 4): When real backend is ready, create LobbyWebSocketService
 * that implements the same LobbyTransport interface. Then swap the provider
 * in app.config.ts (or via environment flag).
 */
@Injectable({ providedIn: 'root' })
export class LobbyMockService implements LobbyTransport {
  private readonly wsService = inject(WebsocketService);

  private roomsSignal: WritableSignal<Room[]> = signal([]);
  private connectionStateSignal: WritableSignal<ConnectionState> = signal({
    status: 'disconnected'
  });

  private roomsSubject = new BehaviorSubject<Room[]>([]);
  private connectionSubject = new BehaviorSubject<ConnectionState>({
    status: 'disconnected'
  });

  readonly rooms$: Observable<Room[]> = this.roomsSubject.asObservable();
  readonly connectionState$: Observable<ConnectionState> = this.connectionSubject.asObservable();

  constructor() {
    // Seed some mock data for immediate testing
    this.seedMockData();
  }

  private seedMockData(): void {
    const mockRooms: Room[] = [
      {
        id: 'room-001',
        name: 'Casual Night',
        hostId: 'player-host-1',
        players: [
          {
            id: 'player-host-1',
            username: 'AshKetchum',
            deckId: 'deck-001',
            isReady: true,
            joinedAt: new Date()
          }
        ],
        maxPlayers: 2,
        status: 'WAITING',
        createdAt: new Date(Date.now() - 1000 * 60 * 5)
      },
      {
        id: 'room-002',
        name: 'TCG League',
        hostId: 'player-host-2',
        players: [
          {
            id: 'player-host-2',
            username: 'MistyWater',
            deckId: 'deck-002',
            isReady: false,
            joinedAt: new Date()
          },
          {
            id: 'player-003',
            username: 'BrockRock',
            deckId: 'deck-003',
            isReady: true,
            joinedAt: new Date()
          }
        ],
        maxPlayers: 4,
        status: 'WAITING',
        createdAt: new Date(Date.now() - 1000 * 60 * 12)
      }
    ];

    this.roomsSignal.set(mockRooms);
    this.roomsSubject.next(mockRooms);
  }

  private updateState(): void {
    const currentRooms = this.roomsSignal();
    this.roomsSubject.next([...currentRooms]);
    this.connectionSubject.next({ ...this.connectionStateSignal() });
  }

  async createRoom(name: string, deckId: string): Promise<Room> {
    const newRoom: Room = {
      id: `room-${Date.now()}`,
      name: name.trim(),
      hostId: `player-${Date.now()}`,
      players: [],
      maxPlayers: 2,
      status: 'WAITING',
      createdAt: new Date()
    };

    // Simulate host auto-join
    const hostPlayer: Player = {
      id: newRoom.hostId,
      username: 'You',
      deckId,
      isReady: false,
      joinedAt: new Date()
    };
    newRoom.players.push(hostPlayer);

    const updated = [...this.roomsSignal(), newRoom];
    this.roomsSignal.set(updated);

    this.connectionStateSignal.set({
      status: 'connected',
      currentRoomId: newRoom.id,
      currentPlayerId: hostPlayer.id
    });

    this.updateState();
    return newRoom;
  }

  async joinRoom(roomId: string, deckId: string): Promise<Room> {
    const rooms = this.roomsSignal();
    const roomIndex = rooms.findIndex((r: Room) => r.id === roomId);
    if (roomIndex === -1) throw new Error('Room not found');

    const room = rooms[roomIndex];
    if (room.players.length >= room.maxPlayers) throw new Error('Room is full');

    const newPlayer: Player = {
      id: `player-${Date.now()}`,
      username: 'You',
      deckId,
      isReady: false,
      joinedAt: new Date()
    };

    const updatedRoom = {
      ...room,
      players: [...room.players, newPlayer]
    };

    const updatedRooms = [...rooms];
    updatedRooms[roomIndex] = updatedRoom;
    this.roomsSignal.set(updatedRooms);

    this.connectionStateSignal.set({
      status: 'connected',
      currentRoomId: roomId,
      currentPlayerId: newPlayer.id
    });

    this.updateState();
    return updatedRoom;
  }

  async leaveRoom(roomId: string): Promise<void> {
    const rooms = this.roomsSignal();
    const roomIndex = rooms.findIndex((r: Room) => r.id === roomId);
    if (roomIndex === -1) return;

    const room = rooms[roomIndex];
    const currentPlayerId = this.connectionStateSignal().currentPlayerId;

    const filteredPlayers = room.players.filter((p: Player) => p.id !== currentPlayerId);

    if (filteredPlayers.length === 0) {
      // Remove empty room
      const updatedRooms = rooms.filter((r: Room) => r.id !== roomId);
      this.roomsSignal.set(updatedRooms);
    } else {
      const updatedRoom = { ...room, players: filteredPlayers };
      const updatedRooms = [...rooms];
      updatedRooms[roomIndex] = updatedRoom;
      this.roomsSignal.set(updatedRooms);
    }

    this.connectionStateSignal.set({ status: 'disconnected' });
    this.updateState();
  }

  async setReady(roomId: string, isReady: boolean): Promise<void> {
    const rooms = this.roomsSignal();
    const roomIndex = rooms.findIndex((r: Room) => r.id === roomId);
    if (roomIndex === -1) return;

    const room = rooms[roomIndex];
    const currentPlayerId = this.connectionStateSignal().currentPlayerId;
    if (!currentPlayerId) return;

    const updatedPlayers = room.players.map((p: Player) =>
      p.id === currentPlayerId ? { ...p, isReady } : p
    );

    // Si hay jugadores y todos están ready, iniciamos la partida en el mock
    let roomStatus = room.status;
    const allReady = updatedPlayers.length > 0 && updatedPlayers.every(p => p.isReady);
    
    if (allReady) {
      roomStatus = 'SETUP';
      
      // Simulamos la estructura rica de GameState (Punto 1) para que Tomi y Damián tengan data real
      this.wsService.gameState.set({
        matchId: roomId,
        status: 'SETUP',
        currentPlayerId: currentPlayerId, // Empieza el jugador local
        phase: 'DRAW',
        turnNumber: 1,
        winnerId: null,
        victoryType: null,
        coinFlipResult: 'HEADS',
        mulligansCount: { player: 0, opponent: 1 },
        mulliganRevealedCards: [],
        mulliganExtraDraws: 0,
        timeRemaining: 120,
        turnFlags: {
          canDrawCard: true,
          canAttachEnergy: true,
          canPlayBasicPokemon: true,
          canRetreat: false, // No se puede retirar en setup/primer turno
          canAttack: false,
          canEvolvePokemon: false,
          canPlayTrainer: true,
          canUseAbility: false,
          canEndTurn: false,
          hasDrawnCard: false,
          hasAttachedEnergy: false,
          hasRetreated: false,
          hasUsedAbility: false
        },
        player: {
          id: currentPlayerId,
          name: 'AshKetchum',
          active: {
            uuid: 'pk-active-001',
            card: { id: 'card-001', name: 'Pikachu', supertype: 'Pokémon', subtypes: ['Basic'], hp: '60', types: ['Lightning'], imageUrl: 'https://images.pokemontcg.io/xy1/42.png', imageUrlSmall: 'https://images.pokemontcg.io/xy1/42.png', imageUrlHiRes: 'https://images.pokemontcg.io/xy1/42.png' },
            damageCounters: 1,
            specialConditions: [],
            attachedEnergies: [],
            isRevealed: true
          },
          bench: [
            {
              uuid: 'pk-bench-001',
              card: { id: 'card-005', name: 'Bulbasaur', supertype: 'Pokémon', subtypes: ['Basic'], hp: '60', types: ['Grass'], imageUrl: 'https://images.pokemontcg.io/xy1/1.png', imageUrlSmall: 'https://images.pokemontcg.io/xy1/1.png', imageUrlHiRes: 'https://images.pokemontcg.io/xy1/1.png' },
              damageCounters: 0,
              specialConditions: [],
              attachedEnergies: [],
              isRevealed: true
            },
            null, null, null, null
          ],
          hand: [
            { id: 'card-002', name: 'Lightning Energy', supertype: 'Energy', subtypes: ['Basic'], imageUrl: 'https://images.pokemontcg.io/xy1/130.png', imageUrlSmall: '', imageUrlHiRes: '' },
            { id: 'card-003', name: 'Professor Sycamore', supertype: 'Trainer', subtypes: ['Supporter'], imageUrl: 'https://images.pokemontcg.io/xy1/122.png', imageUrlSmall: '', imageUrlHiRes: '' }
          ],
          prizes: [
            { isRevealed: false }, { isRevealed: false }, { isRevealed: false },
            { isRevealed: false }, { isRevealed: false }, { isRevealed: false }
          ],
          deckCount: 47,
          discardPile: []
        },
        opponent: {
          id: 'opp-misty',
          name: 'MistyWater',
          active: {
            uuid: 'pk-active-opp',
            card: { id: 'card-101', name: 'Charmander', supertype: 'Pokémon', subtypes: ['Basic'], hp: '70', types: ['Fire'], imageUrl: 'https://images.pokemontcg.io/xy1/17.png', imageUrlSmall: '', imageUrlHiRes: '' },
            damageCounters: 2,
            specialConditions: ['BURNED'],
            attachedEnergies: [
              { id: 'card-102', name: 'Fire Energy', supertype: 'Energy', subtypes: ['Basic'], imageUrl: 'https://images.pokemontcg.io/xy1/131.png', imageUrlSmall: '', imageUrlHiRes: '' }
            ],
            isRevealed: true
          },
          bench: [null, null, null, null, null],
          handCount: 0,
          prizesCount: 6,
          deckCount: 45,
          discardPile: []
        }
      });
      
      console.log(`[Lobby Mock] Match starting! Rich GameState injected into WebsocketService.`);
    }

    const updatedRoom = { ...room, players: updatedPlayers, status: roomStatus };
    const updatedRooms = [...rooms];
    updatedRooms[roomIndex] = updatedRoom;
    this.roomsSignal.set(updatedRooms);

    this.updateState();
  }

  async reconnect(roomId: string, playerId: string): Promise<Room> {
    const rooms = this.roomsSignal();
    const room = rooms.find((r: Room) => r.id === roomId);
    if (!room) throw new Error('Room not found');

    this.connectionStateSignal.set({
      status: 'connected',
      currentRoomId: roomId,
      currentPlayerId: playerId
    });

    this.updateState();
    return room;
  }

  disconnect(): void {
    this.connectionStateSignal.set({ status: 'disconnected' });
    this.updateState();
    // TODO: In real transport, close WebSocket connection cleanly here.
  }
}
