import { Injectable, inject, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of, throwError } from 'rxjs';
import { catchError, map, tap, switchMap } from 'rxjs/operators';

export interface CurrentPlayer {
  userId: number;
  username: string;
  email: string;
  token?: string;
}

interface AuthResponse {
  token: string;
  userId: number;
  username: string;
  email: string;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly authUrl = '/api/auth';
  private readonly storageKey = 'pokemon_tcg_session';

  // Read-only signal for other components to consume
  readonly currentPlayer = signal<CurrentPlayer | null>(this.loadSessionFromStorage());

  // Computed signal for authentication status
  readonly isAuthenticated = computed(() => this.currentPlayer() !== null);

  /**
   * Performs a robust authentication.
   * If registration succeeds, the user is authenticated.
   * If registration fails (e.g. user already exists), it falls back to login.
   */
  login(username: string): Observable<CurrentPlayer> {
    const cleanUsername = username.trim();
    const email = `${cleanUsername.toLowerCase()}@pokemon.com`;
    const password = 'password123'; // Default secure password for development

    const registerPayload = { username: cleanUsername, email, password };
    const loginPayload = { email, password };

    // Try to register first. If it fails, assume user exists and try to login.
    return this.http.post<AuthResponse>(`${this.authUrl}/register`, registerPayload).pipe(
      map(response => this.saveSession(response)),
      catchError(regError => {
        console.warn('Registration failed, attempting login...', regError);
        return this.http.post<AuthResponse>(`${this.authUrl}/login`, loginPayload).pipe(
          map(response => this.saveSession(response)),
          catchError(loginError => {
            console.error('Authentication fully failed:', loginError);
            return throwError(() => new Error('No se pudo autenticar el usuario. Intente con otro nombre.'));
          })
        );
      })
    );
  }

  logout(): void {
    localStorage.removeItem(this.storageKey);
    this.currentPlayer.set(null);
  }

  private saveSession(response: AuthResponse): CurrentPlayer {
    const player: CurrentPlayer = {
      userId: response.userId,
      username: response.username,
      email: response.email,
      token: response.token
    };
    localStorage.setItem(this.storageKey, JSON.stringify(player));
    this.currentPlayer.set(player);
    return player;
  }

  private loadSessionFromStorage(): CurrentPlayer | null {
    const saved = localStorage.getItem(this.storageKey);
    if (!saved) return null;
    try {
      return JSON.parse(saved) as CurrentPlayer;
    } catch {
      localStorage.removeItem(this.storageKey);
      return null;
    }
  }
}
