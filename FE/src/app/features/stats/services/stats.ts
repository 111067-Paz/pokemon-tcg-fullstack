import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';

export interface RankingEntry {
  position: number;
  username: string;
  gamesPlayed: number;
  wins: number;
  /** Fraction between 0 and 1 (wins / gamesPlayed) — render with the `percent` pipe, not `number` + a literal '%'. */
  winRate: number;
}

export interface MatchHistoryEntry {
  matchId: number;
  opponentUsername: string;
  result: 'WON' | 'LOST' | 'DRAW';
  victoryType: string;
  finishedAt: string;
}

@Injectable({
  providedIn: 'root'
})
export class StatsService {
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);

  private getHeaders(): HttpHeaders {
    let headers = new HttpHeaders({ 'Content-Type': 'application/json' });
    const player = this.authService.currentPlayer();
    if (player?.token) {
      headers = headers.set('Authorization', `Bearer ${player.token}`);
    }
    return headers;
  }

  getRanking(): Observable<RankingEntry[]> {
    return this.http.get<RankingEntry[]>('/api/ranking', { headers: this.getHeaders() }).pipe(
      catchError(error => throwError(() => new Error('Error al cargar el ranking global')))
    );
  }

  getMyHistory(): Observable<MatchHistoryEntry[]> {
    return this.http.get<MatchHistoryEntry[]>('/api/matches/history', { headers: this.getHeaders() }).pipe(
      catchError(error => throwError(() => new Error('Error al cargar tu historial de partidas')))
    );
  }
}
