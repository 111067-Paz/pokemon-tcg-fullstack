import { TestBed } from '@angular/core/testing';
import { HeaderComponent } from './header';
import { AuthService } from '../../../core/services/auth.service';
import { AvatarService } from '../../../core/services/avatar.service';
import { LOBBY_TRANSPORT } from '../../../features/lobby/models/lobby.transport';
import { NavigationEnd, Router } from '@angular/router';
import { signal } from '@angular/core';
import { of, Subject } from 'rxjs';

describe('HeaderComponent', () => {
  let mockAuthService: any;
  let mockLobbyService: any;
  let mockRouter: any;
  let mockAvatarService: any;
  let routerEventsSubject: Subject<any>;

  beforeEach(async () => {
    mockAuthService = {
      currentPlayer: signal({ userId: 1, username: 'testuser', email: 'test@example.com' })
    };

    mockLobbyService = {
      connectionState$: of({ status: 'connected' })
    };

    routerEventsSubject = new Subject<any>();
    mockRouter = {
      events: routerEventsSubject,
      url: '/dashboard'
    };

    mockAvatarService = {
      selectedAvatar: signal('/pokeball_logo.png'),
      avatars: [
        { id: 'gengar', name: 'Gengar', path: '/gengar_avatar.png' },
        { id: 'charizard', name: 'Charizard', path: '/charizard_avatar.png' }
      ],
      setAvatar: jasmine.createSpy('setAvatar').and.callFake((path: string) => {
        mockAvatarService.selectedAvatar.set(path);
      })
    };

    await TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [
        { provide: AuthService, useValue: mockAuthService },
        { provide: LOBBY_TRANSPORT, useValue: mockLobbyService },
        { provide: Router, useValue: mockRouter },
        { provide: AvatarService, useValue: mockAvatarService }
      ]
    }).compileComponents();
  });

  it('should create the component', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    const component = fixture.componentInstance;
    expect(component).toBeTruthy();
  });

  it('should compute page titles based on active route', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    const component = fixture.componentInstance;

    // Test dashboard route
    expect(component.pageTitle()).toBe('Dashboard');

    // Simulate navigation to /pokedex
    routerEventsSubject.next(new NavigationEnd(1, '/pokedex', '/pokedex'));
    fixture.detectChanges();
    expect(component.pageTitle()).toBe('Pokédex');

    // Simulate navigation to /decks
    routerEventsSubject.next(new NavigationEnd(2, '/decks', '/decks'));
    fixture.detectChanges();
    expect(component.pageTitle()).toBe('Decks');

    // Simulate navigation to /decks/123
    routerEventsSubject.next(new NavigationEnd(3, '/decks/123', '/decks/123'));
    fixture.detectChanges();
    expect(component.pageTitle()).toBe('Deck Builder');

    // Simulate navigation to /lobby
    routerEventsSubject.next(new NavigationEnd(4, '/lobby', '/lobby'));
    fixture.detectChanges();
    expect(component.pageTitle()).toBe('Lobby');
  });

  it('should resolve computed trainer rank', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    const component = fixture.componentInstance;
    expect(component.trainerRank()).toBeDefined();
    expect(typeof component.trainerRank()).toBe('string');
  });

  it('should handle avatar selection modal flows', () => {
    const fixture = TestBed.createComponent(HeaderComponent);
    const component = fixture.componentInstance;

    expect(component.isAvatarModalOpen()).toBeFalse();

    // Open modal
    component.openAvatarModal();
    expect(component.isAvatarModalOpen()).toBeTrue();

    // Close modal
    component.closeAvatarModal();
    expect(component.isAvatarModalOpen()).toBeFalse();

    // Select avatar
    component.openAvatarModal();
    component.selectAvatar('/gengar_avatar.png');
    expect(mockAvatarService.setAvatar).toHaveBeenCalledWith('/gengar_avatar.png');
    expect(component.isAvatarModalOpen()).toBeFalse();
  });
});
