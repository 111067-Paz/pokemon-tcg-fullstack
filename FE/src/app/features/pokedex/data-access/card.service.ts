import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Card, CardFilters } from '../domain/card.model';

@Injectable({
  providedIn: 'root'
})
export class CardService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/cards';

  /**
   * Obtiene la lista de cartas del catálogo filtradas de forma segura desde el backend.
   */
  getCards(filters: CardFilters): Observable<Card[]> {
    let params = new HttpParams();
    
    if (filters.name) {
      params = params.set('name', filters.name);
    }
    if (filters.type) {
      params = params.set('type', filters.type);
    }
    if (filters.stage) {
      params = params.set('stage', filters.stage);
    }

    return this.http.get<Card[]>(this.apiUrl, { params }).pipe(
      catchError(error => this.handleError('Error al cargar catálogo de cartas', error))
    );
  }

  /**
   * Obtiene los detalles específicos de una carta por su ID.
   */
  getCardById(id: string): Observable<Card> {
    return this.http.get<Card>(`${this.apiUrl}/${id}`).pipe(
      catchError(error => this.handleError(`Error al cargar la carta ${id}`, error))
    );
  }

  private handleError(message: string, error: any): Observable<never> {
    console.error(`${message}:`, error);
    return throwError(() => new Error(`${message}. Por favor, intente de nuevo.`));
  }
}
