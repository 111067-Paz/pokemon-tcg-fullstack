import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

export interface DeckSummaryDTO {
  id: number;
  name: string;
  description?: string;
  totalCards: number;
  isValid: boolean;
  createdAt: string;
}

export interface DeckCardDTO {
  id: number;
  cardApiId: string;
  cardName: string;
  imageUrlSmall: string;
  supertype: string;
  subtypes: string[];
  quantity: number;
}

export interface DeckResponse {
  id: number;
  name: string;
  description?: string;
  ownerId: number;
  ownerUsername: string;
  totalCards: number;
  isValid: boolean;
  cards: DeckCardDTO[];
  createdAt: string;
  updatedAt: string;
}

export interface DeckCardRequest {
  cardApiId: string;
  cardName: string;
  quantity: number;
}

export interface DeckRequest {
  name: string;
  description?: string;
  cards: DeckCardRequest[];
}

export interface DeckValidationResult {
  valid: boolean;
  errors: string[];
}

@Injectable({
  providedIn: 'root'
})
export class DeckService {
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);
  private readonly apiUrl = '/api/decks';

  /**
   * Helper to create HTTP headers including the JWT token if available.
   */
  private getHeaders(): HttpHeaders {
    let headers = new HttpHeaders({ 'Content-Type': 'application/json' });
    const player = this.authService.currentPlayer();
    if (player?.token) {
      headers = headers.set('Authorization', `Bearer ${player.token}`);
    }
    return headers;
  }

  /**
   * Get all decks for the active owner.
   */
  findAllByOwner(ownerId: number): Observable<DeckSummaryDTO[]> {
    const params = new HttpParams().set('ownerId', ownerId.toString());
    return this.http.get<DeckSummaryDTO[]>(this.apiUrl, { params, headers: this.getHeaders() }).pipe(
      catchError(error => this.handleError('Error al obtener los mazos', error))
    );
  }

  /**
   * Get a deck by ID.
   */
  getByIdForOwner(id: number, ownerId: number): Observable<DeckResponse> {
    const params = new HttpParams().set('ownerId', ownerId.toString());
    return this.http.get<DeckResponse>(`${this.apiUrl}/${id}`, { params, headers: this.getHeaders() }).pipe(
      catchError(error => this.handleError(`Error al obtener el mazo ${id}`, error))
    );
  }

  /**
   * Create a new empty deck.
   */
  create(ownerId: number, request: DeckRequest): Observable<DeckResponse> {
    const params = new HttpParams().set('ownerId', ownerId.toString());
    return this.http.post<DeckResponse>(this.apiUrl, request, { params, headers: this.getHeaders() }).pipe(
      catchError(error => this.handleError('Error al crear el mazo', error))
    );
  }

  /**
   * Update an existing deck (saving the name, description, and list of cards).
   */
  update(id: number, ownerId: number, request: DeckRequest): Observable<DeckResponse> {
    const params = new HttpParams().set('ownerId', ownerId.toString());
    return this.http.put<DeckResponse>(`${this.apiUrl}/${id}`, request, { params, headers: this.getHeaders() }).pipe(
      catchError(error => this.handleError(`Error al guardar el mazo ${id}`, error))
    );
  }

  /**
   * Delete a deck.
   */
  delete(id: number, ownerId: number): Observable<void> {
    const params = new HttpParams().set('ownerId', ownerId.toString());
    return this.http.delete<void>(`${this.apiUrl}/${id}`, { params, headers: this.getHeaders() }).pipe(
      catchError(error => this.handleError(`Error al eliminar el mazo ${id}`, error))
    );
  }

  /**
   * Validate a deck using Member 3's backend validator endpoint.
   */
  validate(id: number): Observable<DeckValidationResult> {
    return this.http.get<DeckValidationResult>(`${this.apiUrl}/${id}/validate`, { headers: this.getHeaders() }).pipe(
      catchError(error => this.handleError(`Error al validar el mazo ${id}`, error))
    );
  }

  private handleError(message: string, error: any): Observable<never> {
    console.error(`${message}:`, error);
    const errorMessage = error?.error?.message || 'Error en el servidor. Intente de nuevo.';
    return throwError(() => new Error(`${message}: ${errorMessage}`));
  }
}
