import { TestBed } from '@angular/core/testing';
import { GameStateService } from './game-state.service';

describe('GameStateService', () => {
  let service: GameStateService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(GameStateService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should start in SETUP status', () => {
    expect(service.matchStatus()).toBe('SETUP');
  });

  it('should register coin flip result', () => {
    service.triggerCoinFlip('HEADS');
    expect(service.gameState().coinFlipResult).toBe('HEADS');
    expect(service.gameState().currentPlayerId).toBe(service.myPlayerId);
  });

  it('should draw a starting hand with 7 cards', () => {
    service.drawStartingHand(false);
    expect(service.gameState().player.hand.length).toBe(7);
  });

  it('should trigger mulligan when hand has no basic pokemon', () => {
    service.drawStartingHand(true); // Forces hand without basics
    expect(service.gameState().mulligansCount.player).toBe(1);
    expect(service.setupStep()).toBe('MULLIGAN');
  });
});
