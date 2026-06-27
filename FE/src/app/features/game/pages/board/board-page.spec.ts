import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BoardPage } from './board-page';
import { GameStateService } from '../../services/game-state.service';
import { MatchStatus } from '../../models/game.model';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';

describe('BoardPageComponent', () => {
  let component: BoardPage;
  let fixture: ComponentFixture<BoardPage>;
  let mockGameStateService: jasmine.SpyObj<GameStateService>;
  let mockMatchStatus: any;

  beforeEach(async () => {
    mockMatchStatus = signal<MatchStatus>('SETUP');
    mockGameStateService = jasmine.createSpyObj('GameStateService', ['closeZoom'], {
      myPlayerId: signal('player-1'),
      gameState: signal({
        matchId: 'match-1234',
        status: 'SETUP',
        currentPlayerId: '',
        turnNumber: 0,
        phase: 'DRAW',
        turnFlags: {},
        player: {
          id: 'player-1',
          name: 'Tomás (Tú)',
          active: null,
          bench: Array(5).fill(null),
          hand: [],
          prizes: Array(6).fill(null).map(() => ({ isRevealed: false })),
          deckCount: 53,
          discardPile: []
        },
        opponent: {
          id: 'player-2',
          name: 'Ash Ketchum',
          active: null,
          bench: Array(5).fill(null),
          handCount: 0,
          prizesCount: 6,
          deckCount: 60,
          discardPile: []
        },
        timeRemaining: 120,
        mulligansCount: { player: 0, opponent: 0 },
        coinFlipResult: null
      }),
      matchStatus: mockMatchStatus,
      setupStep: signal('ACTIVE_SETUP'),

      isMyTurn: signal(true),
      currentPhase: signal('DRAW'),
      zoomedCard: signal(null)
    });

    await TestBed.configureTestingModule({
      imports: [BoardPage],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: GameStateService, useValue: mockGameStateService },
        provideRouter([])
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(BoardPage);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the component', () => {
    expect(component).toBeTruthy();
  });

  it('should return matchStatus from GameStateService', () => {
    expect(component.matchStatus()).toBe('SETUP');
  });

  it('should update matchStatus when service state changes', () => {
    mockMatchStatus.set('ACTIVE');
    fixture.detectChanges();
    expect(component.matchStatus()).toBe('ACTIVE');
  });

  it('should toggle isLogOpen signal', () => {
    expect(component.isLogOpen()).toBeFalse();
    component.toggleLog();
    expect(component.isLogOpen()).toBeTrue();
    component.toggleLog();
    expect(component.isLogOpen()).toBeFalse();
  });

  it('should toggle isChatOpen signal', () => {
    expect(component.isChatOpen()).toBeFalse();
    component.toggleChat();
    expect(component.isChatOpen()).toBeTrue();
    component.toggleChat();
    expect(component.isChatOpen()).toBeFalse();
  });

  it('should set hasUnreadMessages to true when incoming message is not from self and chat is closed', () => {
    expect(component.hasUnreadMessages()).toBeFalse();
    component['handleIncomingChatMessage']({
      id: 'msg-1',
      senderId: 'player-2',
      senderName: 'Ash',
      content: 'Hello!',
      timestamp: Date.now()
    });
    expect(component.hasUnreadMessages()).toBeTrue();

    component.toggleChat();
    expect(component.isChatOpen()).toBeTrue();
    expect(component.hasUnreadMessages()).toBeFalse();
  });

  it('should close chat when opening log on a tablet-sized viewport, to avoid overlapping panels', () => {
    spyOnProperty(window, 'innerWidth').and.returnValue(1024 - 1);
    component.toggleChat();
    expect(component.isChatOpen()).toBeTrue();

    component.toggleLog();
    expect(component.isLogOpen()).toBeTrue();
    expect(component.isChatOpen()).toBeFalse();
  });

  it('should close log when opening chat on a tablet-sized viewport, to avoid overlapping panels', () => {
    spyOnProperty(window, 'innerWidth').and.returnValue(1024 - 1);
    component.toggleLog();
    expect(component.isLogOpen()).toBeTrue();

    component.toggleChat();
    expect(component.isChatOpen()).toBeTrue();
    expect(component.isLogOpen()).toBeFalse();
  });

  it('should allow both panels open simultaneously on desktop-sized viewports', () => {
    spyOnProperty(window, 'innerWidth').and.returnValue(1024);
    component.toggleLog();
    component.toggleChat();
    expect(component.isLogOpen()).toBeTrue();
    expect(component.isChatOpen()).toBeTrue();
  });
});
