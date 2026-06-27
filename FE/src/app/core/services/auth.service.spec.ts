import { TestBed } from '@angular/core/testing';
import { AuthService, CurrentPlayer } from './auth.service';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  const storageKey = 'pokemon_tcg_session';

  beforeEach(() => {
    localStorage.clear();
  });

  function setupTestBed() {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        AuthService
      ]
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  }

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    setupTestBed();
    expect(service).toBeTruthy();
  });

  it('should load session from storage on initialization if present', () => {
    const mockSession: CurrentPlayer = {
      userId: 123,
      username: 'trainer_red',
      email: 'red@pallet.com',
      token: 'jwt_token_123'
    };
    localStorage.setItem(storageKey, JSON.stringify(mockSession));

    setupTestBed();

    expect(service.currentPlayer()).toEqual(mockSession);
    expect(service.isAuthenticated()).toBeTrue();
  });

  it('should initialize with null currentPlayer if no session in localStorage', () => {
    setupTestBed();
    expect(service.currentPlayer()).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
  });

  it('should clear localStorage and set currentPlayer to null if storage JSON is corrupted', () => {
    localStorage.setItem(storageKey, '{invalid-json}');

    setupTestBed();

    expect(service.currentPlayer()).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
    expect(localStorage.getItem(storageKey)).toBeNull();
  });

  it('should handle login success', () => {
    setupTestBed();
    const mockResponse = {
      token: 'token-abc',
      userId: 1,
      username: 'ash',
      email: 'ash@ketchum.com'
    };

    service.login('ash@ketchum.com', 'password').subscribe(player => {
      expect(player.userId).toBe(1);
      expect(player.token).toBe('token-abc');
    });

    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'ash@ketchum.com', password: 'password' });
    req.flush(mockResponse);

    const saved = JSON.parse(localStorage.getItem(storageKey) || '{}');
    expect(saved.token).toBe('token-abc');
    expect(service.currentPlayer()?.token).toBe('token-abc');
    expect(service.isAuthenticated()).toBeTrue();
  });

  it('should handle login failure with 401', () => {
    setupTestBed();
    let errorMessage = '';

    service.login('ash@ketchum.com', 'wrong').subscribe({
      next: () => fail('expected login to fail'),
      error: (err) => errorMessage = err.message
    });

    const req = httpMock.expectOne('/api/auth/login');
    req.flush('Unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(errorMessage).toBe('Credenciales incorrectas.');
    expect(service.currentPlayer()).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
  });

  it('should handle login failure with other status codes', () => {
    setupTestBed();
    let errorMessage = '';

    service.login('ash@ketchum.com', 'wrong').subscribe({
      next: () => fail('expected login to fail'),
      error: (err) => errorMessage = err.message
    });

    const req = httpMock.expectOne('/api/auth/login');
    req.flush({ message: 'Conexión perdida' }, { status: 500, statusText: 'Server Error' });

    expect(errorMessage).toBe('Conexión perdida');
    expect(service.currentPlayer()).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
  });

  it('should handle registration success', () => {
    setupTestBed();
    const mockResponse = {
      token: 'token-reg',
      userId: 2,
      username: 'gary',
      email: 'gary@oak.com'
    };

    service.register('gary', 'gary@oak.com', 'password').subscribe(player => {
      expect(player.username).toBe('gary');
      expect(player.token).toBe('token-reg');
    });

    const req = httpMock.expectOne('/api/auth/register');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ username: 'gary', email: 'gary@oak.com', password: 'password' });
    req.flush(mockResponse);

    expect(service.currentPlayer()?.username).toBe('gary');
    expect(service.isAuthenticated()).toBeTrue();
  });

  it('should handle registration failure', () => {
    setupTestBed();
    let errorMessage = '';

    service.register('gary', 'gary@oak.com', 'password').subscribe({
      next: () => fail('expected registration to fail'),
      error: (err) => errorMessage = err.message
    });

    const req = httpMock.expectOne('/api/auth/register');
    req.flush({ message: 'Email duplicado' }, { status: 400, statusText: 'Bad Request' });

    expect(errorMessage).toBe('Email duplicado');
    expect(service.currentPlayer()).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
  });

  it('should clear session and storage on logout', () => {
    setupTestBed();
    const mockSession: CurrentPlayer = {
      userId: 123,
      username: 'trainer_red',
      email: 'red@pallet.com',
      token: 'jwt_token_123'
    };
    localStorage.setItem(storageKey, JSON.stringify(mockSession));
    service.currentPlayer.set(mockSession);

    service.logout();

    expect(service.currentPlayer()).toBeNull();
    expect(service.isAuthenticated()).toBeFalse();
    expect(localStorage.getItem(storageKey)).toBeNull();
  });
});
