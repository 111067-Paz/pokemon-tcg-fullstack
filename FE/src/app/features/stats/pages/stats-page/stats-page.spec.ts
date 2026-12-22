import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { StatsPage } from './stats-page';
import { StatsService, RankingEntry, MatchHistoryEntry } from '../../services/stats';
import { TranslationService } from '../../../../core/services/translation.service';
import { of, throwError } from 'rxjs';
import { By } from '@angular/platform-browser';

describe('StatsPage', () => {
  let component: StatsPage;
  let fixture: ComponentFixture<StatsPage>;
  let statsServiceSpy: jasmine.SpyObj<StatsService>;

  // winRate is a 0-1 fraction from the backend (wins / gamesPlayed), rendered with the
  // `percent` pipe — NOT an already-multiplied percentage value.
  const dummyRanking: RankingEntry[] = [
    { position: 1, username: 'player1', gamesPlayed: 10, wins: 8, winRate: 0.8 },
    { position: 2, username: 'player2', gamesPlayed: 12, wins: 6, winRate: 0.5 }
  ];

  const dummyHistory: MatchHistoryEntry[] = [
    { matchId: 101, opponentUsername: 'player2', result: 'WON', victoryType: 'PRIZES', finishedAt: '2026-06-27T00:00:00' }
  ];

  const mockTranslations: Record<string, string> = {
    'STATS.RANKING_STATUS_EMPTY': 'Ranking actualizado: todavía no hay entrenadores con suficientes partidas.',
    'STATS.RANKING_STATUS_ONE': 'Ranking actualizado: 1 entrenador en la liga.',
    'STATS.RANKING_STATUS_COUNT': 'Ranking actualizado: {count} entrenadores en la liga.',
    'STATS.HISTORY_STATUS_EMPTY': 'Historial actualizado: todavía no jugaste ninguna partida.',
    'STATS.HISTORY_STATUS_ONE': 'Historial actualizado: 1 partida encontrada.',
    'STATS.HISTORY_STATUS_COUNT': 'Historial actualizado: {count} partidas encontradas.',
    'STATS.WIN': 'VICTORIA',
    'STATS.VICTORY_TYPE_PRIZES': 'Premios Tomados',
    'STATS.HISTORY_TABLE_ARIA': 'Tabla de historial de partidas, desplazable'
  };

  beforeEach(async () => {
    const spy = jasmine.createSpyObj('StatsService', ['getRanking', 'getMyHistory']);
    spy.getRanking.and.returnValue(of(dummyRanking));
    spy.getMyHistory.and.returnValue(of(dummyHistory));

    const translationServiceMock = {
      currentLang: signal('es'),
      translate: (key: string, params?: Record<string, string | number>) => {
        const template = mockTranslations[key] ?? key;
        if (!params) return template;
        return template.replace(/\{([a-zA-Z0-9_]+)\}/g, (match, paramKey) =>
          Object.prototype.hasOwnProperty.call(params, paramKey) ? String(params[paramKey]) : match
        );
      }
    };

    await TestBed.configureTestingModule({
      imports: [StatsPage],
      providers: [
        { provide: StatsService, useValue: spy },
        { provide: TranslationService, useValue: translationServiceMock }
      ]
    }).compileComponents();

    statsServiceSpy = TestBed.inject(StatsService) as jasmine.SpyObj<StatsService>;
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(StatsPage);
    component = fixture.componentInstance;
  });

  it('should create and load data on init', () => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
    expect(statsServiceSpy.getRanking).toHaveBeenCalled();
    expect(statsServiceSpy.getMyHistory).toHaveBeenCalled();
    expect(component.ranking()).toEqual(dummyRanking);
    expect(component.history()).toEqual(dummyHistory);
  });

  it('should render ranking rows correctly', () => {
    fixture.detectChanges();
    const rows = fixture.debugElement.queryAll(By.css('table tbody tr'));
    // There should be 3 rows in total across both tables (2 in ranking + 1 in history)
    expect(rows.length).toBe(3);

    // First ranking row
    const firstRankingRow = rows[0].nativeElement.textContent;
    expect(firstRankingRow).toContain('player1');
    expect(firstRankingRow).toContain('10'); // Matches played
    expect(firstRankingRow).toContain('8'); // Wins
    expect(firstRankingRow).toContain('80.0%'); // Win Rate — number:'1.1-1' always shows 1 decimal
  });

  it('should render history row correctly', () => {
    fixture.detectChanges();
    const historySection = fixture.debugElement.query(By.css('section[aria-labelledby="history-heading"]'));
    const rows = historySection.queryAll(By.css('tbody tr'));
    expect(rows.length).toBe(1);

    const textContent = rows[0].nativeElement.textContent;
    expect(textContent).toContain('#101');
    expect(textContent).toContain('player2');
    expect(textContent).toContain('VICTORIA');
    expect(textContent).toContain('Premios Tomados');
  });

  it('should display error message if ranking fails', () => {
    statsServiceSpy.getRanking.and.returnValue(throwError(() => new Error('Error de ranking')));
    fixture.detectChanges();

    const alert = fixture.debugElement.query(By.css('[role="alert"]'));
    expect(alert).toBeTruthy();
    expect(alert.nativeElement.textContent).toContain('Error de ranking');
  });

  it('should make the scrollable history table reachable and operable by keyboard', () => {
    fixture.detectChanges();

    const scrollRegion = fixture.debugElement.query(
      By.css('section[aria-labelledby="history-heading"] [role="region"]')
    );

    expect(scrollRegion).toBeTruthy();
    expect(scrollRegion.attributes['tabindex']).toBe('0');
    expect(scrollRegion.attributes['aria-label']).toBeTruthy();
  });

  it('should announce the ranking result count via a visually-hidden live region once loaded', () => {
    fixture.detectChanges();
    expect(component.rankingStatusMessage()).toContain('2 entrenadores');
    expect(component.rankingStatusMessage()).not.toContain('{');
  });

  it('should announce singular ranking result count without raw template tokens', () => {
    fixture.detectChanges();
    component.ranking.set([dummyRanking[0]]);
    expect(component.rankingStatusMessage()).toContain('1 entrenador');
    expect(component.rankingStatusMessage()).not.toContain('{');
  });

  it('should announce the history result count via a visually-hidden live region once loaded', () => {
    fixture.detectChanges();
    expect(component.historyStatusMessage()).toContain('1 partida encontrada');
    expect(component.historyStatusMessage()).not.toContain('{');
  });

  it('should announce plural history result count without raw template tokens', () => {
    fixture.detectChanges();
    component.history.set([
      dummyHistory[0],
      { ...dummyHistory[0], matchId: 102 }
    ]);
    expect(component.historyStatusMessage()).toContain('2 partidas encontradas');
    expect(component.historyStatusMessage()).not.toContain('{');
  });

  it('should not announce a result count while ranking is still loading', () => {
    component.isLoadingRanking.set(true);
    expect(component.rankingStatusMessage()).toBe('');
  });
});
