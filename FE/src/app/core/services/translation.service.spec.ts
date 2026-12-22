import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { TranslationService, Language } from './translation.service';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';

describe('TranslationService', () => {
  let service: TranslationService;
  let httpMock: HttpTestingController;
  const storageKey = 'preferred_lang';

  beforeEach(() => {
    localStorage.clear();
  });

  function setupTestBed() {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        TranslationService
      ]
    });
    httpMock = TestBed.inject(HttpTestingController);
    service = TestBed.inject(TranslationService);
  }

  afterEach(() => {
    httpMock.verify();
  });

  it('should load default language on initialization if localStorage is empty', fakeAsync(() => {
    setupTestBed();
    
    // Expect a call to load the default 'en' language dictionary
    const req = httpMock.expectOne('/i18n/en.json');
    expect(req.request.method).toBe('GET');
    req.flush({
      "NAV": { "HOME": "Home" }
    });
    tick(); // Resolve the microtask promise from firstValueFrom

    expect(service.currentLang()).toBe('en');
    expect(service.translate('NAV.HOME')).toBe('Home');
  }));

  it('should load stored language from localStorage on initialization if present', fakeAsync(() => {
    localStorage.setItem(storageKey, 'es');
    setupTestBed();

    // Expect a call to load the stored 'es' language dictionary
    const req = httpMock.expectOne('/i18n/es.json');
    req.flush({
      "NAV": { "HOME": "Inicio" }
    });
    tick(); // Resolve the microtask promise

    expect(service.currentLang()).toBe('es');
    expect(service.translate('NAV.HOME')).toBe('Inicio');
  }));

  it('should change language reactively when setLanguage is called', fakeAsync(() => {
    setupTestBed();
    
    // Handle initial load
    let req = httpMock.expectOne('/i18n/en.json');
    req.flush({ "NAV": { "HOME": "Home" } });
    tick();

    expect(service.currentLang()).toBe('en');

    // Trigger setLanguage('es')
    service.setLanguage('es');
    
    // Expect new call to es.json
    req = httpMock.expectOne('/i18n/es.json');
    req.flush({ "NAV": { "HOME": "Inicio" } });
    tick(); // Wait for promise resolution

    expect(service.currentLang()).toBe('es');
    expect(localStorage.getItem(storageKey)).toBe('es');
    expect(service.translate('NAV.HOME')).toBe('Inicio');
  }));

  it('should return translation key when dictionary does not contain key', fakeAsync(() => {
    setupTestBed();
    const req = httpMock.expectOne('/i18n/en.json');
    req.flush({ "NAV": { "HOME": "Home" } });
    tick();

    expect(service.translate('NAV.MISSING_KEY')).toBe('NAV.MISSING_KEY');
    expect(service.translate('INVALID.PATH')).toBe('INVALID.PATH');
  }));

  it('should handle HTTP error gracefully when loading translation file', fakeAsync(() => {
    setupTestBed();
    
    const req = httpMock.expectOne('/i18n/en.json');
    req.flush('Error loading file', { status: 404, statusText: 'Not Found' });
    tick();

    expect(service.currentLang()).toBe('en');
    expect(service.translate('NAV.HOME')).toBe('NAV.HOME'); // fallback to key
  }));

  it('should interpolate params placeholders when provided', fakeAsync(() => {
    setupTestBed();
    const req = httpMock.expectOne('/i18n/en.json');
    req.flush({
      RESULT_MODAL: {
        DESC: '{winner} defeated {loser} ({winner} wins)'
      }
    });
    tick();

    expect(service.translate('RESULT_MODAL.DESC', { winner: 'Ash', loser: 'Gary' }))
      .toBe('Ash defeated Gary (Ash wins)');
  }));

  it('should preserve literal dollar sequences and avoid re-interpolating param values', fakeAsync(() => {
    setupTestBed();
    const req = httpMock.expectOne('/i18n/en.json');
    req.flush({
      RESULT_MODAL: {
        DESC: '{winner} vs {loser}'
      }
    });
    tick();

    expect(service.translate('RESULT_MODAL.DESC', { winner: '$& $1 {loser}', loser: 'Gary' }))
      .toBe('$& $1 {loser} vs Gary');
  }));
});
