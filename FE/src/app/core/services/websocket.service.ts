import { Injectable, signal, WritableSignal } from '@angular/core';

export type TurnPhase = 'DRAW' | 'MAIN' | 'ATTACK' | 'BETWEEN_TURNS';

export interface GameState {
  matchId: string | null;
  status: 'WAITING' | 'IN_PROGRESS' | 'FINISHED';
  currentTurnPlayerId: string | null;
  phase: TurnPhase | null;
  // TODO: Add more detailed board state properties (damage counters, active pokemon, bench, etc.) 
  // when Member 5 & 7 need them for rendering the board.
}

/**
 * Core WebSocket service to handle real-time game communication.
 * Connects to the Spring Boot /ws endpoint using SockJS/STOMP.
 */
@Injectable({ providedIn: 'root' })
export class WebsocketService {
  // Central reactive signal for the game state that will feed the board UI (Member 5 & 7)
  readonly gameState: WritableSignal<GameState> = signal({
    matchId: null,
    status: 'WAITING',
    currentTurnPlayerId: null,
    phase: null
  });

  readonly isConnected = signal(false);
  readonly isReconnecting = signal(false);

  // TODO: Add STOMP client instance
  // private stompClient: any;

  constructor() {
    // TODO: (Phase 5+) Initialize SockJS and STOMP client
    // const socket = new SockJS('/ws');
    // this.stompClient = Stomp.over(socket);
  }

  connect(): void {
    // TODO: Implement real connection with SockJS/STOMP
    // this.stompClient.connect({}, (frame: any) => {
    //   this.isConnected.set(true);
    //   this.isReconnecting.set(false);
    //   this.subscribeToGameState();
    // }, (error: any) => {
    //   this.handleDisconnect();
    // });
    
    // Mock connection
    this.isConnected.set(true);
    this.isReconnecting.set(false);
    console.log('[WebSocket Mock] Connected');
  }

  disconnect(): void {
    // TODO: Disconnect STOMP client cleanly
    // if (this.stompClient) {
    //   this.stompClient.disconnect();
    // }
    this.isConnected.set(false);
    this.isReconnecting.set(false);
    console.log('[WebSocket Mock] Disconnected');
  }

  private handleDisconnect(): void {
    this.isConnected.set(false);
    this.isReconnecting.set(true);
    
    // TODO: Implement exponential backoff for reconnection
    setTimeout(() => {
      console.log('[WebSocket Mock] Attempting to reconnect...');
      this.connect();
    }, 3000);
  }

  // private subscribeToGameState(): void {
  //   // TODO: Subscribe to the match topic based on current matchId
  //   this.stompClient.subscribe(`/topic/match/${this.gameState().matchId}`, (message: any) => {
  //     const state = JSON.parse(message.body);
  //     this.gameState.set(state);
  //   });
  // }
}
