import { TestBed } from '@angular/core/testing';
import { DeckService, DeckRequest, DeckResponse, DeckSummaryDTO, DeckValidationResult } from './deck.service';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { AuthService, CurrentPlayer } from './auth.service';
import { signal } from '@angular/core';

describe('DeckService', () => {
  let service: DeckService;
  let httpMock: HttpTestingController;
  let mockAuthService: any;
  const mockCurrentPlayer = signal<CurrentPlayer | null>(null);

  beforeEach(() => {
    mockCurrentPlayer.set(null);
    mockAuthService = {
      currentPlayer: mockCurrentPlayer
    };

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        DeckService,
        { provide: AuthService, useValue: mockAuthService }
      ]
    });

    service = TestBed.inject(DeckService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('getHeaders', () => {
    it('should not include Authorization header when player is not logged in', () => {
      service.findAllByOwner(1).subscribe();

      const req = httpMock.expectOne(req => req.url === '/api/decks');
      expect(req.request.headers.has('Authorization')).toBeFalse();
      expect(req.request.headers.get('Content-Type')).toBe('application/json');
      req.flush([]);
    });

    it('should include Authorization header when player is logged in and has token', () => {
      mockCurrentPlayer.set({
        userId: 1,
        username: 'red',
        email: 'red@pallet.com',
        token: 'secret-token'
      });

      service.findAllByOwner(1).subscribe();

      const req = httpMock.expectOne(req => req.url === '/api/decks');
      expect(req.request.headers.has('Authorization')).toBeTrue();
      expect(req.request.headers.get('Authorization')).toBe('Bearer secret-token');
      req.flush([]);
    });
  });

  describe('CRUD operations', () => {
    it('should get all decks by owner (findAllByOwner)', () => {
      const mockDecks: DeckSummaryDTO[] = [
        { id: 1, name: 'Charizard Deck', totalCards: 60, isValid: true, createdAt: '2026-01-01' }
      ];

      service.findAllByOwner(10).subscribe(decks => {
        expect(decks).toEqual(mockDecks);
      });

      const req = httpMock.expectOne(req => req.url === '/api/decks' && req.params.get('ownerId') === '10');
      expect(req.request.method).toBe('GET');
      req.flush(mockDecks);
    });

    it('should get a deck by ID (getByIdForOwner)', () => {
      const mockDeck: DeckResponse = {
        id: 1,
        name: 'Charizard Deck',
        ownerId: 10,
        ownerUsername: 'red',
        totalCards: 60,
        isValid: true,
        cards: [],
        createdAt: '2026-01-01',
        updatedAt: '2026-01-02'
      };

      service.getByIdForOwner(1, 10).subscribe(deck => {
        expect(deck).toEqual(mockDeck);
      });

      const req = httpMock.expectOne(req => req.url === '/api/decks/1' && req.params.get('ownerId') === '10');
      expect(req.request.method).toBe('GET');
      req.flush(mockDeck);
    });

    it('should create a new deck (create)', () => {
      const requestPayload: DeckRequest = { name: 'Water Splash', cards: [] };
      const mockResponse: DeckResponse = {
        id: 2,
        name: 'Water Splash',
        ownerId: 10,
        ownerUsername: 'red',
        totalCards: 0,
        isValid: false,
        cards: [],
        createdAt: '2026-01-01',
        updatedAt: '2026-01-01'
      };

      service.create(10, requestPayload).subscribe(deck => {
        expect(deck).toEqual(mockResponse);
      });

      const req = httpMock.expectOne(req => req.url === '/api/decks' && req.params.get('ownerId') === '10');
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual(requestPayload);
      req.flush(mockResponse);
    });

    it('should update an existing deck (update)', () => {
      const requestPayload: DeckRequest = { name: 'Water Splash v2', cards: [] };
      const mockResponse: DeckResponse = {
        id: 2,
        name: 'Water Splash v2',
        ownerId: 10,
        ownerUsername: 'red',
        totalCards: 0,
        isValid: false,
        cards: [],
        createdAt: '2026-01-01',
        updatedAt: '2026-01-02'
      };

      service.update(2, 10, requestPayload).subscribe(deck => {
        expect(deck).toEqual(mockResponse);
      });

      const req = httpMock.expectOne(req => req.url === '/api/decks/2' && req.params.get('ownerId') === '10');
      expect(req.request.method).toBe('PUT');
      expect(req.request.body).toEqual(requestPayload);
      req.flush(mockResponse);
    });

    it('should delete a deck (delete)', () => {
      service.delete(1, 10).subscribe();

      const req = httpMock.expectOne(req => req.url === '/api/decks/1' && req.params.get('ownerId') === '10');
      expect(req.request.method).toBe('DELETE');
      req.flush(null);
    });

    it('should validate a deck (validate)', () => {
      const mockValidation: DeckValidationResult = {
        valid: false,
        errors: ['Deck must contain exactly 60 cards.']
      };

      service.validate(1).subscribe(result => {
        expect(result).toEqual(mockValidation);
      });

      const req = httpMock.expectOne('/api/decks/1/validate');
      expect(req.request.method).toBe('GET');
      req.flush(mockValidation);
    });
  });

  describe('Error handling', () => {
    it('should format backend error message when request fails', () => {
      let errorMessage = '';

      service.validate(99).subscribe({
        next: () => fail('expected validation to fail'),
        error: (err) => errorMessage = err.message
      });

      const req = httpMock.expectOne('/api/decks/99/validate');
      req.flush({ message: 'Deck not found' }, { status: 404, statusText: 'Not Found' });

      expect(errorMessage).toBe('Error al validar el mazo 99: Deck not found');
    });

    it('should fallback to default error message when backend payload has no message', () => {
      let errorMessage = '';

      service.delete(99, 10).subscribe({
        next: () => fail('expected delete to fail'),
        error: (err) => errorMessage = err.message
      });

      const req = httpMock.expectOne(req => req.url === '/api/decks/99' && req.params.get('ownerId') === '10');
      req.flush(null, { status: 500, statusText: 'Internal Server Error' });

      expect(errorMessage).toBe('Error al eliminar el mazo 99: Error en el servidor. Intente de nuevo.');
    });
  });
});
