import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BoardPage } from './board-page';
import { GameStateService } from '../../services/game-state.service';
import { MatchStatus } from '../../models/game.model';
import { signal } from '@angular/core';

describe('BoardPageComponent', () => {
  let component: BoardPage;
  let fixture: ComponentFixture<BoardPage>;
  let mockGameStateService: jasmine.SpyObj<GameStateService>;
  let mockMatchStatus: any;

  beforeEach(async () => {
    mockMatchStatus = signal<MatchStatus>('SETUP');
    mockGameStateService = jasmine.createSpyObj('GameStateService', [], {
      gameState: signal({
        matchId: 'match-1234',
        status: 'SETUP',
        currentPlayerId: '',
        turnNumber: 0,
        phase: 'DRAW',
        turnFlags: {},
        player: { hand: [], bench: [], prizes: [] },
        opponent: { bench: [] }
      }),
      matchStatus: mockMatchStatus
    });

    await TestBed.configureTestingModule({
      imports: [BoardPage],
      providers: [
        { provide: GameStateService, useValue: mockGameStateService }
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
});
