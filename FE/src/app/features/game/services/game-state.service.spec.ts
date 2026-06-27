import { TestBed } from '@angular/core/testing';
import { GameStateService } from './game-state.service';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { CardService } from '../../pokedex/data-access/card.service';
import { AuthService } from '../../../core/services/auth.service';
import { WebsocketService } from '../../../core/services/websocket.service';
import { AlertService } from '../../../core/services/alert.service';
import { of } from 'rxjs';
import { signal } from '@angular/core';

describe('GameStateService', () => {
  let service: GameStateService;

  beforeEach(() => {
    const mockCardService = {
      getCards: () => of([])
    };
    const mockAuthService = {
      currentPlayer: () => null
    };
    const mockWebsocketService = {
      isConnected: () => false,
      gameState: signal(null)
    };
    const mockAlertService = {
      showSuccess: () => {},
      showError: () => {},
      showWarning: () => {},
      showInfo: () => {}
    };

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CardService, useValue: mockCardService },
        { provide: AuthService, useValue: mockAuthService },
        { provide: WebsocketService, useValue: mockWebsocketService },
        { provide: AlertService, useValue: mockAlertService }
      ]
    });
    service = TestBed.inject(GameStateService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should start in WAITING status', () => {
    expect(service.matchStatus()).toBe('WAITING');
  });

  it('should compute setupStep as ACTIVE_SETUP when status is SETUP', () => {
    service.gameState.update(state => ({ ...state, status: 'SETUP' }));
    expect(service.setupStep()).toBe('ACTIVE_SETUP');
  });


  it('should compute setupStep as MULLIGAN when status is MULLIGAN_PENDING', () => {
    service.gameState.update(state => ({ ...state, status: 'MULLIGAN_PENDING' }));
    expect(service.setupStep()).toBe('MULLIGAN');
  });

  it('should compute setupStep as ACTIVE_SETUP when status is SETUP_PLACEMENT', () => {
    service.gameState.update(state => ({ ...state, status: 'SETUP_PLACEMENT' }));
    expect(service.setupStep()).toBe('ACTIVE_SETUP');
  });

  it('should compute setupStep as READY when status is ACTIVE', () => {
    service.gameState.update(state => ({ ...state, status: 'ACTIVE' }));
    expect(service.setupStep()).toBe('READY');
  });

  it('should start with zoomedCard as null', () => {
    expect(service.zoomedCard()).toBeNull();
  });

  it('should set zoomedCard on zoomCard call', () => {
    const mockCard = { id: 'xy1-30', name: 'Pikachu', supertype: 'Pokémon', subtypes: ['Basic'], imageUrl: '', imageUrlSmall: '', imageUrlHiRes: '' };
    service.zoomCard(mockCard);
    expect(service.zoomedCard()).toBe(mockCard);
  });

  it('should clear zoomedCard on closeZoom call', () => {
    const mockCard = { id: 'xy1-30', name: 'Pikachu', supertype: 'Pokémon', subtypes: ['Basic'], imageUrl: '', imageUrlSmall: '', imageUrlHiRes: '' };
    service.zoomCard(mockCard);
    service.closeZoom();
    expect(service.zoomedCard()).toBeNull();
  });
});
