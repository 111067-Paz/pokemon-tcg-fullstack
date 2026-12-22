import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { StatsService, RankingEntry, MatchHistoryEntry } from '../../services/stats';
import { TranslationService } from '../../../../core/services/translation.service';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-stats-page',
  imports: [CommonModule, TranslatePipe],
  templateUrl: './stats-page.html',
  styleUrl: './stats-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StatsPage implements OnInit {
  private readonly statsService = inject(StatsService);
  private readonly translationService = inject(TranslationService);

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
    // Read currentLang signal to ensure reactivity
    this.translationService.currentLang();
    if (this.isLoadingRanking() || this.rankingError()) return '';
    const count = this.ranking().length;
    if (count === 0) {
      return this.translationService.translate('STATS.RANKING_STATUS_EMPTY');
    }
    if (count === 1) {
      return this.translationService.translate('STATS.RANKING_STATUS_ONE');
    }
    return this.translationService.translate('STATS.RANKING_STATUS_COUNT', { count });
  });

  readonly historyStatusMessage = computed(() => {
    // Read currentLang signal to ensure reactivity
    this.translationService.currentLang();
    if (this.isLoadingHistory() || this.historyError()) return '';
    const count = this.history().length;
    if (count === 0) {
      return this.translationService.translate('STATS.HISTORY_STATUS_EMPTY');
    }
    if (count === 1) {
      return this.translationService.translate('STATS.HISTORY_STATUS_ONE');
    }
    return this.translationService.translate('STATS.HISTORY_STATUS_COUNT', { count });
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
