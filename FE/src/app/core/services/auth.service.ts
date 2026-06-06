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
   * Performs login authentication with email and password.
   */
  login(email: string, password: string): Observable<CurrentPlayer> {
    const loginPayload = { email: email.trim(), password };
    return this.http.post<AuthResponse>(`${this.authUrl}/login`, loginPayload).pipe(
      map(response => this.saveSession(response)),
      catchError(err => {
        if (err.status === 401 || err.status === 403) {
          return throwError(() => new Error('Credenciales incorrectas.'));
        }
        console.error('Login failed:', err);
        return throwError(() => new Error(err.error?.message || 'Error al conectar con el servidor de autenticación.'));
      })
    );
  }

  /**
   * Registers a new user with username, email and password.
   */
  register(username: string, email: string, password: string): Observable<CurrentPlayer> {
    const registerPayload = { username: username.trim(), email: email.trim(), password };
    return this.http.post<AuthResponse>(`${this.authUrl}/register`, registerPayload).pipe(
      map(response => this.saveSession(response)),
      catchError(err => {
        console.error('Registration failed:', err);
        return throwError(() => new Error(err.error?.message || 'Error al registrar el usuario.'));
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
