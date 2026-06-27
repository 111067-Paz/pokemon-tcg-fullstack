import { Injectable, inject, signal, WritableSignal } from '@angular/core';
import { Client, IFrame, IMessage } from '@stomp/stompjs';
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

  // Surfaces backend-rejected actions sent to the player's private STOMP error
  // queue (e.g. a 409 from an optimistic-lock conflict on simultaneous actions),
  // which the WS fire-and-forget dispatch otherwise has no way to observe.
  readonly lastActionError: WritableSignal<{ status: number; message: string } | null> = signal(null);

  private client?: Client;
  private currentSubscriptionPublic?: any;
  private currentSubscriptionPrivate?: any;
  private currentSubscriptionErrors?: any;
  private activeMatchId?: string;
  private activePlayerId?: string;

  // Pending generic topic subscriptions to restore after reconnect
  private pendingTopicSubscriptions: { destination: string; callback: (msg: any) => void }[] = [];
  private activeTopicSubscriptions: Map<string, any> = new Map();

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

    this.client.onConnect = (frame: IFrame) => {
      console.log('[WebSocket] Connected to STOMP broker:', frame);
      this.isConnected.set(true);
      this.isReconnecting.set(false);

      if (this.activeMatchId && this.activePlayerId) {
        this.subscribeToMatchChannels(this.activeMatchId, this.activePlayerId);
      }

      // Re-subscribe to any pending generic topic subscriptions
      this.pendingTopicSubscriptions.forEach(({ destination, callback }) => {
        this.registerTopicSubscription(destination, callback);
      });
    };

    this.client.onDisconnect = () => {
      console.log('[WebSocket] Disconnected from STOMP broker');
      this.isConnected.set(false);
      this.activeTopicSubscriptions.clear();
    };

    this.client.onStompError = (frame: IFrame) => {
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
    this.activeTopicSubscriptions.forEach(sub => sub?.unsubscribe());
    this.activeTopicSubscriptions.clear();
    this.pendingTopicSubscriptions = [];
    if (this.client) {
      this.client.deactivate();
      this.client = undefined;
    }
    this.isConnected.set(false);
    this.isReconnecting.set(false);
  }

  subscribeToMatch(matchId: string, playerId: string): void {
    // When switching to a DIFFERENT match, drop the cached state of the previous
    // one. `gameState` is a singleton signal exposed via toObservable (ReplaySubject),
    // so without this the new match's board would replay the previous match's last
    // state (e.g. a FINISHED/VICTORY view) for one frame before real state arrives.
    if (this.activeMatchId !== matchId) {
      this.gameState.set(null);
    }

    this.activeMatchId = matchId;
    this.activePlayerId = playerId;

    if (this.isConnected() && this.client) {
      this.subscribeToMatchChannels(matchId, playerId);
    }
  }

  /**
   * Subscribe to a generic STOMP topic. Returns a subscription object with
   * an unsubscribe() method. If not yet connected, queues the subscription
   * for when the connection is established.
   */
  subscribeToTopic(destination: string, callback: (event: any) => void): { unsubscribe: () => void } {
    // Store in pending list so we can restore on reconnect
    const entry = { destination, callback };
    this.pendingTopicSubscriptions.push(entry);

    const stompSub = this.isConnected() && this.client
      ? this.registerTopicSubscription(destination, callback)
      : null;

    return {
      unsubscribe: () => {
        // Remove from pending list
        const idx = this.pendingTopicSubscriptions.indexOf(entry);
        if (idx !== -1) this.pendingTopicSubscriptions.splice(idx, 1);
        // Unsubscribe active STOMP sub
        const activeSub = this.activeTopicSubscriptions.get(destination);
        if (activeSub) {
          activeSub.unsubscribe();
          this.activeTopicSubscriptions.delete(destination);
        }
      }
    };
  }

  private registerTopicSubscription(destination: string, callback: (event: any) => void): any {
    if (!this.client) return null;
    const sub = this.client.subscribe(destination, (message: IMessage) => {
      try {
        const event = JSON.parse(message.body);
        callback(event);
      } catch (e) {
        console.error('[WebSocket] Failed to parse topic message', e);
      }
    });
    this.activeTopicSubscriptions.set(destination, sub);
    console.log(`[WebSocket] Subscribed to topic: ${destination}`);
    return sub;
  }

  private subscribeToMatchChannels(matchId: string, playerId: string): void {
    this.unsubscribe();

    if (!this.client) return;

    // 1. Subscribe to public events (logs, animations)
    this.currentSubscriptionPublic = this.client.subscribe(
      `/topic/matches/${matchId}`,
      (message: IMessage) => {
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
      (message: IMessage) => {
        try {
          const state = JSON.parse(message.body) as GameState;
          console.log('[WebSocket Private GameState]', state);
          this.gameState.set(state);
        } catch (e) {
          console.error('Failed to parse private game state DTO', e);
        }
      }
    );

    // 3. Subscribe to this player's private error queue (GameWebSocketController's
    // @MessageExceptionHandler sends rejected actions here — e.g. a 409 when two
    // players confirm setup placement at the same instant and lose the optimistic
    // lock race on the match row).
    this.currentSubscriptionErrors = this.client.subscribe(
      '/user/queue/errors',
      (message: IMessage) => {
        try {
          const error = JSON.parse(message.body);
          console.warn('[WebSocket Action Error]', error);
          this.lastActionError.set(error);
        } catch (e) {
          console.error('Failed to parse action error', e);
        }
      }
    );

    console.log(`[WebSocket] Subscribed to channels for match ${matchId}`);

    // Request current game state for the player immediately after subscription
    this.send(`/app/matches/${matchId}/reconnect`, {});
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
    if (this.currentSubscriptionErrors) {
      this.currentSubscriptionErrors.unsubscribe();
      this.currentSubscriptionErrors = undefined;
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
