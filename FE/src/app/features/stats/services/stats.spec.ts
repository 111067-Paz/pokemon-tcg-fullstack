import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { StatsService, RankingEntry, MatchHistoryEntry } from './stats';
import { AuthService } from '../../../core/services/auth.service';

describe('StatsService', () => {
  let service: StatsService;
  let httpMock: HttpTestingController;
  let authServiceSpy: jasmine.SpyObj<AuthService>;

  beforeEach(() => {
    const spy = jasmine.createSpyObj('AuthService', ['currentPlayer']);
    spy.currentPlayer.and.returnValue({ userId: 1, email: 'test@example.com', username: 'tester', token: 'mock-jwt-token' });

    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        StatsService,
        { provide: AuthService, useValue: spy }
      ]
    });

    service = TestBed.inject(StatsService);
    httpMock = TestBed.inject(HttpTestingController);
    authServiceSpy = TestBed.inject(AuthService) as jasmine.SpyObj<AuthService>;
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should fetch global ranking', () => {
    // winRate is a 0-1 fraction from the backend (wins / gamesPlayed), not a percentage.
    const dummyRanking: RankingEntry[] = [
      { position: 1, username: 'tester', gamesPlayed: 5, wins: 4, winRate: 0.8 }
    ];

    service.getRanking().subscribe(data => {
      expect(data.length).toBe(1);
      expect(data).toEqual(dummyRanking);
    });

    const req = httpMock.expectOne('/api/ranking');
    expect(req.request.method).toBe('GET');
    expect(req.request.headers.get('Authorization')).toBe('Bearer mock-jwt-token');
    req.flush(dummyRanking);
  });

  it('should fetch my match history', () => {
    const dummyHistory: MatchHistoryEntry[] = [
      { matchId: 1, opponentUsername: 'opponent', result: 'WON', victoryType: 'PRIZES', finishedAt: '2026-06-27T00:00:00' }
    ];

    service.getMyHistory().subscribe(data => {
      expect(data.length).toBe(1);
      expect(data).toEqual(dummyHistory);
    });

    const req = httpMock.expectOne('/api/matches/history');
    expect(req.request.method).toBe('GET');
    expect(req.request.headers.get('Authorization')).toBe('Bearer mock-jwt-token');
    req.flush(dummyHistory);
  });
});
