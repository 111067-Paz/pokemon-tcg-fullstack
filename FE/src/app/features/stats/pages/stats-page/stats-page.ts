import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { StatsService, RankingEntry, MatchHistoryEntry } from '../../services/stats';

@Component({
  selector: 'app-stats-page',
  imports: [CommonModule],
  templateUrl: './stats-page.html',
  styleUrl: './stats-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StatsPage implements OnInit {
  private readonly statsService = inject(StatsService);

  // Signals for ranking state
  readonly ranking = signal<RankingEntry[]>([]);
  readonly isLoadingRanking = signal<boolean>(false);
  readonly rankingError = signal<string | null>(null);

  // Signals for match history state
  readonly history = signal<MatchHistoryEntry[]>([]);
  readonly isLoadingHistory = signal<boolean>(false);
  readonly historyError = signal<string | null>(null);

  // Announced via a visually-hidden aria-live region: screen-reader users get no
  // visual cue when a table silently appears after loading, so the result count
  // needs to be spoken explicitly once loading finishes.
  readonly rankingStatusMessage = computed(() => {
    if (this.isLoadingRanking() || this.rankingError()) return '';
    const count = this.ranking().length;
    return count === 0
      ? 'Ranking actualizado: todavía no hay entrenadores con suficientes partidas.'
      : `Ranking actualizado: ${count} entrenador${count === 1 ? '' : 'es'} en la liga.`;
  });

  readonly historyStatusMessage = computed(() => {
    if (this.isLoadingHistory() || this.historyError()) return '';
    const count = this.history().length;
    return count === 0
      ? 'Historial actualizado: todavía no jugaste ninguna partida.'
      : `Historial actualizado: ${count} partida${count === 1 ? '' : 's'} encontrada${count === 1 ? '' : 's'}.`;
  });

  ngOnInit(): void {
    this.loadRanking();
    this.loadHistory();
  }

  loadRanking(): void {
    this.isLoadingRanking.set(true);
    this.rankingError.set(null);
    this.statsService.getRanking().subscribe({
      next: (data) => {
        this.ranking.set(data);
        this.isLoadingRanking.set(false);
      },
      error: (err: Error) => {
        console.error('Error loading ranking:', err);
        this.rankingError.set(err.message || 'No se pudo cargar el ranking global.');
        this.isLoadingRanking.set(false);
      }
    });
  }

  loadHistory(): void {
    this.isLoadingHistory.set(true);
    this.historyError.set(null);
    this.statsService.getMyHistory().subscribe({
      next: (data) => {
        this.history.set(data);
        this.isLoadingHistory.set(false);
      },
      error: (err: Error) => {
        console.error('Error loading history:', err);
        this.historyError.set(err.message || 'No se pudo cargar tu historial de partidas.');
        this.isLoadingHistory.set(false);
      }
    });
  }
}
