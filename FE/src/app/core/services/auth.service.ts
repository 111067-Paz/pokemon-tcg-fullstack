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
   * Checks if the username exists first; if so, performs login, otherwise performs registration.
   */
  login(username: string): Observable<CurrentPlayer> {
    const cleanUsername = username.trim();
    const email = `${cleanUsername.toLowerCase()}@pokemon.com`;
    const password = 'password123'; // Default secure password for development

    const registerPayload = { username: cleanUsername, email, password };
    const loginPayload = { email, password };

    // Check if user exists first using the public API
    return this.http.get<any>(`/api/players/username/${cleanUsername}`).pipe(
      // User exists -> perform login
      switchMap(() => this.http.post<AuthResponse>(`${this.authUrl}/login`, loginPayload)),
      map(response => this.saveSession(response)),
      catchError(err => {
        // If user not found (404), register the user
        if (err.status === 404) {
          return this.http.post<AuthResponse>(`${this.authUrl}/register`, registerPayload).pipe(
            map(response => this.saveSession(response)),
            catchError(regError => {
              console.error('Registration failed:', regError);
              return throwError(() => new Error('No se pudo registrar el usuario.'));
            })
          );
        }
        
        // If it's a BadCredentialsException or 401 on login
        if (err.status === 401) {
          return throwError(() => new Error('Credenciales incorrectas para el usuario.'));
        }

        // For other server errors
        console.error('Authentication check failed:', err);
        return throwError(() => new Error('Error al conectar con el servidor de autenticación.'));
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
