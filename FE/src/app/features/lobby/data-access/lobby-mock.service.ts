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
        status: 'waiting',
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
        status: 'waiting',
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
      status: 'waiting',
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
      roomStatus = 'in-progress';
      
      // Simulamos la estructura rica de GameState (Punto 1) para que Tomi y Damián tengan data real
      this.wsService.gameState.set({
        matchId: roomId,
        status: 'IN_PROGRESS',
        currentTurnPlayerId: currentPlayerId, // Empieza el jugador local
        phase: 'SETUP',
        turnNumber: 1,
        winnerPlayerId: null,
        logs: [
          '🎲 Coin flip: Head! AshKetchum goes first.',
          '🔄 Mulligan Phase: Both players drew initial 7 cards.',
          '⚡ Pikachu has been selected as Active Pokemon by AshKetchum.',
          '🔥 Charmander has been selected as Active Pokemon by MistyWater.'
        ],
        turnFlags: {
          canDrawCard: true,
          canAttachEnergy: true,
          canPlayBasicPokemon: true,
          canRetreat: false, // No se puede retirar en setup/primer turno
          canAttack: false,
          canEvolve: false,
          canPlayTrainer: true
        },
        players: [
          // Jugador Local (Tú)
          {
            playerId: currentPlayerId,
            username: 'AshKetchum',
            isReady: true,
            mulligans: 0,
            deckCount: 47,
            hand: [
              { id: 'card-002', name: 'Lightning Energy', supertype: 'ENERGY', imageUrl: 'https://images.pokemontcg.io/xy1/130.png' },
              { id: 'card-003', name: 'Professor Sycamore', supertype: 'TRAINER', imageUrl: 'https://images.pokemontcg.io/xy1/122.png' },
              { id: 'card-004', name: 'Ultra Ball', supertype: 'TRAINER', imageUrl: 'https://images.pokemontcg.io/xy1/119.png' }
            ],
            active: {
              id: 'pk-active-001',
              card: { id: 'card-001', name: 'Pikachu', supertype: 'POKEMON', hp: 60, stage: 'BASIC', retreatCost: 1, imageUrl: 'https://images.pokemontcg.io/xy1/42.png' },
              damageCounters: 1, // 10 de daño
              specialConditions: [],
              attachedEnergy: []
            },
            bench: [
              {
                id: 'pk-bench-001',
                card: { id: 'card-005', name: 'Bulbasaur', supertype: 'POKEMON', hp: 60, stage: 'BASIC', retreatCost: 1, imageUrl: 'https://images.pokemontcg.io/xy1/1.png' },
                damageCounters: 0,
                specialConditions: [],
                attachedEnergy: []
              },
              null, // Slot libre en banca
              null, // Slot libre en banca
              null, // Slot libre en banca
              null  // Slot libre en banca
            ],
            prizes: [
              { id: 'prz-1', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'prz-2', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'prz-3', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'prz-4', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'prz-5', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'prz-6', name: 'Mystery Card', supertype: 'ENERGY' }
            ],
            discardPile: []
          },
          // Oponente
          {
            playerId: 'opp-misty',
            username: 'MistyWater',
            isReady: true,
            mulligans: 1,
            deckCount: 45,
            hand: [], // Oculto
            active: {
              id: 'pk-active-opp',
              card: { id: 'card-101', name: 'Charmander', supertype: 'POKEMON', hp: 70, stage: 'BASIC', retreatCost: 1, imageUrl: 'https://images.pokemontcg.io/xy1/17.png' },
              damageCounters: 2, // 20 de daño
              specialConditions: ['BURNED'], // Quemado
              attachedEnergy: [
                { id: 'card-102', name: 'Fire Energy', supertype: 'ENERGY', imageUrl: 'https://images.pokemontcg.io/xy1/131.png' }
              ]
            },
            bench: [
              null, null, null, null, null // Banca oponente libre
            ],
            prizes: [
              { id: 'opp-prz-1', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'opp-prz-2', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'opp-prz-3', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'opp-prz-4', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'opp-prz-5', name: 'Mystery Card', supertype: 'ENERGY' },
              { id: 'opp-prz-6', name: 'Mystery Card', supertype: 'ENERGY' }
            ],
            discardPile: []
          }
        ]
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
