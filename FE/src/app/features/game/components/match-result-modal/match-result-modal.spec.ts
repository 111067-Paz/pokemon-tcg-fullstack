import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { MatchResultModalComponent } from './match-result-modal';
import { GameStateService } from '../../services/game-state.service';
import { GameState } from '../../models/game.model';

describe('MatchResultModalComponent', () => {
  let component: MatchResultModalComponent;
  let fixture: ComponentFixture<MatchResultModalComponent>;
  let gameState: ReturnType<typeof signal<GameState>>;

  function baseState(overrides: Partial<GameState> = {}): GameState {
    return {
      matchId: 'match-1',
      status: 'ACTIVE',
      currentPlayerId: 'player-1',
      turnNumber: 5,
      phase: 'MAIN',
      turnFlags: {} as GameState['turnFlags'],
      player: { id: 'player-1', name: 'Tomás', active: null, bench: [], hand: [], prizes: [], deckCount: 10, discardPile: [] },
      opponent: { id: 'player-2', name: 'Ash', active: null, bench: [], handCount: 0, prizesCount: 6, deckCount: 0, discardPile: [] },
      winnerId: null,
      victoryType: null,
      coinFlipResult: null,
      mulligansCount: { player: 0, opponent: 0 },
      mulliganRevealedCards: [],
      mulliganExtraDraws: 0,
      timeRemaining: 0,
      ...overrides
    } as GameState;
  }

  beforeEach(async () => {
    gameState = signal(baseState());
    const mockGameStateService = jasmine.createSpyObj('GameStateService', [], { gameState });

    await TestBed.configureTestingModule({
      imports: [MatchResultModalComponent],
      providers: [provideRouter([]), { provide: GameStateService, useValue: mockGameStateService }]
    }).compileComponents();

    fixture = TestBed.createComponent(MatchResultModalComponent);
    component = fixture.componentInstance;
  });

  it('should create the component', () => {
    expect(component).toBeTruthy();
  });

  it('describes DECK_OUT from the winner\'s point of view, naming both players', () => {
    gameState.set(baseState({ winnerId: 'player-1', victoryType: 'DECK_OUT' }));
    fixture.detectChanges();

    expect(component.amIWinner()).toBeTrue();
    expect(component.matchupSummary()).toBe('Tomás defeated Ash');
    expect(component.resultDescription()).toBe("Ash couldn't draw a card because their deck ran out, so Tomás wins.");
  });

  it('describes the SAME DECK_OUT result from the loser\'s point of view (regression: it must NOT say "the opponent" generically)', () => {
    gameState.set(baseState({ winnerId: 'player-2', victoryType: 'DECK_OUT' }));
    fixture.detectChanges();

    expect(component.amIWinner()).toBeFalse();
    expect(component.matchupSummary()).toBe('Ash defeated Tomás');
    expect(component.resultDescription()).toBe("Tomás couldn't draw a card because their deck ran out, so Ash wins.");
  });

  it('names both players for KNOCKOUT_NO_BENCH', () => {
    gameState.set(baseState({ winnerId: 'player-1', victoryType: 'KNOCKOUT_NO_BENCH' }));
    fixture.detectChanges();

    expect(component.resultDescription()).toBe('Ash had no Pokémon left to put into play, so Tomás wins.');
  });

  it('names both players for SURRENDER', () => {
    gameState.set(baseState({ winnerId: 'player-2', victoryType: 'SURRENDER' }));
    fixture.detectChanges();

    expect(component.resultDescription()).toBe('Tomás surrendered the match, so Ash wins.');
  });

  it('treats SUDDEN_DEATH as a draw with no winner/loser naming', () => {
    gameState.set(baseState({ winnerId: null, victoryType: 'SUDDEN_DEATH' }));
    fixture.detectChanges();

    expect(component.amIWinner()).toBeNull();
    expect(component.matchupSummary()).toBe('Tomás and Ash tied.');
    expect(component.resultDescription()).toContain('Sudden Death');
  });

  it('renders the dialog as programmatically focusable once it opens (accessibility)', () => {
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).toBeNull();

    gameState.set(baseState({ status: 'FINISHED', winnerId: 'player-1', victoryType: 'PRIZES' }));
    fixture.detectChanges();

    const dialog = fixture.nativeElement.querySelector('[role="dialog"]') as HTMLElement;
    expect(dialog).not.toBeNull();
    expect(dialog.tabIndex).toBe(-1);
  });

  it('exposes aria-describedby pointing to the result reason for screen readers', () => {
    gameState.set(baseState({ status: 'FINISHED', winnerId: 'player-1', victoryType: 'PRIZES' }));
    fixture.detectChanges();

    const dialog = fixture.nativeElement.querySelector('[role="dialog"]') as HTMLElement;
    const describedBy = dialog.getAttribute('aria-describedby');
    expect(describedBy).toBeTruthy();
    expect(fixture.nativeElement.querySelector(`#${describedBy}`)).toBeTruthy();
  });
});
