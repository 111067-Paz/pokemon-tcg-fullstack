import { Injectable, inject, signal, WritableSignal } from '@angular/core';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { GameState } from '../../features/game/models/game.model';
import { AuthService } from './auth.service';

/**
 * Core WebSocket service to handle real-time game communication.
 * Connects to the Spring Boot /ws endpoint using SockJS/STOMP.
 */
@Injectable({ providedIn: 'root' })
export class WebsocketService {
  private readonly authService = inject(AuthService);

  // Central reactive signal for the game state that will feed the board UI (Member 5 & 7)
  readonly gameState: WritableSignal<GameState | null> = signal(null);

  readonly isConnected = signal(false);
  readonly isReconnecting = signal(false);

  private client?: Client;
  private currentSubscriptionPublic?: any;
  private currentSubscriptionPrivate?: any;
  private activeMatchId?: string;
  private activePlayerId?: string;

  connect(): void {
    if (this.client?.active) {
      return;
    }

    const token = this.authService.currentPlayer()?.token;

    this.client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      debug: (msg: string) => console.log('[STOMP Debug]', msg),
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000
    });

    this.client.onConnect = (frame) => {
      console.log('[WebSocket] Connected to STOMP broker:', frame);
      this.isConnected.set(true);
      this.isReconnecting.set(false);

      if (this.activeMatchId && this.activePlayerId) {
        this.subscribeToMatchChannels(this.activeMatchId, this.activePlayerId);
      }
    };

    this.client.onDisconnect = () => {
      console.log('[WebSocket] Disconnected from STOMP broker');
      this.isConnected.set(false);
    };

    this.client.onStompError = (frame) => {
      console.error('[WebSocket] STOMP Protocol Error:', frame);
      this.isConnected.set(false);
    };

    this.client.onWebSocketClose = () => {
      console.log('[WebSocket] Underlying TCP Connection closed');
      this.isConnected.set(false);
    };

    this.client.activate();
  }

  disconnect(): void {
    this.unsubscribe();
    if (this.client) {
      this.client.deactivate();
      this.client = undefined;
    }
    this.isConnected.set(false);
    this.isReconnecting.set(false);
  }

  subscribeToMatch(matchId: string, playerId: string): void {
    this.activeMatchId = matchId;
    this.activePlayerId = playerId;

    if (this.isConnected() && this.client) {
      this.subscribeToMatchChannels(matchId, playerId);
    }
  }

  private subscribeToMatchChannels(matchId: string, playerId: string): void {
    this.unsubscribe();

    if (!this.client) return;

    // 1. Subscribe to public events (logs, animations)
    this.currentSubscriptionPublic = this.client.subscribe(
      `/topic/matches/${matchId}`,
      (message) => {
        try {
          const event = JSON.parse(message.body);
          console.log('[WebSocket Public Event]', event);
        } catch (e) {
          console.error('Failed to parse public match event', e);
        }
      }
    );

    // 2. Subscribe to private secure views (GameState)
    this.currentSubscriptionPrivate = this.client.subscribe(
      `/queue/matches/${matchId}/players/${playerId}`,
      (message) => {
        try {
          const state = JSON.parse(message.body) as GameState;
          console.log('[WebSocket Private GameState]', state);
          this.gameState.set(state);
        } catch (e) {
          console.error('Failed to parse private game state DTO', e);
        }
      }
    );

    console.log(`[WebSocket] Subscribed to channels for match ${matchId}`);
  }

  private unsubscribe(): void {
    if (this.currentSubscriptionPublic) {
      this.currentSubscriptionPublic.unsubscribe();
      this.currentSubscriptionPublic = undefined;
    }
    if (this.currentSubscriptionPrivate) {
      this.currentSubscriptionPrivate.unsubscribe();
      this.currentSubscriptionPrivate = undefined;
    }
  }

  send(destination: string, body: any): void {
    if (this.client && this.isConnected()) {
      this.client.publish({
        destination,
        body: JSON.stringify(body)
      });
    } else {
      console.warn(`[WebSocket] Cannot send to ${destination}: Not connected`);
    }
  }
}
